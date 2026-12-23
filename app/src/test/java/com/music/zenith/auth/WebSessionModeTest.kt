package com.music.zenith.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebSessionModeTest {
    @Test
    fun `normal sign in reuses the existing Google browser session`() {
        assertFalse(WebSessionMode.SIGN_IN.requiresFreshGoogleAccountChooser())
    }

    @Test
    fun `adding an account explicitly requests a fresh account chooser`() {
        assertTrue(WebSessionMode.ADD_ACCOUNT.requiresFreshGoogleAccountChooser())
    }

    @Test
    fun `switching YouTube profiles keeps the selected account session`() {
        assertFalse(WebSessionMode.SWITCH_CHANNEL.requiresFreshGoogleAccountChooser())
    }
}
