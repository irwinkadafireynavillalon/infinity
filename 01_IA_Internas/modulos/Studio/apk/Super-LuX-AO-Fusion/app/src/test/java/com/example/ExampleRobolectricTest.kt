package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.KdfAgentHubEngine
import com.example.ui.theme.UiThemeController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context and verify premium theme and agent hub`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Remix KDF Studio", appName)

        // Verify UiThemeController and Bimetálico Real Perla premium status
        UiThemeController.initialize(context)
        val perlaTheme = UiThemeController.allThemes.firstOrNull { it.name == "Bimetálico Real Perla" }
        assertTrue(perlaTheme != null && perlaTheme.isPremium)

        UiThemeController.setPremium(context, false)
        assertFalse(UiThemeController.isPremium)

        UiThemeController.setPremium(context, true)
        assertTrue(UiThemeController.isPremium)

        // Verify KdfAgentHubEngine initialization and autonomous publish preparation
        KdfAgentHubEngine.init(context)
        val summary = KdfAgentHubEngine.runAutonomousPublishPreparation(context)
        assertTrue(summary.isNotBlank())
        assertTrue(KdfAgentHubEngine.publishChecklist.all { it.isCompleted })
        assertTrue(KdfAgentHubEngine.cloudApis.filter { it.isRequiredForPlayPublish }.all { it.isEnabled })
    }
}
