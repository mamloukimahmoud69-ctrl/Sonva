package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.AudioTrack
import com.example.data.model.SonvaThemeMode
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.theme.SonvaGlassTokens
import java.io.File
import java.util.Locale

val SonvaActionPillCornerRadius = 14.dp
val SonvaActionPillShape = RoundedCornerShape(SonvaActionPillCornerRadius)

@Immutable
data class SonvaBevelGlassStyle(
  val baseFill: Color,
  val bevelBrush: Brush,
  val borderBrush: Brush,
)

@Composable
fun rememberSonvaBevelGlassStyle(
  glass: SonvaGlassTokens = LocalSonvaGlass.current,
): SonvaBevelGlassStyle {
  return remember(glass.isLight) {
    SonvaBevelGlassStyle(
      baseFill = if (glass.isLight) {
        Color(0xFFD9DDE5).copy(alpha = 0.44f)
      } else {
        Color(0xFF282A30).copy(alpha = 0.40f)
      },
      bevelBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to Color.White.copy(alpha = if (glass.isLight) 0.40f else 0.18f),
          0.34f to Color.Transparent,
          0.72f to Color.Black.copy(alpha = if (glass.isLight) 0.04f else 0.14f),
          1.00f to Color.Black.copy(alpha = if (glass.isLight) 0.10f else 0.28f),
        ),
      ),
      borderBrush = Brush.verticalGradient(
        listOf(
          Color.White.copy(alpha = if (glass.isLight) 0.72f else 0.34f),
          Color.Black.copy(alpha = if (glass.isLight) 0.16f else 0.32f),
        ),
      ),
    )
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = MaterialTheme.shapes.medium,
  fillColor: Color? = null,
  borderColor: Color? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val glass = LocalSonvaGlass.current
  val effectiveFill = fillColor ?: glass.cardFill
  val effectiveBorder = borderColor ?: glass.cardBorder
  val clickMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier

  Surface(
    modifier = clickMod,
    shape = shape,
    color = effectiveFill,
    border = BorderStroke(1.dp, effectiveBorder),
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
  ) {
    Column(content = content)
  }
}

@Composable
fun SonvaBrandHeader(
  subtitle: String,
  modifier: Modifier = Modifier,
  greeting: String? = null,
  trailingIcon: ImageVector? = null,
  trailingContentDescription: String? = null,
  trailingTestTag: String? = null,
  onTrailingClick: (() -> Unit)? = null,
  extraTrailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(
      modifier = modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(13.dp),
        color = glass.cardFill,
        border = BorderStroke(1.dp, glass.cardBorder),
        modifier = Modifier.size(44.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.circle_logo),
          contentDescription = stringResource(R.string.cd_sonva_logo),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .padding(5.dp)
            .clip(CircleShape),
        )
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Image(
            painter = painterResource(if (glass.isLight) R.drawable.sonva_b else R.drawable.sonva_w),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Fit,
            alignment = Alignment.CenterStart,
            modifier = Modifier.height(21.dp),
          )
          if (!greeting.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
              text = greeting,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = glass.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .weight(1f, fill = false)
                .testTag("header_greeting_text"),
            )
          }
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = accent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (extraTrailingContent != null) {
        Spacer(Modifier.width(8.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          content = extraTrailingContent,
        )
      }

      if (trailingIcon != null && onTrailingClick != null) {
        Spacer(Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = glass.cardFill,
          border = BorderStroke(1.dp, glass.cardBorder),
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onTrailingClick)
            .let { if (trailingTestTag != null) it.testTag(trailingTestTag) else it },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = trailingIcon,
              contentDescription = trailingContentDescription,
              tint = glass.textPrimary,
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun GlassAppBar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  showBack: Boolean = false,
  onBackClick: () -> Unit = {},
  actions: @Composable RowScope.() -> Unit = {},
) {
  val glass = LocalSonvaGlass.current
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(
      modifier = modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (showBack) {
        IconButton(
          onClick = onBackClick,
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(glass.pillFill)
            .border(1.dp, glass.cardBorder, RoundedCornerShape(14.dp))
            .testTag("appbar_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = glass.textPrimary,
          )
        }
        Spacer(Modifier.width(12.dp))
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = glass.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = glass.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = actions,
      )
    }
  }
}

