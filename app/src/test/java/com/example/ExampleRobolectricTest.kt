package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.ComplexityLevel
import com.example.core.engine.DesignConfigJson
import com.example.core.engine.ProceduralDesignGenerator
import com.example.core.engine.RangoliStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appNameMatchesStudioBranding() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Tricolour Studio", context.getString(R.string.app_name))
    }

    @Test
    fun designConfigJsonRoundTripsWithRealAndroidJson() {
        val original = ProceduralDesignGenerator.generateDesign(
            seed = 20260126L,
            style = RangoliStyle.PEACOCK_INSPIRED,
            complexity = ComplexityLevel.EXPERT
        )
        val encoded = DesignConfigJson.encodeDesign(original)
        val decoded = DesignConfigJson.decodeDesign(encoded)

        assertNotNull(decoded)
        assertEquals(original.designId, decoded!!.designId)
        assertEquals(original.seed, decoded.seed)
        assertEquals(original.style, decoded.style)
        assertEquals(original.symmetryFold, decoded.symmetryFold)
        assertEquals(original.rings.size, decoded.rings.size)
        assertEquals(original.chakraConfig.spokes, decoded.chakraConfig.spokes)
    }

    @Test
    fun homeToGeneratorAndStudioWorkflowWorksOffline() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // Navigate via Quick Generate button
        composeRule.onNodeWithTag("home_quick_generate_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("generator_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("generate_another_button").performScrollTo().assertIsDisplayed()

        // Trigger another procedural generation
        composeRule.onNodeWithTag("generate_another_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("design_id_text").performScrollTo().assertIsDisplayed()

        // Switch to Ashoka Chakra Lab
        composeRule.onNodeWithTag("gen_section_chakra_lab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("generator_live_canvas").assertIsDisplayed()

        // Switch to Studio tab
        composeRule.onNodeWithTag("nav_tab_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_drawing_canvas").assertIsDisplayed()

        // Switch to My Designs & Settings tabs
        composeRule.onNodeWithTag("nav_tab_my_designs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("my_designs_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        // Verify direct bottom-bar navigation back to Generate and Home tabs
        composeRule.onNodeWithTag("bottom_navigation_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_generate").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("generator_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun homeScreenDisplaysWelcomeFeaturedArtworkAndQuickAccessButtons() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_welcome_message").assertIsDisplayed()
        composeRule.onNodeWithTag("home_quick_access_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_quick_access_generator").assertIsDisplayed()
        composeRule.onNodeWithTag("home_quick_access_studio").assertIsDisplayed()
        composeRule.onNodeWithTag("home_quick_access_competition").assertIsDisplayed()

        // Tap Competition Mode quick access and confirm routing
        composeRule.onNodeWithTag("home_quick_access_competition").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("generator_screen").assertIsDisplayed()

        // Return Home and verify Featured Artwork showcase is rendered offline
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen")
            .performScrollToNode(hasTestTag("home_featured_artwork_section"))
        composeRule.onNodeWithTag("home_featured_artwork_section").assertIsDisplayed()

        // Tap Studio quick access and confirm routing
        composeRule.onNodeWithTag("home_screen")
            .performScrollToNode(hasTestTag("home_quick_access_row"))
        composeRule.onNodeWithTag("home_quick_access_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_screen").assertIsDisplayed()
    }

    @Test
    fun radialSymmetryGuideStudioBlendStickersAndBatchSelectUiWork() {
        composeRule.waitForIdle()

        // 1. Real-time Radial Symmetry Guide Overlay on Generator
        composeRule.onNodeWithTag("nav_tab_generate").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("generator_symmetry_guide_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("radial_symmetry_guide_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("symmetry_guide_controls").performScrollTo().assertIsDisplayed()

        // 2. Studio Layer Blend Modes & Patriotic Vector Sticker Library
        composeRule.onNodeWithTag("nav_tab_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_layers_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_layers_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("layer_main_blend_multiply").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_layers_done_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("studio_tool_bar")
            .performScrollToNode(hasTestTag("studio_tool_sticker"))
        composeRule.onNodeWithTag("studio_tool_sticker").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_open_sticker_library_button").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_open_sticker_library_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_sticker_library_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("sticker_item_india_gate").performClick()
        composeRule.waitForIdle()

        // 3. My Designs Batch Selection Mode & Batch Export Action Bar
        composeRule.onNodeWithTag("nav_tab_my_designs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("designs_batch_select_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("designs_batch_action_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("designs_batch_export_button").assertIsDisplayed()
    }
}
