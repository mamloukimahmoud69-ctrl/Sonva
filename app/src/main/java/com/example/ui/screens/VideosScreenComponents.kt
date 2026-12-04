package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.AmbiguousVideoMatch
import com.example.data.model.SonvaThemeMode
import com.example.data.model.SortDirection
import com.example.data.model.VideoItem
import com.example.data.model.VideoSortField
import com.example.data.model.VideoSortSpec
import com.example.data.model.VideoViewMode
import com.example.ui.components.GlassCard
import com.example.ui.components.formatDurationMs
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import java.io.File
import java.text.DateFormat
import java.util.Date

/**
 * Strictly 3 elements in the single top control row:
 * 1) Search input
 * 2) Sort & Manage menu button
 * 3) View Switcher button (List / 2-Col Grid / 3-Col Grid)
 */
@Composable
fun VideosTopControlRow(
  query: String,
  viewMode: VideoViewMode,
  sortSpec: VideoSortSpec,
  onQueryChange: (String) -> Unit,
  onSelectSortField: (VideoSortField) -> Unit,
  onEnterSelectionMode: () -> Unit,
  onOpenHiddenVideos: () -> Unit,
  onCycleViewMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  var menuExpanded by remember { mutableStateOf(false) }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .testTag("videos_top_control_row"),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // 1) Search Input
    OutlinedTextField(
      value = query,
      onValueChange = onQueryChange,
      singleLine = true,
      leadingIcon = {
        Icon(
          Icons.Rounded.Search,
          contentDescription = stringResource(R.string.cd_search),
          tint = glass.textSecondary,
          modifier = Modifier.size(20.dp),
        )
      },
      trailingIcon = {
        if (query.isNotEmpty()) {
          IconButton(
            onClick = { onQueryChange("") },
            modifier = Modifier.testTag("video_search_clear"),
          ) {
            Icon(
              Icons.Rounded.Close,
              contentDescription = strings.cancel,
              tint = glass.textSecondary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      },
      placeholder = {
        Text(
          text = strings.searchVideosHint,
          color = glass.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      shape = RoundedCornerShape(16.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = when (glass.themeMode) {
          SonvaThemeMode.LIGHT -> Color.White
          SonvaThemeMode.DARK -> Color(0xFF121215)
          SonvaThemeMode.COLORFUL -> Color(0xFF1F2238).copy(alpha = 0.80f)
        },
        unfocusedContainerColor = when (glass.themeMode) {
          SonvaThemeMode.LIGHT -> Color.White
          SonvaThemeMode.DARK -> Color(0xFF0E0E11)
          SonvaThemeMode.COLORFUL -> Color(0xFF1F2238).copy(alpha = 0.72f)
        },
        focusedBorderColor = accent,
        unfocusedBorderColor = glass.cardBorder,
        focusedTextColor = glass.textPrimary,
        unfocusedTextColor = glass.textPrimary,
      ),
      modifier = Modifier
        .weight(1f)
        .heightIn(min = 48.dp)
        .testTag("video_search_input"),
    )

    // 2) Sort & Manage Button + Menu
    Box {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (sortSpec.field != VideoSortField.MANUAL_DEFAULT) accent.copy(alpha = 0.22f) else glass.pillFill,
        border = BorderStroke(
          1.dp,
          if (sortSpec.field != VideoSortField.MANUAL_DEFAULT) accent else glass.cardBorder,
        ),
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .clickable { menuExpanded = true }
          .testTag("video_sort_manage_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Sort,
            contentDescription = stringResource(R.string.cd_video_sort_manage),
            tint = if (sortSpec.field != VideoSortField.MANUAL_DEFAULT) accent else glass.textPrimary,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
        modifier = Modifier.testTag("video_sort_manage_menu"),
      ) {
        VideoSortField.entries.forEach { field ->
          val isSelected = sortSpec.field == field
          val label = when (field) {
            VideoSortField.MANUAL_DEFAULT -> strings.videoSortManual
            VideoSortField.DATE_ADDED -> strings.videoSortDateAdded
            VideoSortField.TITLE -> strings.videoSortTitle
            VideoSortField.DURATION -> strings.videoSortDuration
            VideoSortField.SIZE -> strings.videoSortSize
          }
          val tag = when (field) {
            VideoSortField.MANUAL_DEFAULT -> "video_sort_manual"
            VideoSortField.DATE_ADDED -> "video_sort_date_added"
            VideoSortField.TITLE -> "video_sort_title"
            VideoSortField.DURATION -> "video_sort_duration"
            VideoSortField.SIZE -> "video_sort_size"
          }
          DropdownMenuItem(
            text = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = label,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  color = if (isSelected) accent else glass.textPrimary,
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (field.supportsDirectionToggle) {
                  val dir = if (isSelected) sortSpec.direction else field.defaultDirection()
                  Icon(
                    imageVector = if (dir == SortDirection.ASCENDING) {
                      Icons.Rounded.ArrowUpward
                    } else {
                      Icons.Rounded.ArrowDownward
                    },
                    contentDescription = if (dir == SortDirection.ASCENDING) {
                      strings.videoSortAsc
                    } else {
                      strings.videoSortDesc
                    },
                    tint = if (isSelected) accent else glass.textMuted,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            },
            leadingIcon = {
              if (isSelected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
              }
            },
            onClick = {
              onSelectSortField(field)
              menuExpanded = false
            },
            modifier = Modifier.testTag(tag),
          )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        DropdownMenuItem(
          text = { Text(strings.videoSelectAction, fontWeight = FontWeight.Medium) },
          leadingIcon = {
            Icon(Icons.Rounded.CheckCircle, contentDescription = stringResource(R.string.cd_select_videos))
          },
          onClick = {
            menuExpanded = false
            onEnterSelectionMode()
          },
          modifier = Modifier.testTag("video_menu_select_videos"),
        )

        DropdownMenuItem(
          text = { Text(strings.hiddenVideosTitle, fontWeight = FontWeight.Medium) },
          leadingIcon = {
            Icon(Icons.Rounded.Lock, contentDescription = stringResource(R.string.cd_hidden_videos))
          },
          onClick = {
            menuExpanded = false
            onOpenHiddenVideos()
          },
          modifier = Modifier.testTag("video_menu_hidden_videos"),
        )
      }
    }

    // 3) View Mode Switcher (3 modes only: LIST -> GRID_2 -> GRID_3)
    val viewIcon = when (viewMode) {
      VideoViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
      VideoViewMode.GRID_2 -> Icons.Rounded.GridView
      VideoViewMode.GRID_3 -> Icons.Rounded.Apps
    }
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = glass.pillFill,
      border = BorderStroke(1.dp, glass.cardBorder),
      modifier = Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onCycleViewMode)
        .testTag("video_view_switch_button"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = viewIcon,
          contentDescription = stringResource(R.string.cd_video_view_switch),
          tint = glass.textPrimary,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@Composable
fun VideoSelectionActionBar(
  selectedCount: Int,
  onSelectAll: () -> Unit,
  onHideSelected: () -> Unit,
  onRemoveFromAppClick: () -> Unit,
  onClose: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = accent.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("video_selection_bar"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      IconButton(
        onClick = onClose,
        modifier = Modifier
          .size(48.dp)
          .testTag("video_selection_close"),
      ) {
        Icon(Icons.Rounded.Close, contentDescription = strings.cancel, tint = glass.textPrimary)
      }

      Text(
        text = "${strings.videoSelectedCountLabel}: $selectedCount",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = glass.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      IconButton(
        onClick = onSelectAll,
        modifier = Modifier
          .size(48.dp)
          .testTag("video_select_all_btn"),
      ) {
        Icon(Icons.Rounded.SelectAll, contentDescription = strings.videoSelectAll, tint = glass.textPrimary)
      }

      TextButton(
        onClick = onHideSelected,
        enabled = selectedCount > 0,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("video_hide_selected_btn"),
      ) {
        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(strings.videoHideSelected, fontWeight = FontWeight.SemiBold)
      }

      TextButton(
        onClick = onRemoveFromAppClick,
        enabled = selectedCount > 0,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("video_remove_selected_btn"),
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
}

@Composable
fun RemoveFromAppConfirmationDialog(
  count: Int,
  onCancel: () -> Unit,
  onConfirm: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  AlertDialog(
    onDismissRequest = onCancel,
    modifier = Modifier.testTag("video_remove_confirm_dialog"),
    title = { Text(strings.videoRemoveConfirmTitle, fontWeight = FontWeight.Bold) },
    text = { Text(String.format(strings.videoRemoveConfirmBody, count)) },
    confirmButton = {
      TextButton(
        onClick = onConfirm,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("video_remove_confirm_btn"),
      ) {
        Text(
          strings.videoRemoveConfirmBtn,
          color = MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(
        onClick = onCancel,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("video_remove_cancel_btn"),
      ) {
        Text(strings.cancel)
      }
    },
  )
}

@Composable
fun DuplicateVideoDisambiguationDialog(
  match: AmbiguousVideoMatch,
  onSelectCandidate: (candidateUri: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val dateFormatter = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("video_duplicate_dialog"),
    title = { Text(strings.videoDuplicateMatchTitle, fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = strings.videoDuplicateMatchBody,
          style = MaterialTheme.typography.bodySmall,
          color = glass.textSecondary,
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(match.candidates, key = { it.uri }) { candidate ->
            GlassCard(
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = candidate.displayName.ifBlank { candidate.displayTitle },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = glass.textPrimary,
                )
                if (candidate.bucketName.isNotBlank()) {
                  Text(
                    text = candidate.bucketName,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                  )
                }
                if (candidate.relativePath.isNotBlank()) {
                  Text(
                    text = candidate.relativePath,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textMuted,
                  )
                }
                val addedText = if (candidate.dateAddedSec > 0L) {
                  dateFormatter.format(Date(candidate.dateAddedSec * 1000L))
                } else ""
                if (addedText.isNotBlank()) {
                  Text(
                    text = addedText,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textMuted,
                  )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                  onClick = { onSelectCandidate(candidate.uri) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("video_choose_copy_${candidate.id}"),
                ) {
                  Text(strings.videoDuplicateChooseBtn, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text(strings.cancel)
      }
    },
  )
}

@Composable
fun VideoPartialAccessBanner(
  onExpandAccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = accent.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("video_partial_access_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
      Text(
        text = strings.videoPartialAccessBanner,
        style = MaterialTheme.typography.bodySmall,
        color = glass.textPrimary,
        modifier = Modifier.weight(1f),
      )
      TextButton(
        onClick = onExpandAccess,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("video_expand_access_btn"),
      ) {
        Text(strings.videoExpandAccessBtn, color = accent, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun VideoReorderHintBanner(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = glass.pillFill,
    border = BorderStroke(1.dp, glass.cardBorder),
    modifier = modifier
      .fillMaxWidth()
      .testTag("video_reorder_hint_banner"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Rounded.DragIndicator, contentDescription = null, tint = glass.textMuted, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = strings.videoReorderHint,
        style = MaterialTheme.typography.labelMedium,
        color = glass.textSecondary,
        modifier = Modifier.weight(1f),
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .size(48.dp)
          .testTag("video_reorder_hint_dismiss"),
      ) {
        Icon(Icons.Rounded.Close, contentDescription = strings.cancel, tint = glass.textMuted, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
fun VideoListItemCard(
  video: VideoItem,
  selectionMode: Boolean,
  isSelected: Boolean,
  isDragging: Boolean,
  showDragHandle: Boolean,
  onClick: () -> Unit,
  onShare: () -> Unit,
  onSharePositioned: (LayoutCoordinates) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val thumbModel: Any? = remember(video.thumbnailUri) {
    video.thumbnailUri.takeIf { it.isNotBlank() }?.let { raw ->
      val uri = Uri.parse(raw)
      if (uri.scheme == "file") File(uri.path.orEmpty()) else uri
    }
  }

  GlassCard(
    onClick = onClick,
    borderColor = when {
      isSelected -> accent
      isDragging -> accent
      else -> glass.cardBorder
    },
    modifier = modifier
      .fillMaxWidth()
      .testTag("video_card_${video.id}"),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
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
          .size(width = 114.dp, height = 70.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
      ) {
        if (thumbModel != null) {
          SubcomposeAsyncImage(
            model = thumbModel,
            contentDescription = stringResource(R.string.cd_video_thumbnail),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            Icons.Rounded.Videocam,
            contentDescription = stringResource(R.string.cd_video_thumbnail),
            tint = glass.textSecondary,
          )
        }

        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.65f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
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
          color = glass.textPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          if (video.resolutionLabel.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = accent.copy(alpha = 0.22f),
            ) {
              Text(
                text = video.resolutionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          if (video.bucketName.isNotBlank()) {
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

      if (showDragHandle && !selectionMode) {
        Icon(
          Icons.Rounded.DragIndicator,
          contentDescription = null,
          tint = glass.textMuted,
          modifier = Modifier
            .padding(end = 2.dp)
            .size(18.dp),
        )
      }

      if (!selectionMode) {
        IconButton(
          onClick = onShare,
          modifier = Modifier
            .size(48.dp)
            .onGloballyPositioned(onSharePositioned)
            .testTag("video_share_${video.id}"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, tint = glass.textSecondary)
        }
      }
    }
  }
}

@Composable
fun VideoGridItemCard(
  video: VideoItem,
  isCompactThreeCol: Boolean,
  selectionMode: Boolean,
  isSelected: Boolean,
  isDragging: Boolean,
  onClick: () -> Unit,
  onShare: () -> Unit,
  onSharePositioned: (LayoutCoordinates) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val thumbModel: Any? = remember(video.thumbnailUri) {
    video.thumbnailUri.takeIf { it.isNotBlank() }?.let { raw ->
      val uri = Uri.parse(raw)
      if (uri.scheme == "file") File(uri.path.orEmpty()) else uri
    }
  }

  GlassCard(
    onClick = onClick,
    borderColor = when {
      isSelected -> accent
      isDragging -> accent
      else -> glass.cardBorder
    },
    modifier = modifier
      .fillMaxWidth()
      .testTag("video_card_${video.id}"),
  ) {
    Column(modifier = Modifier.padding(if (isCompactThreeCol) 6.dp else 8.dp)) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(if (isCompactThreeCol) 1.0f else 16f / 10f)
          .clip(RoundedCornerShape(if (isCompactThreeCol) 10.dp else 12.dp))
          .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
      ) {
        if (thumbModel != null) {
          SubcomposeAsyncImage(
            model = thumbModel,
            contentDescription = stringResource(R.string.cd_video_thumbnail),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            Icons.Rounded.Videocam,
            contentDescription = stringResource(R.string.cd_video_thumbnail),
            tint = glass.textSecondary,
          )
        }

        if (selectionMode) {
          Box(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(4.dp)
              .size(22.dp)
              .clip(CircleShape)
              .background(if (isSelected) accent else Color.Black.copy(alpha = 0.65f))
              .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            if (isSelected) {
              Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
          }
        } else if (!isCompactThreeCol) {
          IconButton(
            onClick = onShare,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .size(48.dp)
              .onGloballyPositioned(onSharePositioned)
              .testTag("video_share_${video.id}"),
          ) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.52f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
          }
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
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
          )
        }
      }

      Spacer(Modifier.height(6.dp))

      Text(
        text = video.displayTitle,
        style = if (isCompactThreeCol) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
        color = glass.textPrimary,
        maxLines = if (isCompactThreeCol) 1 else 2,
        overflow = TextOverflow.Ellipsis,
      )

      if (!isCompactThreeCol && video.bucketName.isNotBlank()) {
        Spacer(Modifier.height(2.dp))
        Text(
          text = video.bucketName,
          style = MaterialTheme.typography.labelSmall,
          color = glass.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
