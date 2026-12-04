package com.example

import android.app.Activity
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.activity.ComponentActivity
import com.example.data.model.AppLanguage
import com.example.data.model.HiddenVaultLockState
import com.example.data.model.VideoAccessState
import com.example.data.model.VideoItem
import com.example.data.model.VideoSortField
import com.example.data.model.VideoSortSpec
import com.example.data.model.VideoViewMode
import com.example.ui.screens.GridCellBounds
import com.example.ui.screens.HiddenVideosScreen
import com.example.ui.screens.VideoDragDropGeometry
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.SonvaTheme
import com.example.ui.viewmodel.PinChangeResult
import com.example.ui.viewmodel.PinVerifyResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideosAndHiddenVaultRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<ComponentActivity>()

  private fun sampleVideos() = listOf(
    VideoItem(
      id = "v1",
      uri = "content://media/external/video/media/1",
      title = "First Clip",
      displayName = "first.mp4",
      durationMs = 45_000L,
      width = 1920,
      height = 1080,
      bucketName = "Camera",
    ),
    VideoItem(
      id = "v2",
      uri = "content://media/external/video/media/2",
      title = "Second Clip",
      displayName = "second.mp4",
      durationMs = 90_000L,
      width = 1280,
      height = 720,
      bucketName = "Movies",
    ),
  )

  @Test
  fun `videos screen exposes 3 view modes, 3 top controls, and single-confirm remove preserving selection on cancel`() {
    var currentView by mutableStateOf(VideoViewMode.LIST)
    var currentSort by mutableStateOf(VideoSortSpec(VideoSortField.MANUAL_DEFAULT))
    var selectionMode by mutableStateOf(false)
    var selectedUris by mutableStateOf<Set<String>>(emptySet())
    var removedUris: Set<String> = emptySet()
    var hiddenOpened = false

    composeRule.setContent {
      SonvaTheme(language = AppLanguage.EN) {
        VideosScreen(
          videos = sampleVideos(),
          query = "",
          hasPermission = true,
          onGrantPermission = {},
          onQueryChange = {},
          onVideoClick = {},
          viewMode = currentView,
          sortSpec = currentSort,
          selectionMode = selectionMode,
          selectedUris = selectedUris,
          onCycleViewMode = { currentView = currentView.next() },
          onSelectSortField = { currentSort = VideoSortSpec(it, it.defaultDirection()) },
          onEnterSelectionMode = { selectionMode = true },
          onExitSelectionMode = { selectionMode = false; selectedUris = emptySet() },
          onToggleVideoSelection = { uri ->
            selectedUris = if (uri in selectedUris) selectedUris - uri else selectedUris + uri
          },
          onExcludeSelectedVideos = {
            removedUris = selectedUris
            selectionMode = false
            selectedUris = emptySet()
          },
          onOpenHiddenVideos = { hiddenOpened = true },
        )
      }
    }

    composeRule.waitForIdle()
    // 3 top controls exist cleanly
    composeRule.onNodeWithTag("video_search_input").assertIsDisplayed()
    composeRule.onNodeWithTag("video_sort_manage_button").assertIsDisplayed()
    composeRule.onNodeWithTag("video_view_switch_button").assertIsDisplayed()

    // View cycles List -> Grid 2 -> Grid 3 -> List
    composeRule.onNodeWithTag("videos_list_view").assertIsDisplayed()
    composeRule.onNodeWithTag("video_view_switch_button").performClick()
    composeRule.waitForIdle()
    assertEquals(VideoViewMode.GRID_2, currentView)
    composeRule.onNodeWithTag("videos_grid2_view").assertIsDisplayed()

    composeRule.onNodeWithTag("video_view_switch_button").performClick()
    composeRule.waitForIdle()
    assertEquals(VideoViewMode.GRID_3, currentView)
    composeRule.onNodeWithTag("videos_grid3_view").assertIsDisplayed()

    composeRule.onNodeWithTag("video_view_switch_button").performClick()
    composeRule.waitForIdle()
    assertEquals(VideoViewMode.LIST, currentView)

    // Open Sort & Manage -> verify no delete from device text -> enter Selection Mode
    composeRule.onNodeWithTag("video_sort_manage_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("video_sort_manual").assertIsDisplayed()
    composeRule.onNodeWithTag("video_sort_date_added").assertIsDisplayed()
    composeRule.onNodeWithTag("video_sort_title").assertIsDisplayed()
    composeRule.onNodeWithTag("video_sort_duration").assertIsDisplayed()
    composeRule.onNodeWithTag("video_sort_size").assertIsDisplayed()
    composeRule.onNodeWithTag("video_menu_hidden_videos").assertIsDisplayed()
    composeRule.onNodeWithText("Delete from device").assertDoesNotExist()
    composeRule.onNodeWithTag("video_menu_select_videos").performClick()
    composeRule.waitForIdle()

    // Select first video and click Remove from App
    composeRule.onNodeWithTag("video_card_v1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("video_remove_selected_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("video_remove_confirm_dialog").assertIsDisplayed()

    // Cancel preserves selection state!
    composeRule.onNodeWithTag("video_remove_cancel_btn").performClick()
    composeRule.waitForIdle()
    assertTrue(selectionMode)
    assertEquals(setOf("content://media/external/video/media/1"), selectedUris)
    assertTrue(removedUris.isEmpty())

    // Confirm excludes from app only
    composeRule.onNodeWithTag("video_remove_selected_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("video_remove_confirm_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(setOf("content://media/external/video/media/1"), removedUris)
    assertFalse(hiddenOpened)
  }

  @Test
  fun `2D grid drag geometry swaps cleanly across columns and rows`() {
    val cells = listOf(
      GridCellBounds("k0", 0, left = 0f, top = 0f, width = 100f, height = 100f),
      GridCellBounds("k1", 1, left = 110f, top = 0f, width = 100f, height = 100f),
      GridCellBounds("k2", 2, left = 0f, top = 110f, width = 100f, height = 100f),
      GridCellBounds("k3", 3, left = 110f, top = 110f, width = 100f, height = 100f),
    )
    // Drag k0 horizontally right into k1
    val rightSwap = VideoDragDropGeometry.findGridSwapIndex("k0", 0, draggedCenterX = 160f, draggedCenterY = 50f, cells = cells)
    assertEquals(1, rightSwap?.index)

    // Drag k0 diagonally down-right into k3
    val diagSwap = VideoDragDropGeometry.findGridSwapIndex("k0", 0, draggedCenterX = 160f, draggedCenterY = 160f, cells = cells)
    assertEquals(3, diagSwap?.index)
  }

  @Test
  fun `hidden videos screen sets FLAG_SECURE, enforces PIN setup and unlock, and blocks inaccessible item playback`() {
    var lockState by mutableStateOf(HiddenVaultLockState(isPinConfigured = false, isUnlocked = false))
    var setupPinValue = ""
    var playedCount = 0

    val inaccessibleHidden = VideoItem(
      id = "hv1",
      uri = "content://media/external/video/media/99",
      title = "Restricted Secret",
      displayName = "secret.mp4",
      durationMs = 30_000L,
      isAccessible = false,
    )

    composeRule.setContent {
      SonvaTheme(language = AppLanguage.EN) {
        HiddenVideosScreen(
          hiddenVideos = listOf(inaccessibleHidden),
          lockState = lockState,
          videoAccessState = VideoAccessState.PARTIAL,
          selectionMode = false,
          selectedUris = emptySet(),
          onBack = {},
          onGrantPermission = {},
          onPlayHiddenVideo = { playedCount++ },
          onUnhideVideos = {},
          onExcludeVideosFromApp = {},
          onEnterSelectionMode = {},
          onExitSelectionMode = {},
          onToggleSelection = {},
          onSelectAll = {},
          onVerifyPin = { pin ->
            if (pin == setupPinValue) {
              lockState = lockState.copy(isUnlocked = true)
              PinVerifyResult.Success
            } else {
              PinVerifyResult.Invalid(1, 0L)
            }
          },
          onSetupPin = { pin ->
            setupPinValue = pin
            lockState = lockState.copy(isPinConfigured = true, isUnlocked = true)
            true
          },
          onChangePin = { _, _ -> PinChangeResult.Success },
          onRecoverPinAfterDeviceCredential = { true },
          onBiometricSucceeded = {},
          onToggleBiometric = {},
          onSetAuthenticatingPrompt = {},
          onLockNow = { lockState = lockState.copy(isUnlocked = false) },
          manageFlagSecureLocally = true,
        )
      }
    }

    composeRule.waitForIdle()
    val flags = (composeRule.activity as Activity).window.attributes.flags
    assertTrue((flags and WindowManager.LayoutParams.FLAG_SECURE) != 0)

    // Complete 6-digit PIN setup (enter 1-2-3-4-5-6 twice)
    listOf('1', '2', '3', '4', '5', '6').forEach { d ->
      composeRule.onNodeWithTag("pin_key_$d").performClick()
    }
    composeRule.waitForIdle()
    listOf('1', '2', '3', '4', '5', '6').forEach { d ->
      composeRule.onNodeWithTag("pin_key_$d").performClick()
    }
    composeRule.waitForIdle()

    assertTrue(lockState.isUnlocked)
    assertEquals("123456", setupPinValue)

    // Inaccessible hidden item shows Restricted badge & Expand Access button, NEVER triggers playback on click
    composeRule.onNodeWithTag("hidden_video_inaccessible_hv1").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hidden_inaccessible_badge_hv1").assertIsDisplayed()
    composeRule.onNodeWithTag("hidden_grant_access_hv1").assertIsDisplayed()
    assertEquals(0, playedCount)
  }
}