@Composable
fun AlbumArtImage(
  artUri: String?,
  modifier: Modifier = Modifier,
  size: Dp = 52.dp,
  cornerRadius: Dp = 12.dp,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val modelData: Any? = remember(artUri) {
    val clean = artUri?.trim().orEmpty()
    when {
      clean.isEmpty() -> null
      clean.startsWith("/") -> File(clean)
      else -> Uri.parse(clean)
    }
  }

  SubcomposeAsyncImage(
    model = modelData,
    contentDescription = stringResource(R.string.cd_album_art),
    contentScale = ContentScale.Crop,
    modifier = modifier
      .size(size)
      .clip(shape),
    loading = {
      Image(
        painter = painterResource(R.drawable.albume),
        contentDescription = stringResource(R.string.cd_album_art),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
    },
    error = {
      Image(
        painter = painterResource(R.drawable.albume),
        contentDescription = stringResource(R.string.cd_album_art),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionsBottomSheet(
  track: AudioTrack,
  isFavorite: Boolean,
  onDismiss: () -> Unit,
  onPlayNow: () -> Unit = {},
  onPlayNext: () -> Unit = {},
  onToggleFavorite: () -> Unit,
  onAddToPlaylist: () -> Unit,
  onOpenLyrics: () -> Unit,
  onOpenEqualizer: () -> Unit,
  onOpenCutter: () -> Unit,
  onShare: () -> Unit,
) {
  val glass = LocalSonvaGlass.current
  val strings = LocalSonvaStrings.current
  val accent = MaterialTheme.colorScheme.primary
  var showTrackInfo by remember { mutableStateOf(false) }

  if (showTrackInfo) {
    AlertDialog(
      onDismissRequest = { showTrackInfo = false },
      title = { Text(strings.trackDetails, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("${track.displayTitle}", fontWeight = FontWeight.SemiBold)
          Text("${strings.artistLabel}: ${track.displayArtist}")
          if (track.album.isNotBlank()) {
            Text("${strings.albumLabel}: ${track.album}")
          }
          Text("${strings.durationLabel}: ${formatDurationMs(track.durationMs)}")
          if (!track.path.isNullOrBlank()) {
            Text(
              text = "${strings.folderLabel}: ${track.path}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showTrackInfo = false; onDismiss() }) {
          Text(strings.done)
        }
      },
    )
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = when (glass.themeMode) {
      SonvaThemeMode.LIGHT -> Color(0xFFFDFEFF)
      SonvaThemeMode.DARK -> Color(0xFF0B0B0D)
      SonvaThemeMode.COLORFUL -> Color(0xFF141B29)
    },
    contentColor = glass.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 26.dp),
    ) {
      SheetActionRow(
        icon = Icons.Rounded.PlayArrow,
        label = strings.playNow,
        testTag = "sheet_play_now_btn",
        onClick = { onDismiss(); onPlayNow() },
      )
      SheetActionRow(
        icon = Icons.Rounded.QueuePlayNext,
        label = strings.playNext,
        testTag = "sheet_play_next_btn",
        onClick = { onDismiss(); onPlayNext() },
      )
      SheetActionRow(
        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        label = if (isFavorite) strings.removeFromFavorites else strings.addToFavorites,
        tint = if (isFavorite) accent else glass.textPrimary,
        testTag = "sheet_favorite_btn",
        onClick = { onToggleFavorite(); onDismiss() },
      )
      SheetActionRow(
        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
        label = strings.addToPlaylist,
        testTag = "sheet_add_playlist_btn",
        onClick = { onDismiss(); onAddToPlaylist() },
      )
      SheetActionRow(
        icon = Icons.Rounded.Share,
        label = strings.shareTrack,
        testTag = "sheet_share_btn",
        onClick = { onDismiss(); onShare() },
      )
      SheetActionRow(
        icon = Icons.Rounded.Info,
        label = strings.trackDetails,
        testTag = "sheet_info_btn",
        onClick = { showTrackInfo = true },
      )
      HorizontalDivider(color = glass.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
      SheetActionRow(
        icon = Icons.Rounded.Lyrics,
        label = strings.lyrics,
        testTag = "sheet_lyrics_btn",
        onClick = { onDismiss(); onOpenLyrics() },
      )
      SheetActionRow(
        icon = Icons.Rounded.GraphicEq,
        label = strings.equalizer,
        testTag = "sheet_eq_btn",
        onClick = { onDismiss(); onOpenEqualizer() },
      )
      SheetActionRow(
        icon = Icons.Rounded.ContentCut,
        label = strings.audioCutter,
        testTag = "sheet_cutter_btn",
        onClick = { onDismiss(); onOpenCutter() },
      )
    }
  }
}

@Composable
private fun SheetActionRow(
  icon: ImageVector,
  label: String,
  testTag: String,
  tint: Color = LocalSonvaGlass.current.textPrimary,
  onClick: () -> Unit,
) {
  val glass = LocalSonvaGlass.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 13.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    Spacer(Modifier.width(16.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = glass.textPrimary,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
fun AddToPlaylistDialog(
  playlistNames: List<String>,
  onDismiss: () -> Unit,
  onSelectPlaylist: (String) -> Unit,
  onCreateNewPlaylist: (String) -> Unit,
  playlistCounts: Map<String, Int> = emptyMap(),
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  var showCreate by remember { mutableStateOf(false) }

  if (showCreate) {
    PlaylistNameDialog(
      title = strings.createPlaylist,
      initialValue = "",
      onDismiss = { showCreate = false },
      onConfirm = { newName ->
        showCreate = false
        onCreateNewPlaylist(newName)
        onDismiss()
      },
    )
    return
  }

  val containerBg = if (glass.isLight) Color(0xFFF7F8FC) else Color(0xFF1D1539)
  val borderCol = if (glass.isLight) glass.cardBorder else Color.White.copy(alpha = 0.14f)

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = containerBg,
      border = BorderStroke(1.dp, borderCol),
      tonalElevation = 0.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(22.dp),
      ) {
        Text(
          text = strings.addToPlaylist,
          style = MaterialTheme.typography.titleLarge,
          color = glass.textPrimary,
          fontWeight = FontWeight.Bold,
        )

        Spacer(Modifier.height(14.dp))

        if (playlistNames.isEmpty()) {
          Text(
            text = strings.playlistNameHint,
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textSecondary,
            modifier = Modifier.padding(vertical = 8.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(playlistNames) { name ->
              val itemCount = playlistCounts[name]
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    onSelectPlaylist(name)
                    onDismiss()
                  }
                  .padding(horizontal = 6.dp, vertical = 10.dp)
                  .testTag("pick_playlist_$name"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                  contentDescription = null,
                  tint = glass.textSecondary,
                  modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (itemCount != null) {
                    Text(
                      text = "$itemCount ${strings.playlistItemUnit}",
                      style = MaterialTheme.typography.bodySmall,
                      color = glass.textSecondary,
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(14.dp))

        OutlinedButton(
          onClick = { showCreate = true },
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.dp, glass.cardBorder),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("dialog_new_playlist_btn"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = strings.createNewPlaylistBtn,
            color = accent,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text(strings.cancel, color = accent, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

@Composable
fun PlaylistNameDialog(
  title: String,
  initialValue: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  val strings = LocalSonvaStrings.current
  var text by remember { mutableStateOf(initialValue) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        label = { Text(strings.playlistNameHint) },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("playlist_name_input"),
      )
    },
    confirmButton = {
      TextButton(
        onClick = {
          val clean = text.trim()
          if (clean.isNotEmpty()) onConfirm(clean)
        },
        modifier = Modifier.testTag("playlist_dialog_confirm"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

fun formatDurationMs(ms: Long): String {
  val totalSec = (ms.coerceAtLeast(0L) / 1000L)
  val hours = totalSec / 3600L
  val min = (totalSec % 3600L) / 60L
  val sec = totalSec % 60L
  return if (hours > 0L) {
    String.format(Locale.US, "%d:%02d:%02d", hours, min, sec)
  } else {
    String.format(Locale.US, "%02d:%02d", min, sec)
  }
}

fun shareAudioTrack(context: Context, track: AudioTrack) {
  runCatching {
    val file = track.path?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    val shareUri = if (file != null) {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } else {
      Uri.parse(track.uri)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "audio/*"
      putExtra(Intent.EXTRA_STREAM, shareUri)
      putExtra(Intent.EXTRA_SUBJECT, track.displayTitle)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
      Intent.createChooser(intent, track.displayTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }
}

fun shareVideoItem(context: Context, uriString: String, title: String, path: String?) {
  runCatching {
    val file = path?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    val shareUri = if (file != null) {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } else {
      Uri.parse(uriString)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "video/*"
      putExtra(Intent.EXTRA_STREAM, shareUri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
      Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }
}
