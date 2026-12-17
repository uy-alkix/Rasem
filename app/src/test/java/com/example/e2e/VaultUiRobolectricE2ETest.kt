package com.example.e2e

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.VaultImageEntity
import com.example.ui.VaultApp
import com.example.ui.screens.ImageEditorScreen
import com.example.ui.theme.ResimAmbiriTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultUiRobolectricE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `TC-E2E-01 full user flow splash vault category creation trash settings and about`() {
        composeTestRule.setContent {
            VaultApp()
        }
        composeTestRule.waitForIdle()

        // Tap splash screen to enter Vault immediately
        composeTestRule.onNodeWithTag("splash_screen").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Verify Vault screen and Uyghur category chips
        composeTestRule.onNodeWithTag("vault_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chip_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chip_favorites").assertIsDisplayed()

        // Scroll horizontal LazyRow to "يېڭى تۈر" and create a custom category
        composeTestRule.onNodeWithTag("category_chips_row")
            .performScrollToNode(hasTestTag("add_category_button"))
        composeTestRule.onNodeWithTag("add_category_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("new_category_name_input").performTextInput("ساياھەت")
        composeTestRule.onNodeWithTag("confirm_create_category_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 4000) {
            composeTestRule
                .onAllNodesWithText("ساياھەت (0)")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("ساياھەت (0)").assertIsDisplayed()

        // Open About dialog
        composeTestRule.onNodeWithTag("top_about_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("about_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_confirm_button").performClick()
        composeTestRule.waitForIdle()

        // Navigate to Trash (Recovery) tab
        composeTestRule.onNodeWithTag("nav_trash").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("trash_screen").assertIsDisplayed()

        // Navigate to Settings tab and toggle Dark theme
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_chip_dark").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `TC-E2E-02 image editor tabs filters rotation and save options work cleanly`() {
        val sample = tempFolder.newFile("editor_ui.png")
        val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.GREEN)
        FileOutputStream(sample).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        var savedCopyFlag: Boolean? = null
        val entity = VaultImageEntity(
            id = "img_e2e_1",
            title = "سىناق سۈرەت",
            fileName = "editor_ui.png",
            thumbFileName = "thumb_editor_ui.png",
            width = 100,
            height = 100,
            sizeBytes = sample.length()
        )

        composeTestRule.setContent {
            ResimAmbiriTheme {
                ImageEditorScreen(
                    image = entity,
                    imageFile = sample,
                    isBusy = false,
                    onClose = {},
                    onSave = { _, saveAsCopy -> savedCopyFlag = saveAsCopy }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("image_editor_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preset_etles_warm").performClick()
        composeTestRule.onNodeWithTag("editor_tab_sliders").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_brightness").assertIsDisplayed()
        composeTestRule.onNodeWithTag("editor_tab_transform").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rotate_right_button").performClick()
        composeTestRule.onNodeWithTag("editor_save_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_as_copy_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, savedCopyFlag)
    }
}
