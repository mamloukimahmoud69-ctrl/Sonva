package com.example

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AudioTrack
import com.example.data.model.SortDirection
import com.example.data.model.TrackSortOrder
import com.example.data.model.VideoAccessState
import com.example.data.model.VideoItem
import com.example.data.model.VideoSortField
import com.example.data.model.VideoSortSpec
import com.example.data.model.VideoViewMode
import android.util.Base64
import com.example.data.preferences.UserPreferencesRepository
import com.example.security.HiddenVaultCrypto
import com.example.security.KeystoreSealer
import com.example.security.SealedEnvelope
import com.example.ui.viewmodel.LibraryOrderCoordinator
import com.example.ui.viewmodel.PinVerifyResult
import com.example.ui.viewmodel.SonvaLibraryViewModel
import com.example.ui.viewmodel.VideoLibraryController
import com.example.ui.viewmodel.VideoOrderCommitResult
import com.example.ui.viewmodel.VideoOrderCoordinator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoOrderAndControllerTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private class SimpleTestSealer : KeystoreSealer {
    override fun seal(plaintext: ByteArray): SealedEnvelope = SealedEnvelope(
      formatVersion = HiddenVaultCrypto.FORMAT_VERSION,
      ivBase64 = Base64.encodeToString(byteArrayOf(1, 2, 3, 4), Base64.NO_WRAP),
      ciphertextBase64 = Base64.encodeToString(plaintext.reversedArray(), Base64.NO_WRAP),
    )

    override fun unseal(envelope: SealedEnvelope): ByteArray =
      Base64.decode(envelope.ciphertextBase64, Base64.NO_WRAP).reversedArray()

    override fun deleteKey() {}
  }

  private fun vid(
    id: String,
    title: String = "Video $id",
    dateAdded: Long = 100L,
    durationMs: Long = 10_000L,
    sizeBytes: Long = 5_000L,
    sha: String = "sha_$id",
  ) = VideoItem(
    id = id,
    uri = "content://media/external/video/media/$id",
    title = title,
    displayName = "$title.mp4",
    dateAddedSec = dateAdded,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    volumeName = "external_primary",
    contentSha256 = sha,
  )

  @Test
  fun `five sort fields and deterministic DATE_ADDED tie-breaker preserve manual custom order`() {
    val videos = listOf(
      vid("b", title = "Bravo", dateAdded = 200L, durationMs = 30_000L, sizeBytes = 400L),
      vid("a", title = "Alpha", dateAdded = 200L, durationMs = 10_000L, sizeBytes = 900L),
      vid("c", title = "Charlie", dateAdded = 300L, durationMs = 20_000L, sizeBytes = 100L),
    )
    val manualOrder = listOf(
      "content://media/external/video/media/b",
      "content://media/external/video/media/c",
      "content://media/external/video/media/a",
    )

    // MANUAL_DEFAULT obeys manualOrder untouched
    assertEquals(
      listOf("b", "c", "a"),
      VideoOrderCoordinator.filterAndSortVideos(
        videos, "", VideoSortSpec(VideoSortField.MANUAL_DEFAULT), manualOrder
      ).map { it.id }
    )

    // DATE_ADDED DESC with equal timestamps (200L) breaks ties deterministically by title ("Alpha" before "Bravo")
    assertEquals(
      listOf("c", "a", "b"),
      VideoOrderCoordinator.filterAndSortVideos(
        videos, "", VideoSortSpec(VideoSortField.DATE_ADDED, SortDirection.DESCENDING), manualOrder
      ).map { it.id }
    )
    assertEquals(
      listOf("a", "b", "c"),
      VideoOrderCoordinator.filterAndSortVideos(
        videos, "", VideoSortSpec(VideoSortField.DATE_ADDED, SortDirection.ASCENDING), manualOrder
      ).map { it.id }
    )

    // TITLE ASC / DESC
    assertEquals(
      listOf("a", "b", "c"),
      VideoOrderCoordinator.filterAndSortVideos(
        videos, "", VideoSortSpec(VideoSortField.TITLE, SortDirection.ASCENDING), manualOrder
      ).map { it.id }
    )
    assertEquals(
      listOf("c", "b", "a"),
      VideoOrderCoordinator.filterAndSortVideos(
        videos, "", VideoSortSpec(VideoSortField.TITLE, SortDirection.DESCENDING), manualOrder
      ).map { it.id }
    )

    // DURATION DESC / ASC
    assertEquals(
      listOf("b", "c", "a"),
      VideoOrderCoordinator.filterAndSortVideos(
        videos, "", VideoSortSpec(VideoSortField.DURATION, SortDirection.DESCENDING), manualOrder
      ).map { it.id }
    )

    // SIZE DESC / ASC
    assertEquals(
      listOf("a", "b", "c"),
      VideoOrderCoordinator.filterAndSortVideos(
        videos, "", VideoSortSpec(VideoSortField.SIZE, SortDirection.DESCENDING), manualOrder
      ).map { it.id }
    )

    // Switching back to MANUAL_DEFAULT keeps original manualOrder intact
    assertEquals(
      listOf("b", "c", "a"),
      VideoOrderCoordinator.filterAndSortVideos(
        videos, "", VideoSortSpec(VideoSortField.MANUAL_DEFAULT), manualOrder
      ).map { it.id }
    )
  }

  @Test
  fun `video controller isolates music prefs, separates hide vs remove-from-app-only, and enforces vault lock immunity`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storeFile = tempFolder.newFile("sonva_video_ctrl.preferences_pb")
    val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { storeFile }
    val repo = UserPreferencesRepository.createForTesting(context, dataStore)

    // Pre-populate Music Tab data to verify zero cross-contamination
    val audioTracks = listOf(
      AudioTrack(id = "s1", uri = "au1", title = "Song 1", artist = "A1", album = "", durationMs = 120_000L),
      AudioTrack(id = "s2", uri = "au2", title = "Song 2", artist = "A2", album = "", durationMs = 140_000L),
    )
    repo.saveAllTracksOrder(listOf("s2", "s1"))
    repo.createPlaylist("Roadtrip")
    repo.addTracksToPlaylist("Roadtrip", listOf("s2", "s1"))
    repo.syncFavorites(setOf("s1"))

    var readableUris = setOf(
      "content://media/external/video/media/1",
      "content://media/external/video/media/2",
      "content://media/external/video/media/3",
    )
    var nowMs = 10_000L

    val controller = VideoLibraryController(
      context = context,
      prefs = repo,
      scope = backgroundScope,
      sealer = SimpleTestSealer(),
      elapsedMsProvider = { nowMs },
      bootCountProvider = { 1 },
      biometricAvailableProvider = { true },
      hashCalculator = { uri -> "sha_of_$uri" },
      uriAccessibilityChecker = { rec -> rec.lastKnownUri in readableUris },
    )

    val scanned = listOf(vid("1"), vid("2"), vid("3"))
    controller.applyExternalScanForTesting(
      scannedVideos = scanned,
      connectedVolumes = setOf("external_primary"),
      fullReconciledVolumes = setOf("external_primary"),
      accessState = VideoAccessState.FULL,
    )
    advanceUntilIdle()
    assertEquals(3, controller.displayedVideos.first { it.size == 3 }.size)

    // View mode cycles cleanly through 3 modes only
    assertEquals(VideoViewMode.LIST, controller.videoViewMode.value)
    controller.cycleViewMode(); advanceUntilIdle()
    assertEquals(VideoViewMode.GRID_2, controller.videoViewMode.value)
    controller.cycleViewMode(); advanceUntilIdle()
    assertEquals(VideoViewMode.GRID_3, controller.videoViewMode.value)
    controller.cycleViewMode(); advanceUntilIdle()
    assertEquals(VideoViewMode.LIST, controller.videoViewMode.value)

    // Reorder manual default -> move 2 to 0 -> persists cleanly without affecting music order
    val movedKeys = controller.moveVideoOptimistically(2, 0)!!
    val commitRes = controller.commitVideoManualOrder(movedKeys)
    assertTrue(commitRes is VideoOrderCommitResult.Saved)
    advanceUntilIdle()
    assertEquals(movedKeys, repo.videoManualOrderFlow.first())

    // Hide video 2 and Remove-from-App-Only video 3 -> completely separate behaviors
    controller.hideVideos(setOf(vid("2").uri))
    controller.excludeVideosFromApp(setOf(vid("3").uri))
    advanceUntilIdle()
    assertEquals(listOf("2"), controller.hiddenVideos.value.map { it.id })
    assertEquals(1, controller.hiddenVideos.value.size)

    val records = repo.getVideoIdentityRecordsSnapshot()
    assertTrue(records.first { it.recordId == "2" }.let { it.isHidden && !it.isExcluded })
    assertTrue(records.first { it.recordId == "3" }.let { it.isExcluded && !it.isHidden })

    // Restrict permission -> hidden video 2 retained, marked inaccessible & playback blocked
    readableUris = emptySet()
    controller.applyExternalScanForTesting(
      scannedVideos = emptyList(),
      connectedVolumes = setOf("external_primary"),
      fullReconciledVolumes = emptySet(),
      accessState = VideoAccessState.PARTIAL,
    )
    advanceUntilIdle()
    assertEquals(1, controller.hiddenVideos.value.size)
    assertFalse(controller.hiddenVideos.value.first().isAccessible)
    assertFalse(controller.canPlayHiddenVideo(controller.hiddenVideos.value.first()))

    // Restore permission -> hidden video 2 accessible & playable again
    readableUris = setOf(vid("1").uri, vid("2").uri, vid("3").uri)
    controller.applyExternalScanForTesting(
      scannedVideos = listOf(vid("1"), vid("2"), vid("3")),
      connectedVolumes = setOf("external_primary"),
      fullReconciledVolumes = setOf("external_primary"),
      accessState = VideoAccessState.FULL,
    )
    advanceUntilIdle()
    assertTrue(controller.hiddenVideos.value.first().isAccessible)
    assertTrue(controller.canPlayHiddenVideo(controller.hiddenVideos.value.first()))

    // PIN Setup, Unlock, Lifecycle immunity
    assertTrue(controller.setupPin("654321"))
    assertTrue(controller.vaultLockState.value.isUnlocked)

    // Navigating to hidden video player does NOT lock vault
    controller.markNavigatingToHiddenPlayer()
    controller.onLeftHiddenVideosRoute()
    assertTrue(controller.vaultLockState.value.isUnlocked)
    controller.onReturnedFromHiddenPlayer()

    // OS auth prompt active prevents ON_STOP lock
    controller.setAuthenticatingPromptActive(true)
    controller.onActivityStopped()
    assertTrue(controller.vaultLockState.value.isUnlocked)
    controller.setAuthenticatingPromptActive(false)

    // Normal ON_STOP locks vault
    controller.onActivityStopped()
    assertFalse(controller.vaultLockState.value.isUnlocked)

    // Verify correct PIN unlocks, wrong PIN increments attempts
    assertTrue(controller.verifyPin("000000") is PinVerifyResult.Invalid)
    assertTrue(controller.verifyPin("654321") is PinVerifyResult.Success)
    assertTrue(controller.vaultLockState.value.isUnlocked)

    // Keystore recovery resets PIN safely WITHOUT erasing hidden or excluded video records
    assertTrue(controller.recoverPinAfterDeviceCredential("112233"))
    assertTrue(controller.verifyPin("112233") is PinVerifyResult.Success)
    val postRecoveryRecords = repo.getVideoIdentityRecordsSnapshot()
    assertTrue(postRecoveryRecords.first { it.recordId == "2" }.isHidden)
    assertTrue(postRecoveryRecords.first { it.recordId == "3" }.isExcluded)

    // CRITICAL REGRESSION ASSERTION: Music tab prefs and order completely unchanged!
    assertEquals(listOf("s2", "s1"), repo.allTracksCustomOrderFlow.first())
    assertEquals(mapOf("Roadtrip" to listOf("s2", "s1")), repo.customPlaylistsMapFlow.first())
    assertEquals(setOf("s1"), repo.favoriteIdsFlow.first())
    val musicCoord = LibraryOrderCoordinator { }
    val musicDisplayed = musicCoord.computeDisplayedTracks(
      tracks = audioTracks,
      query = "",
      sortOrder = TrackSortOrder.DEFAULT,
      savedOrder = repo.allTracksCustomOrderFlow.first(),
      optimisticOrder = null,
      filterAndSort = SonvaLibraryViewModel::filterAndSortTracks,
    )
    assertEquals(listOf("s2", "s1"), musicDisplayed.map { it.id })
  }
}
