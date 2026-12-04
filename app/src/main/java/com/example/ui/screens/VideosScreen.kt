package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.AmbiguousVideoMatch
import com.example.data.model.VideoAccessState
import com.example.data.model.VideoItem
import com.example.data.model.VideoSortField
import com.example.data.model.VideoSortSpec
import com.example.data.model.VideoViewMode
import com.example.ui.components.GlassCard
import com.example.ui.components.shareVideoItem
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.viewmodel.VideoOrderCommitResult
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun VideosScreen(
  videos: List<VideoItem>,
  query: String,
  hasPermission: Boolean,
  onGrantPermission: () -> Unit,
  onQueryChange: (String) -> Unit,
  onVideoClick: (VideoItem) -> Unit,
  videoAccessState: VideoAccessState = if (hasPermission) VideoAccessState.FULL else VideoAccessState.DENIED,
  viewMode: VideoViewMode = VideoViewMode.LIST,
  sortSpec: VideoSortSpec = VideoSortSpec(),
  reorderHintShown: Boolean = true,
  selectionMode: Boolean = false,
  selectedUris: Set<String> = emptySet(),
  ambiguousMatches: List<AmbiguousVideoMatch> = emptyList(),
  onCycleViewMode: () -> Unit = {},
  onSelectSortField: (VideoSortField) -> Unit = {},
  onMarkReorderHintShown: () -> Unit = {},
  onMoveVideoOptimistically: ((Int, Int) -> List<String>?)? = null,
  onCancelVideoReorder: () -> Unit = {},
  onCommitVideoOrder: (suspend (List<String>) -> VideoOrderCommitResult)? = null,
  onEnterSelectionMode: () -> Unit = {},
  onExitSelectionMode: () -> Unit = {},
  onToggleVideoSelection: (String) -> Unit = {},
  onSelectAllVideos: () -> Unit = {},
  onHideSelectedVideos: () -> Unit = {},
  onExcludeSelectedVideos: () -> Unit = {},
  onOpenHiddenVideos: () -> Unit = {},
  onResolveAmbiguousMatch: (recordId: String, chosenUri: String) -> Unit = { _, _ -> },
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var showRemoveConfirmDialog by remember { mutableStateOf(false) }
  var activeAmbiguousDialogMatch by remember { mutableStateOf<AmbiguousVideoMatch?>(null) }

  BackHandler(enabled = selectionMode) {
    onExitSelectionMode()
  }

  if (showRemoveConfirmDialog && selectedUris.isNotEmpty()) {
    RemoveFromAppConfirmationDialog(
      count = selectedUris.size,
      onCancel = { showRemoveConfirmDialog = false }, // Preserves selection state
      onConfirm = {
        showRemoveConfirmDialog = false
        onExcludeSelectedVideos()
      },
    )
  }

  activeAmbiguousDialogMatch?.let { match ->
    DuplicateVideoDisambiguationDialog(
      match = match,
      onSelectCandidate = { chosenUri ->
        activeAmbiguousDialogMatch = null
        onResolveAmbiguousMatch(match.record.recordId, chosenUri)
      },
      onDismiss = { activeAmbiguousDialogMatch = null },
    )
  }

  val canReorder = sortSpec.field == VideoSortField.MANUAL_DEFAULT &&
    query.isBlank() &&
    !selectionMode &&
    onMoveVideoOptimistically != null &&
    onCommitVideoOrder != null &&
    videos.size >= 2

  val currentKeys by rememberUpdatedState(videos.map { it.identityKey })
  val autoScrollThresholdPx = with(density) { 64.dp.toPx() }
  val maxAutoScrollStepPx = with(density) { 16.dp.toPx() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp, vertical = 12.dp),
  ) {
    // Strictly 3 elements in the top control row below tabs
    VideosTopControlRow(
      query = query,
      viewMode = viewMode,
      sortSpec = sortSpec,
      onQueryChange = onQueryChange,
      onSelectSortField = onSelectSortField,
      onEnterSelectionMode = onEnterSelectionMode,
      onOpenHiddenVideos = onOpenHiddenVideos,
      onCycleViewMode = onCycleViewMode,
    )

    Spacer(Modifier.height(8.dp))

    if (selectionMode) {
      VideoSelectionActionBar(
        selectedCount = selectedUris.size,
        onSelectAll = onSelectAllVideos,
        onHideSelected = onHideSelectedVideos,
        onRemoveFromAppClick = {
          if (selectedUris.isNotEmpty()) {
            showRemoveConfirmDialog = true
          }
        },
        onClose = onExitSelectionMode,
      )
      Spacer(Modifier.height(8.dp))
    }

    if (videoAccessState == VideoAccessState.PARTIAL) {
      VideoPartialAccessBanner(onExpandAccess = onGrantPermission)
      Spacer(Modifier.height(8.dp))
    }

    if (ambiguousMatches.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, glass.cardBorder),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("video_ambiguous_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${strings.videoDuplicateMatchTitle} (${ambiguousMatches.size})",
            style = MaterialTheme.typography.bodySmall,
            color = glass.textPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
          )
          TextButton(
            onClick = { activeAmbiguousDialogMatch = ambiguousMatches.firstOrNull() },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("video_resolve_ambiguous_btn"),
          ) {
            Text(strings.videoDuplicateChooseBtn, fontWeight = FontWeight.Bold)
          }
        }
      }
      Spacer(Modifier.height(8.dp))
    }

    if (sortSpec.field == VideoSortField.MANUAL_DEFAULT &&
      query.isBlank() &&
      !selectionMode &&
      !reorderHintShown &&
      videos.size >= 2
    ) {
      VideoReorderHintBanner(onDismiss = onMarkReorderHintShown)
      Spacer(Modifier.height(8.dp))
    }

    if (videoAccessState == VideoAccessState.DENIED && videos.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(strings.permissionNeededTitle, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
            Spacer(Modifier.height(6.dp))
            Text(strings.permissionNeededBody, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = onGrantPermission,
              colors = ButtonDefaults.buttonColors(containerColor = accent),
              modifier = Modifier
                .height(48.dp)
                .testTag("video_grant_permission_btn"),
            ) {
              Text(strings.grantPermission)
            }
          }
        }
      }
      return
    }

    if (videos.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(strings.noVideosFound, style = MaterialTheme.typography.bodyLarge, color = glass.textSecondary)
      }
      return
    }

    when (viewMode) {
      VideoViewMode.LIST -> {
        val listState = rememberLazyListState()
        val dragState = rememberVideoListDragDropState(
          lazyListState = listState,
          autoScrollThresholdPx = autoScrollThresholdPx,
          maxAutoScrollStepPx = maxAutoScrollStepPx,
          currentVideoKeysProvider = { currentKeys },
          canReorderProvider = { canReorder },
          onMoveOptimistically = { from, to -> onMoveVideoOptimistically?.invoke(from, to) },
          onDragCompleted = { _, finalKeys ->
            val commit = onCommitVideoOrder ?: return@rememberVideoListDragDropState
            scope.launch { commit(finalKeys) }
          },
          onDragCancelled = onCancelVideoReorder,
        )

        LaunchedEffect(dragState.isDragging) {
          if (dragState.isDragging) {
            while (isActive && dragState.isDragging) {
              withFrameNanos { }
              val step = dragState.computeCurrentAutoScrollStepPx()
              if (step != 0f) {
                val consumed = listState.scrollBy(step)
                if (consumed != 0f) dragState.onAutoScrolled(consumed)
              }
            }
          }
        }

        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("videos_list_view")
            .onGloballyPositioned { dragState.updateListCoordinates(it) }
            .pointerInput(dragState) {
              awaitPointerEventScope {
                while (true) {
                  val event = awaitPointerEvent()
                  if (!dragState.isDragging && event.changes.any { it.pressed && !it.previousPressed }) {
                    dragState.onPointerDownAtRest()
                  }
                }
              }
            }
            .pointerInput(dragState, canReorder) {
              if (!canReorder) return@pointerInput
              detectDragGesturesAfterLongPress(
                onDragStart = { startOffset ->
                  if (dragState.onDragStart(startOffset)) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  }
                },
                onDrag = { change, dragAmount ->
                  if (dragState.isDragging) {
                    change.consume()
                    dragState.onDrag(dragAmount.y)
                  }
                },
                onDragEnd = { dragState.onDragEnd() },
                onDragCancel = { dragState.onDragCancel() },
              )
            },
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(videos, key = { it.identityKey }) { video ->
            val isDraggingThis = dragState.draggedItemKey == video.identityKey
            val selected = video.uri in selectedUris

            DisposableEffect(video.identityKey) {
              onDispose { dragState.clearExcludedControlBounds(video.identityKey) }
            }

            VideoListItemCard(
              video = video,
              selectionMode = selectionMode,
              isSelected = selected,
              isDragging = isDraggingThis,
              showDragHandle = canReorder,
              onClick = {
                if (dragState.isClickBlocked) return@VideoListItemCard
                if (selectionMode) {
                  onToggleVideoSelection(video.uri)
                } else {
                  onVideoClick(video)
                }
              },
              onShare = { shareVideoItem(context, video.uri, video.displayTitle, video.path) },
              onSharePositioned = { coords ->
                dragState.updateExcludedControlBounds(video.identityKey, coords)
              },
              modifier = Modifier
                .zIndex(if (isDraggingThis) 10f else 0f)
                .graphicsLayer {
                  if (isDraggingThis) {
                    translationY = dragState.draggingItemOffsetY
                    scaleX = 1.02f
                    scaleY = 1.02f
                  }
                },
            )
          }
        }
      }

      VideoViewMode.GRID_2, VideoViewMode.GRID_3 -> {
        val columnsCount = if (viewMode == VideoViewMode.GRID_2) 2 else 3
        val gridState = rememberLazyGridState()
        val dragState = rememberVideoGridDragDropState(
          lazyGridState = gridState,
          autoScrollThresholdPx = autoScrollThresholdPx,
          maxAutoScrollStepPx = maxAutoScrollStepPx,
          currentVideoKeysProvider = { currentKeys },
          canReorderProvider = { canReorder },
          onMoveOptimistically = { from, to -> onMoveVideoOptimistically?.invoke(from, to) },
          onDragCompleted = { _, finalKeys ->
            val commit = onCommitVideoOrder ?: return@rememberVideoGridDragDropState
            scope.launch { commit(finalKeys) }
          },
          onDragCancelled = onCancelVideoReorder,
        )

        LaunchedEffect(dragState.isDragging) {
          if (dragState.isDragging) {
            while (isActive && dragState.isDragging) {
              withFrameNanos { }
              val step = dragState.computeCurrentAutoScrollStepPx()
              if (step != 0f) {
                val consumed = gridState.scrollBy(step)
                if (consumed != 0f) dragState.onAutoScrolled(consumed)
              }
            }
          }
        }

        LazyVerticalGrid(
          columns = GridCells.Fixed(columnsCount),
          state = gridState,
          modifier = Modifier
            .fillMaxSize()
            .testTag(if (columnsCount == 2) "videos_grid2_view" else "videos_grid3_view")
            .onGloballyPositioned { dragState.updateGridCoordinates(it) }
            .pointerInput(dragState) {
              awaitPointerEventScope {
                while (true) {
                  val event = awaitPointerEvent()
                  if (!dragState.isDragging && event.changes.any { it.pressed && !it.previousPressed }) {
                    dragState.onPointerDownAtRest()
                  }
                }
              }
            }
            .pointerInput(dragState, canReorder) {
              if (!canReorder) return@pointerInput
              detectDragGesturesAfterLongPress(
                onDragStart = { startOffset ->
                  if (dragState.onDragStart(startOffset)) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  }
                },
                onDrag = { change, dragAmount ->
                  if (dragState.isDragging) {
                    change.consume()
                    dragState.onDrag(dragAmount)
                  }
                },
                onDragEnd = { dragState.onDragEnd() },
                onDragCancel = { dragState.onDragCancel() },
              )
            },
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(videos, key = { it.identityKey }) { video ->
            val isDraggingThis = dragState.draggedItemKey == video.identityKey
            val selected = video.uri in selectedUris

            DisposableEffect(video.identityKey) {
              onDispose { dragState.clearExcludedControlBounds(video.identityKey) }
            }

            VideoGridItemCard(
              video = video,
              isCompactThreeCol = columnsCount == 3,
              selectionMode = selectionMode,
              isSelected = selected,
              isDragging = isDraggingThis,
              onClick = {
                if (dragState.isClickBlocked) return@VideoGridItemCard
                if (selectionMode) {
                  onToggleVideoSelection(video.uri)
                } else {
                  onVideoClick(video)
                }
              },
              onShare = { shareVideoItem(context, video.uri, video.displayTitle, video.path) },
              onSharePositioned = { coords ->
                dragState.updateExcludedControlBounds(video.identityKey, coords)
              },
              modifier = Modifier
                .zIndex(if (isDraggingThis) 10f else 0f)
                .graphicsLayer {
                  if (isDraggingThis) {
                    translationX = dragState.draggingOffsetX
                    translationY = dragState.draggingOffsetY
                    scaleX = 1.04f
                    scaleY = 1.04f
                  }
                },
            )
          }
        }
      }
    }
  }
}
