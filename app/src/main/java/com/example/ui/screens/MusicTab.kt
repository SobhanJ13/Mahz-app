package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MusicPlaybackState
import com.example.audio.TrackAnalysisStatus
import com.example.model.AudioTrackItem
import com.example.model.MusicEnergyPhase
import com.example.model.MusicPlaylist
import com.example.model.MusicSettings
import com.example.model.RhythmEngineMode
import com.example.ui.components.CockpitCard
import com.example.ui.components.CockpitSectionTitle
import com.example.ui.components.MusicVideoBackdrop
import com.example.ui.components.PulsingDot
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusOffline
import com.example.ui.theme.StatusOnline

@Composable
fun MusicTab(
    playlists: List<MusicPlaylist>,
    activePlaylistId: Long,
    playlist: List<AudioTrackItem>,
    activeTrackIndex: Int,
    searchQuery: String,
    playbackState: MusicPlaybackState,
    analysisStatuses: Map<String, TrackAnalysisStatus> = emptyMap(),
    musicSettings: MusicSettings,
    hasAudioPermission: Boolean,
    onPermissionResult: (Boolean) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onClearPlaylist: () -> Unit,
    onPickFiles: (List<android.net.Uri>) -> Unit,
    onPickFolder: (android.net.Uri) -> Unit,
    onRestoreDemoBeats: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onRemoveTrack: (Int) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayShuffle: () -> Unit,
    onSeek: (Long) -> Unit,
    onSearchChange: (String) -> Unit,
    onUpdateSettings: ((MusicSettings) -> MusicSettings) -> Unit
) {
    val context = LocalContext.current
    var showEngineTuning by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showRenamePlaylistDialog by remember { mutableStateOf(false) }
    var showDeletePlaylistDialog by remember { mutableStateOf(false) }

    val activePlaylistObj = playlists.firstOrNull { it.id == activePlaylistId }
    val isUserPlaylist = activePlaylistObj != null && !activePlaylistObj.isDemoPlaylist

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = onPermissionResult
    )

    val multiFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                uris.forEach { uri ->
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                onPickFiles(uris)
            }
        }
    )

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                onPickFolder(uri)
            }
        }
    )

    val filteredTracks = remember(playlist, searchQuery) {
        val q = searchQuery.trim().lowercase()
        playlist.mapIndexedNotNull { idx, item ->
            if (q.isEmpty() || item.title.lowercase().contains(q)) idx to item else null
        }
    }

    val activeTitle = playlist.getOrNull(activeTrackIndex)?.title ?: "آهنگی انتخاب نشده"
    val bgVideoOn = musicSettings.backgroundVideoEnabled

    Box(modifier = Modifier.fillMaxSize()) {
        MusicVideoBackdrop(
            enabled = bgVideoOn,
            modifier = Modifier.fillMaxSize()
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (bgVideoOn) Color(0xFF0A1220).copy(alpha = 0.78f)
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    contentColor = if (bgVideoOn) Color.White else MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(
                        1.dp,
                        if (bgVideoOn) LedCyan.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (bgVideoOn) LedCyan.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OndemandVideo,
                                    contentDescription = null,
                                    tint = if (bgVideoOn) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "ویدیوی پس‌زمینه",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (bgVideoOn) "پخش حلقه‌ای و بی‌صدا فعال است" else "غیرفعال · پس‌زمینه ساده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bgVideoOn) Color(0xFFB5C5DC) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Switch(
                            checked = bgVideoOn,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(backgroundVideoEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF06151C),
                                checkedTrackColor = LedCyan
                            ),
                            modifier = Modifier.testTag("music_bg_video_switch")
                        )
                    }
                }
            }

            if (!hasAudioPermission) {
            item {
                CockpitCard(accentGlow = LedCyan, contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(LedCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = LedCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تحلیل زنده طیف صوتی (FFT)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "برای واکنش دقیق فرکانسی به آهنگ‌های گوشی، دسترسی تحلیل صدا را فعال کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            modifier = Modifier.testTag("grant_audio_permission_button")
                        ) {
                            Text("فعال‌سازی", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Unified Smart Rhythm Engine & Now Playing Console
        item {
            val activeTrackStatus = playlist.getOrNull(activeTrackIndex)
                ?.let { analysisStatuses[it.uri.toString()] }
            UnifiedMusicRhythmDeck(
                activeTitle = activeTitle,
                playbackState = playbackState,
                activeTrackAnalysisStatus = activeTrackStatus,
                musicSettings = musicSettings,
                showEngineTuning = showEngineTuning,
                onToggleEngineTuning = { showEngineTuning = !showEngineTuning },
                onSeek = onSeek,
                onTogglePlayPause = onTogglePlayPause,
                onNextTrack = onNextTrack,
                onPrevTrack = onPrevTrack,
                onUpdateSettings = onUpdateSettings
            )
        }

        // Playlists Manager Card
        item {
            CockpitCard(contentPadding = 14.dp) {
                CockpitSectionTitle(
                    title = "پلی‌لیست‌ها",
                    icon = Icons.Default.QueueMusic,
                    tint = LedAmber,
                    trailing = {
                        TextButton(
                            onClick = { showCreatePlaylistDialog = true },
                            modifier = Modifier.testTag("create_playlist_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("پلی‌لیست جدید", fontWeight = FontWeight.Bold)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        val selected = pl.id == activePlaylistId
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPlaylist(pl.id) },
                            label = {
                                Text("${pl.name} (${pl.tracks.size})")
                            },
                            shape = RoundedCornerShape(99.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (pl.isDemoPlaylist) LedCyan.copy(alpha = 0.2f) else LedAmber.copy(alpha = 0.2f),
                                selectedLabelColor = if (pl.isDemoPlaylist) LedCyan else LedAmber
                            ),
                            modifier = Modifier.testTag("playlist_chip_${pl.id}")
                        )
                    }
                }

                if (isUserPlaylist) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TextButton(
                            onClick = { showRenamePlaylistDialog = true },
                            modifier = Modifier.testTag("rename_playlist_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تغییر نام")
                        }
                        if (playlist.isNotEmpty()) {
                            TextButton(
                                onClick = onClearPlaylist,
                                modifier = Modifier.testTag("clear_playlist_button")
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("پاک کردن آهنگ‌ها")
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { showDeletePlaylistDialog = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = StatusOffline),
                            modifier = Modifier.testTag("delete_playlist_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف پلی‌لیست")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { folderLauncher.launch(null) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pick_folder_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("افزودن پوشه", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { multiFilesLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pick_audio_files_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("افزودن آهنگ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (!isUserPlaylist && playlist.isEmpty()) {
                    TextButton(
                        onClick = onRestoreDemoBeats,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("load_demo_beats_button")
                    ) {
                        Text("بازگردانی بیت‌های آماده تست")
                    }
                }
            }
        }

        // Playlist header & search
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${activePlaylistObj?.name ?: "لیست پخش"} (${playlist.size} آهنگ)",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (bgVideoOn) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onPlayAll) {
                        Text(
                            text = "پخش همه",
                            color = if (bgVideoOn) LedCyan else MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(onClick = onPlayShuffle) {
                        Text(
                            text = "تصادفی",
                            color = if (bgVideoOn) LedAmber else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = "جستجوی آهنگ…",
                        color = if (bgVideoOn) Color(0xFFB5C5DC) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = if (bgVideoOn) Color(0xFFB5C5DC) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = if (bgVideoOn) {
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF0A111E).copy(alpha = 0.78f),
                        unfocusedContainerColor = Color(0xFF0A111E).copy(alpha = 0.68f),
                        focusedBorderColor = LedCyan,
                        unfocusedBorderColor = Color(0xFF2B3D59),
                        cursorColor = LedCyan
                    )
                } else {
                    OutlinedTextFieldDefaults.colors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("music_search_input")
            )
        }

        if (filteredTracks.isEmpty()) {
            item {
                CockpitCard(contentPadding = 16.dp) {
                    Text(
                        text = if (playlist.isEmpty()) {
                            "این پلی‌لیست خالی است. از دکمه‌های «افزودن آهنگ» یا «افزودن پوشه» آهنگ اضافه کنید."
                        } else {
                            "آهنگی مطابق جستجو پیدا نشد."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(filteredTracks, key = { _, pair -> "${pair.first}_${pair.second.id}" }) { _, (origIdx, track) ->
                val isCurrent = origIdx == activeTrackIndex
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPlayTrack(origIdx) }
                        .testTag("track_item_$origIdx"),
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isCurrent && bgVideoOn -> Color(0xFF241A0B).copy(alpha = 0.88f)
                        isCurrent -> LedAmber.copy(alpha = 0.14f)
                        bgVideoOn -> MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                        else -> MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (isCurrent && bgVideoOn) Color.White else MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(
                        if (isCurrent) 1.3.dp else 1.dp,
                        if (isCurrent) LedAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) LedAmber.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCurrent && playbackState.isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = if (isCurrent) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        val trackStatus = analysisStatuses[track.uri.toString()]
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val metaText = when (trackStatus) {
                                is TrackAnalysisStatus.Analyzing -> {
                                    val pct = (trackStatus.progress * 100f).toInt().coerceIn(0, 100)
                                    "در حال تحلیل ریتم… $pct٪"
                                }
                                is TrackAnalysisStatus.Queued -> "در صف تحلیل ریتم"
                                is TrackAnalysisStatus.Ready -> buildString {
                                    if (track.isBuiltInDemo) append("بیت تست · ")
                                    if (trackStatus.bpm > 0) {
                                        append("✓ ${trackStatus.bpm} BPM")
                                    } else {
                                        append("✓ تحلیل‌شده")
                                    }
                                    if (trackStatus.dropCount > 0) {
                                        append(" · ${trackStatus.dropCount} دراپ")
                                    }
                                }
                                is TrackAnalysisStatus.Failed -> "تحلیل ریتم زنده (پشتیبان)"
                                else -> if (track.isBuiltInDemo) "بیت آماده تست" else null
                            }
                            if (metaText != null) {
                                Text(
                                    text = metaText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (trackStatus) {
                                        is TrackAnalysisStatus.Analyzing -> LedAmber
                                        is TrackAnalysisStatus.Ready -> StatusOnline
                                        is TrackAnalysisStatus.Failed -> LedAmber
                                        is TrackAnalysisStatus.Queued -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> LedCyan
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isUserPlaylist && searchQuery.isBlank()) {
                            IconButton(
                                onClick = { onMoveTrack(origIdx, -1) },
                                enabled = origIdx > 0,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("move_track_up_$origIdx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = "انتقال به بالا",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveTrack(origIdx, 1) },
                                enabled = origIdx < playlist.lastIndex,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("move_track_down_$origIdx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "انتقال به پایین",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { onRemoveTrack(origIdx) },
                            modifier = Modifier.testTag("remove_track_$origIdx")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "حذف آهنگ از پلی‌لیست",
                                tint = StatusOffline,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    if (showCreatePlaylistDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("ساخت پلی‌لیست جدید") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("نام پلی‌لیست") },
                    placeholder = { Text("مثلاً آهنگ‌های شبانه") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreatePlaylist(newName)
                            showCreatePlaylistDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_playlist_button")
                ) {
                    Text("ساختن")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    if (showRenamePlaylistDialog && activePlaylistObj != null) {
        var editedName by remember(activePlaylistObj.id) { mutableStateOf(activePlaylistObj.name) }
        AlertDialog(
            onDismissRequest = { showRenamePlaylistDialog = false },
            title = { Text("تغییر نام پلی‌لیست") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("نام جدید") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (editedName.isNotBlank()) {
                        onRenamePlaylist(activePlaylistObj.id, editedName)
                        showRenamePlaylistDialog = false
                    }
                }) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenamePlaylistDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    if (showDeletePlaylistDialog && activePlaylistObj != null) {
        AlertDialog(
            onDismissRequest = { showDeletePlaylistDialog = false },
            title = { Text("حذف پلی‌لیست") },
            text = { Text("آیا مطمئن هستید که می‌خواهید پلی‌لیست «${activePlaylistObj.name}» را حذف کنید؟ (فایل‌های اصلی روی گوشی پاک نمی‌شوند)") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePlaylist(activePlaylistObj.id)
                        showDeletePlaylistDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusOffline)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePlaylistDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun UnifiedMusicRhythmDeck(
    activeTitle: String,
    playbackState: MusicPlaybackState,
    activeTrackAnalysisStatus: TrackAnalysisStatus?,
    musicSettings: MusicSettings,
    showEngineTuning: Boolean,
    onToggleEngineTuning: () -> Unit,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onUpdateSettings: ((MusicSettings) -> MusicSettings) -> Unit
) {
    val pulse = playbackState.beatFlashPulse
    val isDrop = playbackState.energyPhase == MusicEnergyPhase.DROP
    val activeMode = musicSettings.effectiveMode
    val borderColor = when {
        playbackState.isPlaying && isDrop -> LedAmber.copy(alpha = 0.55f + 0.4f * pulse)
        playbackState.isPlaying && pulse > 0.25f -> LedCyan.copy(alpha = 0.35f + 0.5f * pulse)
        else -> Color(0xFF25324A)
    }
    val phaseColor = when (playbackState.energyPhase) {
        MusicEnergyPhase.DROP -> LedAmber
        MusicEnergyPhase.BUILDUP -> Color(0xFFF97316)
        MusicEnergyPhase.GROOVE -> StatusOnline
        MusicEnergyPhase.BREAKDOWN -> LedCyan
        MusicEnergyPhase.QUIET -> Color(0xFF64748B)
    }

    val dividerColor = Color.White.copy(alpha = 0.08f)
    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val pos = playbackState.currentPositionMs.coerceIn(0L, duration)

    val deckAlpha = if (musicSettings.backgroundVideoEnabled) 0.84f else 1f
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF080C14).copy(alpha = deckAlpha),
        contentColor = Color.White,
        border = BorderStroke(if (isDrop && playbackState.isPlaying) 1.4.dp else 1.dp, borderColor),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (playbackState.isPlaying && isDrop) LedAmber.copy(alpha = 0.10f)
                            else LedCyan.copy(alpha = 0.06f),
                            Color(0xFF080C14).copy(alpha = deckAlpha),
                            Color(0xFF0B111C).copy(alpha = deckAlpha)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // ── 1. Smart Rhythm Engine Header ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    PulsingDot(
                        color = if (playbackState.isPlaying) phaseColor else Color(0xFF475569),
                        animate = playbackState.isPlaying,
                        size = 7.dp
                    )
                    Text(
                        text = "موتور هوشمند ریتم",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (playbackState.isPlaying) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = phaseColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = playbackState.energyPhase.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = phaseColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (playbackState.detectedBpm > 0 && playbackState.isPlaying) {
                        LedAmber.copy(alpha = 0.18f)
                    } else {
                        Color(0xFF141C2B)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (playbackState.detectedBpm > 0 && playbackState.isPlaying) {
                            LedAmber.copy(alpha = 0.45f)
                        } else {
                            Color(0xFF25324A)
                        }
                    )
                ) {
                    Text(
                        text = when {
                            !playbackState.isPlaying -> activeMode.shortLabelFa
                            playbackState.detectedBpm > 0 -> "${playbackState.detectedBpm} BPM"
                            else -> "قفل ریتم…"
                        },
                        fontFamily = if (playbackState.detectedBpm > 0 && playbackState.isPlaying) {
                            SpaceGroteskFontFamily
                        } else {
                            MaterialTheme.typography.labelSmall.fontFamily
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (playbackState.detectedBpm > 0 && playbackState.isPlaying) LedAmber else Color(0xFFCBD5E1),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Beat sequencer pads + active choreography pattern
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (beat in 0..3) {
                        val isCurrentBeat = playbackState.isPlaying && playbackState.beatInBar == beat
                        Box(
                            modifier = Modifier
                                .size(width = if (isCurrentBeat) 22.dp else 13.dp, height = 7.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    when {
                                        isCurrentBeat && isDrop -> LedAmber
                                        isCurrentBeat -> LedCyan
                                        else -> Color(0xFF1E293B)
                                    }
                                )
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF141C2B),
                    border = BorderStroke(1.dp, Color(0xFF283750))
                ) {
                    Text(
                        text = playbackState.activePattern.labelFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Live spectrum canvas
            SpectrumBarCanvas(
                bars = playbackState.spectrumBars,
                beatPulse = if (playbackState.isPlaying) pulse else 0f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Compact L/R LED preview + analysis source label
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveChannelPill(
                    label = "چپ",
                    active = playbackState.isPlaying && playbackState.lamp0Active,
                    activeColor = LedCyan
                )
                val sourceLabel = when {
                    playbackState.isPlaying && playbackState.usingPreAnalysis -> "پیش‌تحلیل دقیق"
                    playbackState.isPlaying && activeTrackAnalysisStatus is TrackAnalysisStatus.Analyzing ->
                        "در حال تحلیل (${(activeTrackAnalysisStatus.progress * 100f).toInt()}٪)"
                    playbackState.isPlaying && playbackState.usingLiveVisualizer -> "تحلیل زنده FFT"
                    playbackState.isPlaying -> when {
                        playbackState.lamp0Active && playbackState.lamp1Active -> "● جفت ●"
                        playbackState.lamp0Active -> "◀ سمت چپ"
                        playbackState.lamp1Active -> "سمت راست ▶"
                        else -> "—"
                    }
                    else -> "آماده همگام‌سازی"
                }
                Text(
                    text = sourceLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = when {
                        playbackState.isPlaying && playbackState.usingPreAnalysis -> StatusOnline
                        playbackState.isPlaying && activeTrackAnalysisStatus is TrackAnalysisStatus.Analyzing -> LedAmber
                        playbackState.isPlaying && (playbackState.lamp0Active || playbackState.lamp1Active) -> Color.White
                        else -> Color(0xFF64748B)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LiveChannelPill(
                    label = "راست",
                    active = playbackState.isPlaying && playbackState.lamp1Active,
                    activeColor = LedAmber
                )
            }

            HorizontalDivider(
                color = dividerColor,
                modifier = Modifier.padding(vertical = 10.dp)
            )

            // ── 2. Unified Now Playing & Transport Controls ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(LedAmber.copy(alpha = 0.25f), LedCyan.copy(alpha = 0.22f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (playbackState.isPlaying) LedAmber else LedCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (playbackState.isPlaying) "در حال پخش" else "آماده پخش",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (playbackState.isPlaying) LedAmber else Color(0xFF94A3B8)
                    )
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Slider(
                    value = pos.toFloat(),
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..duration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = LedAmber,
                        activeTrackColor = LedAmber,
                        inactiveTrackColor = Color(0xFF233046)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTime(pos),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = formatTime(playbackState.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onUpdateSettings { it.copy(shuffle = !it.shuffle) } },
                    modifier = Modifier.testTag("music_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "پخش تصادفی",
                        tint = if (musicSettings.shuffle) LedCyan else Color(0xFF94A3B8)
                    )
                }
                IconButton(
                    onClick = onNextTrack,
                    modifier = Modifier.testTag("music_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "بعدی",
                        tint = Color.White
                    )
                }
                Button(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("music_play_pause_button"),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedAmber,
                        contentColor = Color(0xFF1F1200)
                    )
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "توقف" else "پخش",
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(
                    onClick = onPrevTrack,
                    modifier = Modifier.testTag("music_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "قبلی",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = { onUpdateSettings { it.copy(repeatOne = !it.repeatOne) } },
                    modifier = Modifier.testTag("music_repeat_button")
                ) {
                    Icon(
                        imageVector = if (musicSettings.repeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = if (musicSettings.repeatOne) "تکرار آهنگ فعلی (روشن)" else "تکرار آهنگ فعلی (خاموش)",
                        tint = if (musicSettings.repeatOne) LedAmber else Color(0xFF94A3B8)
                    )
                }
            }

            HorizontalDivider(
                color = dividerColor,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
            )

            // ── 3. Smart Rhythm Mode Selector & Collapsible Tuning Drawer ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = LedCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "حالت موتور هوشمند",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onToggleEngineTuning)
                        .testTag("music_engine_tune_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (showEngineTuning) LedCyan.copy(alpha = 0.2f) else Color(0xFF141C2B),
                        border = BorderStroke(
                            1.dp,
                            if (showEngineTuning) LedCyan.copy(alpha = 0.7f) else Color(0xFF283750)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "تنظیمات ریتم",
                                tint = if (showEngineTuning) LedCyan else Color(0xFFCBD5E1),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "تنظیمات",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (showEngineTuning) LedCyan else Color(0xFFCBD5E1)
                            )
                            Icon(
                                imageVector = if (showEngineTuning) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = if (showEngineTuning) LedCyan else Color(0xFF94A3B8),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(RhythmEngineMode.entries, key = { it.id }) { mode ->
                    val selected = activeMode == mode
                    val chipAccent = if (mode == RhythmEngineMode.STEREO_LR) LedCyan else LedAmber
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    rhythmMode = mode,
                                    stereoMode = mode == RhythmEngineMode.STEREO_LR
                                )
                            }
                        },
                        label = {
                            Text(
                                text = mode.shortLabelFa,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(99.dp),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color(0xFF283750),
                            selectedBorderColor = chipAccent.copy(alpha = 0.75f)
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF141C2B),
                            labelColor = Color(0xFFCBD5E1),
                            selectedContainerColor = chipAccent.copy(alpha = 0.22f),
                            selectedLabelColor = chipAccent
                        ),
                        modifier = Modifier.testTag("rhythm_mode_chip_${mode.id}")
                    )
                }
            }

            Text(
                text = activeMode.descriptionFa,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(
                visible = showEngineTuning,
                enter = expandVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(150)),
                exit = shrinkVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) + fadeOut(tween(120))
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF101724),
                    border = BorderStroke(1.dp, Color(0xFF243147)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Sensitivity slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "حساسیت تشخیص ضرب",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = LedAmber.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "${musicSettings.sensitivity}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = LedAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Slider(
                            value = musicSettings.sensitivity.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(sensitivity = v.toInt()) } },
                            valueRange = 10f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = LedAmber,
                                activeTrackColor = LedAmber,
                                inactiveTrackColor = Color(0xFF25324A)
                            ),
                            modifier = Modifier.testTag("sensitivity_slider")
                        )

                        if (activeMode != RhythmEngineMode.STEREO_LR) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "پویایی و چگالی ریتم",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = LedCyan.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "${musicSettings.energyBias}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LedCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Slider(
                                value = musicSettings.energyBias.toFloat(),
                                onValueChange = { v -> onUpdateSettings { it.copy(energyBias = v.toInt()) } },
                                valueRange = 10f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = LedCyan,
                                    activeTrackColor = LedCyan,
                                    inactiveTrackColor = Color(0xFF25324A)
                                ),
                                modifier = Modifier.testTag("energy_bias_slider")
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "شدت جداسازی چپ و راست",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = LedCyan.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "${musicSettings.separation}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LedCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Slider(
                                value = musicSettings.separation.toFloat(),
                                onValueChange = { v -> onUpdateSettings { it.copy(separation = v.toInt()) } },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = LedCyan,
                                    activeTrackColor = LedCyan,
                                    inactiveTrackColor = Color(0xFF25324A)
                                )
                            )
                        }

                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "جابه‌جا کردن خروجی چپ و راست",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE2E8F0)
                            )
                            Switch(
                                checked = musicSettings.swapChannels,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(swapChannels = c) } },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF0A121E),
                                    checkedTrackColor = LedCyan,
                                    uncheckedThumbColor = Color(0xFF94A3B8),
                                    uncheckedTrackColor = Color(0xFF1F2A3E)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveChannelPill(
    label: String,
    active: Boolean,
    activeColor: Color
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (active) activeColor.copy(alpha = 0.24f) else Color(0xFF141C2B),
        border = BorderStroke(1.dp, if (active) activeColor else Color(0xFF25324A))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) activeColor else Color(0xFF334155))
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) Color.White else Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
private fun SpectrumBarCanvas(
    bars: List<Float>,
    beatPulse: Float = 0f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = bars.size.coerceAtLeast(1)
        val gap = 6f
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
        val pulseBoost = 1f + beatPulse.coerceIn(0f, 1f) * 0.16f
        bars.forEachIndexed { idx, value ->
            val v = (value * pulseBoost).coerceIn(0.06f, 1f)
            val h = (size.height * v).coerceAtLeast(4f)
            val x = idx * (barW + gap)
            val y = size.height - h
            val color = if (idx < count / 2) LedCyan else LedAmber
            // Subtle background track
            drawRoundRect(
                color = Color(0xFF141C2B),
                topLeft = Offset(x, 0f),
                size = Size(barW, size.height),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Active illuminated bar
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(color, color.copy(alpha = 0.35f + beatPulse * 0.15f)),
                    startY = y,
                    endY = size.height
                ),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Crisp peak cap
            drawRoundRect(
                color = Color.White.copy(alpha = (0.65f * v + beatPulse * 0.25f).coerceIn(0f, 1f)),
                topLeft = Offset(x, y),
                size = Size(barW, 3f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    val m = sec / 60L
    val s = sec % 60L
    return "%02d:%02d".format(m, s)
}
