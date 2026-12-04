package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.HiddenVaultLockState
import com.example.data.model.VideoAccessState
import com.example.data.model.VideoItem
import com.example.ui.components.GlassAppBar
import com.example.ui.components.GlassCard
import com.example.ui.components.formatDurationMs
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.viewmodel.PinChangeResult
import com.example.ui.viewmodel.PinVerifyResult
import java.io.File

@Composable
fun FlagSecureEffect(
  enabled: Boolean,
  manageStandalone: Boolean = true,
) {
  val context = LocalContext.current
  val activity = context as? Activity
  if (manageStandalone && activity != null) {
    DisposableEffect(activity, enabled) {
      val window = activity.window
      if (enabled) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
      } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
      }
      onDispose {
        if (enabled) {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }
    }
  }
}

@Composable
fun HiddenVideosScreen(
  hiddenVideos: List<VideoItem>,
  lockState: HiddenVaultLockState,
  videoAccessState: VideoAccessState,
  selectionMode: Boolean,
  selectedUris: Set<String>,
  onBack: () -> Unit,
  onGrantPermission: () -> Unit,
  onPlayHiddenVideo: (VideoItem) -> Unit,
  onUnhideVideos: (Set<String>) -> Unit,
  onExcludeVideosFromApp: (Set<String>) -> Unit,
  onEnterSelectionMode: () -> Unit,
  onExitSelectionMode: () -> Unit,
  onToggleSelection: (String) -> Unit,
  onSelectAll: () -> Unit,
  onVerifyPin: suspend (String) -> PinVerifyResult,
  onSetupPin: suspend (String) -> Boolean,
  onChangePin: suspend (String, String) -> PinChangeResult,
  onRecoverPinAfterDeviceCredential: suspend (String) -> Boolean,
  onBiometricSucceeded: suspend () -> Unit,
  onToggleBiometric: (Boolean) -> Unit,
  onSetAuthenticatingPrompt: (Boolean) -> Unit,
  onLockNow: () -> Unit,
  manageFlagSecureLocally: Boolean = true,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary

  if (manageFlagSecureLocally) {
    FlagSecureEffect(enabled = true, manageStandalone = true)
  }

  var showVaultMenu by remember { mutableStateOf(false) }
  var showChangePinDialog by remember { mutableStateOf(false) }
  var pendingRemoveUris by remember { mutableStateOf<Set<String>?>(null) }

  BackHandler {
    if (selectionMode && lockState.isUnlocked) {
      onExitSelectionMode()
    } else {
      onBack()
    }
  }

  pendingRemoveUris?.let { targets ->
    if (targets.isNotEmpty()) {
      RemoveFromAppConfirmationDialog(
        count = targets.size,
        onCancel = { pendingRemoveUris = null }, // Selection remains intact
        onConfirm = {
          pendingRemoveUris = null
          onExcludeVideosFromApp(targets)
        },
      )
    }
  }

  if (showChangePinDialog) {
    ChangePinDialog(
      onDismiss = { showChangePinDialog = false },
      onChangePin = onChangePin,
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .navigationBarsPadding()
      .testTag("hidden_videos_screen"),
  ) {
    GlassAppBar(
      title = strings.hiddenVideosTitle,
      subtitle = strings.hiddenVaultSubtitle,
      showBack = true,
      onBackClick = onBack,
      actions = {
        if (lockState.isUnlocked) {
          IconButton(
            onClick = {
              if (selectionMode) onExitSelectionMode() else onEnterSelectionMode()
            },
            modifier = Modifier
              .size(48.dp)
              .testTag("hidden_select_mode_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = stringResource(R.string.cd_select_videos),
              tint = if (selectionMode) accent else glass.textPrimary,
            )
          }

          Box {
            IconButton(
              onClick = { showVaultMenu = true },
              modifier = Modifier
                .size(48.dp)
                .testTag("hidden_vault_menu_btn"),
            ) {
              Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = glass.textPrimary)
            }

            DropdownMenu(
              expanded = showVaultMenu,
              onDismissRequest = { showVaultMenu = false },
              modifier = Modifier.testTag("hidden_vault_menu"),
            ) {
              DropdownMenuItem(
                text = { Text(strings.vaultChangePinTitle) },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                onClick = {
                  showVaultMenu = false
                  showChangePinDialog = true
                },
                modifier = Modifier.testTag("hidden_menu_change_pin"),
              )

              if (lockState.biometricAvailable) {
                DropdownMenuItem(
                  text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(strings.vaultBiometricToggle)
                      }
                      Spacer(Modifier.width(8.dp))
                      Switch(
                        checked = lockState.biometricEnabled,
                        onCheckedChange = { onToggleBiometric(it) },
                        modifier = Modifier.testTag("hidden_biometric_switch"),
                      )
                    }
                  },
                  leadingIcon = { Icon(Icons.Rounded.Fingerprint, contentDescription = null) },
                  onClick = { onToggleBiometric(!lockState.biometricEnabled) },
                  modifier = Modifier.testTag("hidden_menu_biometric"),
                )
              }

              DropdownMenuItem(
                text = { Text(stringResource(R.string.cd_lock_vault)) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                onClick = {
                  showVaultMenu = false
                  onLockNow()
                },
                modifier = Modifier.testTag("hidden_menu_lock_now"),
              )
            }
          }
        }
      },
    )

    if (!lockState.isUnlocked) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        HiddenVaultAuthGate(
          lockState = lockState,
          onVerifyPin = onVerifyPin,
          onSetupPin = onSetupPin,
          onRecoverPinAfterDeviceCredential = onRecoverPinAfterDeviceCredential,
          onBiometricSucceeded = onBiometricSucceeded,
          onSetAuthenticatingPrompt = onSetAuthenticatingPrompt,
        )
      }
      return
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
      if (selectionMode) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = accent.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("hidden_selection_bar"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onExitSelectionMode,
              modifier = Modifier
                .size(48.dp)
                .testTag("hidden_selection_close"),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = strings.cancel, tint = glass.textPrimary)
            }

            Text(
              text = "${strings.videoSelectedCountLabel}: ${selectedUris.size}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = glass.textPrimary,
              modifier = Modifier.weight(1f),
            )

            IconButton(
              onClick = onSelectAll,
              modifier = Modifier
                .size(48.dp)
                .testTag("hidden_select_all_btn"),
            ) {
              Icon(Icons.Rounded.SelectAll, contentDescription = strings.videoSelectAll, tint = glass.textPrimary)
            }

            TextButton(
              enabled = selectedUris.isNotEmpty(),
              onClick = { onUnhideVideos(selectedUris) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("hidden_unhide_selected_btn"),
            ) {
              Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.videoUnhide, fontWeight = FontWeight.SemiBold)
            }

            TextButton(
              enabled = selectedUris.isNotEmpty(),
              onClick = {
                if (selectedUris.isNotEmpty()) pendingRemoveUris = selectedUris
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("hidden_remove_selected_btn"),
            ) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                strings.videoRemoveFromApp,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
        Spacer(Modifier.height(8.dp))
      }

      if (videoAccessState != VideoAccessState.FULL) {
        VideoPartialAccessBanner(onExpandAccess = onGrantPermission)
        Spacer(Modifier.height(8.dp))
      }

      if (hiddenVideos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = glass.textMuted, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(10.dp))
            Text(
              text = strings.hiddenVaultEmpty,
              style = MaterialTheme.typography.bodyLarge,
              color = glass.textSecondary,
              modifier = Modifier.testTag("hidden_vault_empty_text"),
            )
          }
        }
        return
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(hiddenVideos, key = { it.identityKey }) { video ->
          val selected = video.uri in selectedUris
          HiddenVideoCard(
            video = video,
            selectionMode = selectionMode,
            isSelected = selected,
            onCardClick = {
              if (selectionMode) {
                onToggleSelection(video.uri)
              } else if (video.isAccessible) {
                onPlayHiddenVideo(video)
              }
            },
            onExpandAccess = onGrantPermission,
            onUnhide = { onUnhideVideos(setOf(video.uri)) },
            onRemoveFromApp = { pendingRemoveUris = setOf(video.uri) },
          )
        }
      }
    }
  }
}

