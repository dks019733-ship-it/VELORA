package com.music.zenith.playback

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.media3.common.Player
import com.music.zenith.data.settings.AppSettings
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Optional, user-enabled floating player.
 *
 * This is deliberately a presentation-only surface: playback remains owned by
 * PlaybackService/MediaSession. The overlay only sends transport commands to
 * the existing MediaController and never creates another audio player.
 */
internal object DynamicIslandOverlayController {
    private val main = Handler(Looper.getMainLooper())
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var overlay: OverlayWindow? = null
    private var wanted = false

    fun show(context: Context) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            main.post { show(context) }
            return
        }
        val app = context.applicationContext
        if (!Settings.canDrawOverlays(app)) return
        wanted = true
        controller?.let {
            showWithPlayer(app, it)
            return
        }
        if (controllerFuture != null) return

        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val built = runCatching { future.get() }.getOrNull()
                main.post {
                    if (controllerFuture !== future) {
                        built?.release()
                        return@post
                    }
                    controllerFuture = null
                    if (built == null) return@post
                    controller = built
                    if (!wanted || !Settings.canDrawOverlays(app)) {
                        hide()
                        return@post
                    }
                    showWithPlayer(app, built)
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    fun hide() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            main.post { hide() }
            return
        }
        wanted = false
        overlay?.hide()
        overlay = null
        controller?.release()
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    private fun showWithPlayer(context: Context, player: Player) {
        if (!wanted) return
        if (!Settings.canDrawOverlays(context) ||
            player.currentMediaItem == null ||
            player.playbackState == Player.STATE_IDLE ||
            player.playbackState == Player.STATE_ENDED
        ) {
            hide()
            return
        }
        val window = overlay ?: OverlayWindow(context, player) { hide() }.also { overlay = it }
        window.show()
    }

    private class OverlayWindow(
        private val context: Context,
        private val player: Player,
        private val onPlaybackEnded: () -> Unit,
    ) {
        private val windowManager = context.getSystemService(WindowManager::class.java)
        private val handler = Handler(Looper.getMainLooper())
        private val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var artworkJob: Job? = null
        private var root: LinearLayout? = null
        private var header: LinearLayout? = null
        private var controls: LinearLayout? = null
        private var artwork: ImageView? = null
        private var title: TextView? = null
        private var artist: TextView? = null
        private var playPause: ImageButton? = null
        private var progress: ProgressBar? = null
        private var expanded = false
        private var attached = false
        private var lastArtwork: ByteArray? = null
        private var downY = 0f
        private var dragged = false

        private val progressTick = object : Runnable {
            override fun run() {
                if (!attached || !expanded) return
                updateProgress()
                handler.postDelayed(this, PROGRESS_INTERVAL_MS)
            }
        }

        private val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (player.currentMediaItem == null ||
                    player.playbackState == Player.STATE_IDLE ||
                    player.playbackState == Player.STATE_ENDED
                ) {
                    hide()
                    onPlaybackEnded()
                } else {
                    updateContent()
                }
            }
        }

        fun show() {
            if (attached || !Settings.canDrawOverlays(context)) return
            if (player.currentMediaItem == null) return
            buildView()
            val view = root ?: return
            val params = windowParams()
            try {
                windowManager.addView(view, params)
                attached = true
                player.addListener(listener)
                updateContent()
            } catch (_: RuntimeException) {
                attached = false
            }
        }

        fun hide() {
            handler.removeCallbacks(progressTick)
            artworkJob?.cancel()
            artworkScope.cancel()
            if (attached) {
                player.removeListener(listener)
                root?.let { view ->
                    runCatching { windowManager.removeView(view) }
                }
                attached = false
            }
        }

        private fun buildView() {
            if (root != null) return
            val panel = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = roundedBackground(PANEL_COLOR, PANEL_STROKE, dp(26).toFloat())
                clipToOutline = true
                elevation = dp(12).toFloat()
                setPadding(dp(10), dp(8), dp(10), dp(8))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            }
            val top = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(52)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (expanded) openApp() else setExpanded(true)
                }
                setOnTouchListener { _, event -> handleHeaderTouch(event) }
            }
            val art = ImageView(context).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = roundedBackground(ART_PLACEHOLDER, Color.TRANSPARENT, dp(11).toFloat())
                clipToOutline = true
                contentDescription = "Album artwork"
            }
            top.addView(art, LinearLayout.LayoutParams(dp(40), dp(40)))

            val textColumn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), 0, dp(6), 0)
            }
            val titleView = TextView(context).apply {
                setTextColor(Color.WHITE)
                textSize = 12.5f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val artistView = TextView(context).apply {
                setTextColor(SECONDARY_TEXT)
                textSize = 10.5f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            textColumn.addView(titleView, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ))
            textColumn.addView(artistView, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ))
            top.addView(textColumn, LinearLayout.LayoutParams(0, dp(42), 1f))

            val play = actionButton(android.R.drawable.ic_media_play, "Play or pause") {
                if (player.isPlaying) player.pause() else player.play()
            }
            top.addView(play, LinearLayout.LayoutParams(dp(48), dp(48)))

            val bottom = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                visibility = View.GONE
                setPadding(dp(2), dp(8), dp(2), 0)
            }
            val previous = actionButton(android.R.drawable.ic_media_previous, "Previous track") {
                player.seekToPreviousMediaItem()
            }
            val next = actionButton(android.R.drawable.ic_media_next, "Next track") {
                player.seekToNextMediaItem()
            }
            val collapse = actionButton(android.R.drawable.arrow_up_float, "Collapse player") {
                setExpanded(false)
            }
            val seekProgress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = PROGRESS_MAX
                progressTintList = ColorStateList.valueOf(Color.WHITE)
                progressBackgroundTintList = ColorStateList.valueOf(PROGRESS_TRACK)
                contentDescription = "Playback progress"
            }
            bottom.addView(previous, LinearLayout.LayoutParams(dp(48), dp(48)))
            bottom.addView(seekProgress, LinearLayout.LayoutParams(0, dp(3), 1f).apply {
                setMargins(dp(6), 0, dp(6), 0)
            })
            bottom.addView(next, LinearLayout.LayoutParams(dp(48), dp(48)))
            bottom.addView(collapse, LinearLayout.LayoutParams(dp(48), dp(48)))

            panel.addView(top, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52),
            ))
            panel.addView(bottom, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48),
            ))
            root = panel
            header = top
            controls = bottom
            artwork = art
            title = titleView
            artist = artistView
            playPause = play
            progress = seekProgress
        }

        private fun actionButton(icon: Int, description: String, action: () -> Unit) =
            ImageButton(context).apply {
                setImageResource(icon)
                setColorFilter(Color.WHITE)
                background = roundedBackground(Color.TRANSPARENT, Color.TRANSPARENT, dp(18).toFloat())
                contentDescription = description
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setOnClickListener { action() }
            }

        private fun handleHeaderTouch(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    dragged = false
                    return false
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = event.rawY - downY
                    if (abs(delta) > dp(18)) {
                        dragged = true
                        setExpanded(delta > 0f)
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragged) {
                        dragged = false
                        return true
                    }
                }
            }
            return false
        }

        private fun setExpanded(value: Boolean) {
            if (!attached || expanded == value) return
            expanded = value
            controls?.visibility = if (value) View.VISIBLE else View.GONE
            root?.let { view ->
                val params = view.layoutParams as? WindowManager.LayoutParams ?: return@let
                params.width = panelWidth(value)
                params.height = WindowManager.LayoutParams.WRAP_CONTENT
                runCatching { windowManager.updateViewLayout(view, params) }
                view.animate().cancel()
                if (!AppSettings.reduceAnimation.value) {
                    view.scaleX = 0.97f
                    view.scaleY = 0.97f
                    view.animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
                } else {
                    view.scaleX = 1f
                    view.scaleY = 1f
                }
            }
            handler.removeCallbacks(progressTick)
            if (value) handler.post(progressTick)
        }

        private fun updateContent() {
            if (!attached) return
            val metadata = player.mediaMetadata
            title?.text = metadata.title?.toString()?.takeIf(String::isNotBlank) ?: "Now playing"
            artist?.text = metadata.artist?.toString()?.takeIf(String::isNotBlank)
                ?: metadata.albumTitle?.toString().orEmpty()
            playPause?.setImageResource(
                if (player.isPlaying) android.R.drawable.ic_media_pause
                else android.R.drawable.ic_media_play,
            )
            val artData = metadata.artworkData
            if (artData !== lastArtwork) {
                lastArtwork = artData
                artworkJob?.cancel()
                if (artData == null) {
                    artwork?.setImageDrawable(null)
                } else {
                    artworkJob = artworkScope.launch {
                        val bitmap = decodeArtwork(artData)
                        withContext(Dispatchers.Main.immediate) {
                            if (attached && lastArtwork === artData) {
                                artwork?.setImageBitmap(bitmap)
                            }
                        }
                    }
                }
            }
            updateProgress()
        }

        private fun updateProgress() {
            if (!attached) return
            val duration = player.duration
            val position = player.currentPosition.coerceAtLeast(0L)
            val value = if (duration > 0L) {
                ((position.toDouble() / duration.toDouble()) * PROGRESS_MAX).toInt()
                    .coerceIn(0, PROGRESS_MAX)
            } else 0
            progress?.progress = value
            playPause?.setImageResource(
                if (player.isPlaying) android.R.drawable.ic_media_pause
                else android.R.drawable.ic_media_play,
            )
        }

        private fun decodeArtwork(data: ByteArray?) = data?.let {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(it, 0, it.size, bounds)
                val sample = max(1, max(bounds.outWidth, bounds.outHeight) / ART_TARGET_PX)
                BitmapFactory.decodeByteArray(
                    it, 0, it.size,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
            }.getOrNull()
        }

        private fun openApp() {
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            context.startActivity(launch)
        }

        private fun windowParams() = WindowManager.LayoutParams(
            panelWidth(expanded),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = statusBarHeight() + dp(8)
        }

        private fun panelWidth(isExpanded: Boolean): Int {
            val screenWidthDp = context.resources.displayMetrics.widthPixels /
                context.resources.displayMetrics.density
            val wantedWidth = if (isExpanded) EXPANDED_WIDTH_DP else COMPACT_WIDTH_DP
            return dp(min(wantedWidth.toFloat(), max(220f, screenWidthDp - SIDE_MARGIN_DP)).toInt())
        }

        private fun statusBarHeight(): Int {
            val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            return if (id > 0) context.resources.getDimensionPixelSize(id) else dp(24)
        }

        private fun dp(value: Int): Int =
            (value * context.resources.displayMetrics.density).toInt()

        private fun roundedBackground(color: Int, stroke: Int, radius: Float) =
            GradientDrawable().apply {
                setColor(color)
                cornerRadius = radius
                if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
            }
    }

    private const val COMPACT_WIDTH_DP = 244
    private const val EXPANDED_WIDTH_DP = 344
    private const val SIDE_MARGIN_DP = 20f
    private const val PROGRESS_MAX = 1000
    private const val PROGRESS_INTERVAL_MS = 750L
    private const val ART_TARGET_PX = 112
    private const val PANEL_COLOR = 0xF20E1013.toInt()
    private const val PANEL_STROKE = 0x38FFFFFF
    private const val ART_PLACEHOLDER = 0xFF25282D.toInt()
    private const val SECONDARY_TEXT = 0xFFB8BBC1.toInt()
    private const val PROGRESS_TRACK = 0xFF454950.toInt()
}