@Composable
private fun HiddenVideoCard(
  video: VideoItem,
  selectionMode: Boolean,
  isSelected: Boolean,
  onCardClick: () -> Unit,
  onExpandAccess: () -> Unit,
  onUnhide: () -> Unit,
  onRemoveFromApp: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val accessible = video.isAccessible

  val thumbModel: Any? = remember(video.thumbnailUri, accessible) {
    if (!accessible) null
    else video.thumbnailUri.takeIf { it.isNotBlank() }?.let { raw ->
      val uri = Uri.parse(raw)
      if (uri.scheme == "file") File(uri.path.orEmpty()) else uri
    }
  }

  GlassCard(
    onClick = if (selectionMode || accessible) onCardClick else null,
    borderColor = when {
      isSelected -> accent
      !accessible -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
      else -> glass.cardBorder
    },
    modifier = Modifier
      .fillMaxWidth()
      .testTag(if (accessible) "hidden_video_card_${video.id}" else "hidden_video_inaccessible_${video.id}"),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (selectionMode) {
          Icon(
            imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
            contentDescription = null,
            tint = if (isSelected) accent else glass.textSecondary,
            modifier = Modifier
              .padding(end = 8.dp)
              .size(24.dp),
          )
        }

        Box(
          modifier = Modifier
            .size(width = 112.dp, height = 68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = if (accessible) 0.55f else 0.78f)),
          contentAlignment = Alignment.Center,
        ) {
          if (accessible && thumbModel != null) {
            SubcomposeAsyncImage(
              model = thumbModel,
              contentDescription = stringResource(R.string.cd_video_thumbnail),
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
          } else if (!accessible) {
            Icon(
              Icons.Rounded.WarningAmber,
              contentDescription = strings.videoHiddenInaccessibleBadge,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(26.dp),
            )
          } else {
            Icon(
              Icons.Rounded.Videocam,
              contentDescription = stringResource(R.string.cd_video_thumbnail),
              tint = glass.textSecondary,
            )
          }

          Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.Black.copy(alpha = 0.72f),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(4.dp),
          ) {
            Text(
              text = formatDurationMs(video.durationMs),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            )
          }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = video.displayTitle,
            style = MaterialTheme.typography.titleSmall,
            color = if (accessible) glass.textPrimary else glass.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.height(4.dp))
          if (!accessible) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
              modifier = Modifier.testTag("hidden_inaccessible_badge_${video.id}"),
            ) {
              Text(
                text = strings.videoHiddenInaccessibleBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          } else if (video.bucketName.isNotBlank()) {
            Text(
              text = video.bucketName,
              style = MaterialTheme.typography.bodySmall,
              color = glass.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (!accessible) {
        Spacer(Modifier.height(6.dp))
        Text(
          text = strings.videoHiddenInaccessibleMsg,
          style = MaterialTheme.typography.bodySmall,
          color = glass.textMuted,
        )
        Spacer(Modifier.height(6.dp))
        Button(
          onClick = onExpandAccess,
          colors = ButtonDefaults.buttonColors(containerColor = accent),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("hidden_grant_access_${video.id}"),
        ) {
          Text(strings.videoExpandAccessBtn, fontWeight = FontWeight.SemiBold)
        }
      }

      if (!selectionMode) {
        Spacer(Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(
            onClick = onUnhide,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("hidden_unhide_${video.id}"),
          ) {
            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.videoUnhide)
          }
          TextButton(
            onClick = onRemoveFromApp,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("hidden_remove_${video.id}"),
          ) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(strings.videoRemoveFromApp, color = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
  }
}
