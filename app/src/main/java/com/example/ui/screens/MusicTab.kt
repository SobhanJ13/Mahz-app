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
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun MusicTab(
    playlists: List<MusicPlaylist>,
    activePlaylistId: Long,
    playlist: List<AudioTrackItem>,
    activeTrackIndex: Int,
    searchQuery: String,
    playbackState: MusicPlaybackState = MusicPlaybackState(),
    playbackStateFlow: StateFlow<MusicPlaybackState>? = null,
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
    val effectivePlaybackFlow = playbackStateFlow ?: remember { MutableStateFlow(playbackState) }.apply {
        value = playbackState
    }
    var showEngineTuning by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showRenamePlaylistDialog by remember { mutableStateOf(false) }
    var showDeletePlaylistDialog by remember { mutableStateOf(false) }

    val activePlaylistObj = remember(playlists, activePlaylistId) {
        playlists.firstOrNull { it.id == activePlaylistId }
    }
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CockpitCard(
                accentGlow = if (bgVideoOn) LedCyan else null,
                contentPadding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                text = "ویدیوی پس‌زمینه موتور ریتم",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (bgVideoOn) "پخش حلقه‌ای و بی‌صدا فعال است" else "غیرفعال · پس‌زمینه ساده",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                playbackStateFlow = effectivePlaybackFlow,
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onPlayAll) { Text("پخش همه") }
                    TextButton(onClick = onPlayShuffle) { Text("تصادفی") }
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("جستجوی آهنگ…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
                    color = if (isCurrent) LedAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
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
                        TrackLeadingIcon(
                            isCurrent = isCurrent,
                            playbackStateFlow = effectivePlaybackFlow
                        )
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
private fun TrackLeadingIcon(
    isCurrent: Boolean,
    playbackStateFlow: StateFlow<MusicPlaybackState>
) {
    val isPlayingCurrent = if (isCurrent) {
        remember(playbackStateFlow) {
            playbackStateFlow.map { it.isPlaying }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(initialValue = playbackStateFlow.value.isPlaying).value
    } else {
        false
    }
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
            imageVector = if (isCurrent && isPlayingCurrent) Icons.Default.GraphicEq else Icons.Default.MusicNote,
            contentDescription = null,
            tint = if (isCurrent) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

private data class DeckDiscreteStatus(
    val isPlaying: Boolean,
    val energyPhase: MusicEnergyPhase,
    val detectedBpm: Int
)

private data class SequencerBeatStatus(
    val isPlaying: Boolean,
    val beatInBar: Int,
    val isDrop: Boolean,
    val patternLabelFa: String
)

private data class SourceSyncStatus(
    val isPlaying: Boolean,
    val lamp0Active: Boolean,
    val lamp1Active: Boolean,
    val usingPreAnalysis: Boolean,
    val usingLiveVisualizer: Boolean
)

@Composable
private fun UnifiedMusicRhythmDeck(
    activeTitle: String,
    playbackStateFlow: StateFlow<MusicPlaybackState>,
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
    val discreteStatus by remember(playbackStateFlow) {
        playbackStateFlow
            .map { DeckDiscreteStatus(it.isPlaying, it.energyPhase, it.detectedBpm) }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = playbackStateFlow.value.let {
            DeckDiscreteStatus(it.isPlaying, it.energyPhase, it.detectedBpm)
        }
    )

    val isPlaying = discreteStatus.isPlaying
    val energyPhase = discreteStatus.energyPhase
    val detectedBpm = discreteStatus.detectedBpm
    val isDrop = energyPhase == MusicEnergyPhase.DROP
    val activeMode = musicSettings.effectiveMode
    val phaseColor = when (energyPhase) {
        MusicEnergyPhase.DROP -> LedAmber
        MusicEnergyPhase.BUILDUP -> Color(0xFFF97316)
        MusicEnergyPhase.GROOVE -> StatusOnline
        MusicEnergyPhase.BREAKDOWN -> LedCyan
        MusicEnergyPhase.QUIET -> Color(0xFF64748B)
    }

    val dividerColor = Color.White.copy(alpha = 0.08f)
    val bgVideoOn = musicSettings.backgroundVideoEnabled
    val columnBgBrush = remember(bgVideoOn, isPlaying, isDrop) {
        if (bgVideoOn) {
            Brush.verticalGradient(
                listOf(
                    if (isPlaying && isDrop) LedAmber.copy(alpha = 0.14f)
                    else LedCyan.copy(alpha = 0.08f),
                    Color.Transparent,
                    Color(0xFF06090F).copy(alpha = 0.18f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    if (isPlaying && isDrop) LedAmber.copy(alpha = 0.08f)
                    else LedCyan.copy(alpha = 0.05f),
                    Color(0xFF080C14),
                    Color(0xFF0B111C)
                )
            )
        }
    }
    val albumArtBgBrush = remember {
        Brush.linearGradient(
            listOf(LedAmber.copy(alpha = 0.25f), LedCyan.copy(alpha = 0.22f))
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF080C14),
        contentColor = Color.White,
        border = BorderStroke(
            if (isDrop && isPlaying) 1.4.dp else 1.dp,
            if (isDrop && isPlaying) LedAmber.copy(alpha = 0.65f) else Color(0xFF25324A)
        ),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
        ) {
            MusicVideoBackdrop(
                enabled = bgVideoOn,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(columnBgBrush)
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
                        color = if (isPlaying) phaseColor else Color(0xFF475569),
                        animate = isPlaying,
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
                    if (isPlaying) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = phaseColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = energyPhase.labelFa,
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
                    color = if (detectedBpm > 0 && isPlaying) {
                        LedAmber.copy(alpha = 0.18f)
                    } else {
                        Color(0xFF141C2B)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (detectedBpm > 0 && isPlaying) {
                            LedAmber.copy(alpha = 0.45f)
                        } else {
                            Color(0xFF25324A)
                        }
                    )
                ) {
                    Text(
                        text = when {
                            !isPlaying -> activeMode.shortLabelFa
                            detectedBpm > 0 -> "$detectedBpm BPM"
                            else -> "قفل ریتم…"
                        },
                        fontFamily = if (detectedBpm > 0 && isPlaying) {
                            SpaceGroteskFontFamily
                        } else {
                            MaterialTheme.typography.labelSmall.fontFamily
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (detectedBpm > 0 && isPlaying) LedAmber else Color(0xFFCBD5E1),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Beat sequencer pads + active choreography pattern
            BeatSequencerRow(playbackStateFlow = playbackStateFlow)

            Spacer(modifier = Modifier.height(8.dp))

            // Live spectrum canvas (isolated leaf redraws without recomposing deck)
            LiveSpectrumBarSection(
                playbackStateFlow = playbackStateFlow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Compact L/R LED preview + analysis source label
            LiveChannelAndSourceRow(
                playbackStateFlow = playbackStateFlow,
                activeTrackAnalysisStatus = activeTrackAnalysisStatus
            )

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
                        .background(albumArtBgBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (isPlaying) LedAmber else LedCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    val baseStatus = if (isPlaying) "در حال پخش" else "آماده پخش"
                    Text(
                        text = if (musicSettings.repeatOne) "$baseStatus · تکرار تک‌آهنگ" else baseStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPlaying || musicSettings.repeatOne) LedAmber else Color(0xFF94A3B8)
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

            MusicSeekBarSection(
                playbackStateFlow = playbackStateFlow,
                onSeek = onSeek
            )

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
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "توقف" else "پخش",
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
                val repeatOn = musicSettings.repeatOne
                IconButton(
                    onClick = { onUpdateSettings { it.copy(repeatOne = !it.repeatOne) } },
                    modifier = Modifier
                        .testTag("music_repeat_button")
                        .semantics {
                            selected = repeatOn
                            stateDescription = if (repeatOn) "روشن" else "خاموش"
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (repeatOn) LedAmber.copy(alpha = 0.28f) else Color.Transparent
                            )
                            .then(
                                if (repeatOn) {
                                    Modifier.border(
                                        width = 1.5.dp,
                                        color = LedAmber,
                                        shape = CircleShape
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (repeatOn) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                contentDescription = if (repeatOn) {
                                    "تکرار آهنگ فعلی روشن"
                                } else {
                                    "تکرار آهنگ فعلی خاموش"
                                },
                                tint = if (repeatOn) LedAmber else Color(0xFF94A3B8).copy(alpha = 0.72f),
                                modifier = Modifier.size(21.dp)
                            )
                            if (repeatOn) {
                                Spacer(modifier = Modifier.height(1.dp))
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(LedAmber)
                                )
                            }
                        }
                    }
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
}

@Composable
private fun BeatSequencerRow(
    playbackStateFlow: StateFlow<MusicPlaybackState>
) {
    val beatState by remember(playbackStateFlow) {
        playbackStateFlow
            .map {
                SequencerBeatStatus(
                    isPlaying = it.isPlaying,
                    beatInBar = it.beatInBar,
                    isDrop = it.energyPhase == MusicEnergyPhase.DROP,
                    patternLabelFa = it.activePattern.labelFa
                )
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = playbackStateFlow.value.let {
            SequencerBeatStatus(
                isPlaying = it.isPlaying,
                beatInBar = it.beatInBar,
                isDrop = it.energyPhase == MusicEnergyPhase.DROP,
                patternLabelFa = it.activePattern.labelFa
            )
        }
    )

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
                val isCurrentBeat = beatState.isPlaying && beatState.beatInBar == beat
                Box(
                    modifier = Modifier
                        .size(width = if (isCurrentBeat) 22.dp else 13.dp, height = 7.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            when {
                                isCurrentBeat && beatState.isDrop -> LedAmber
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
                text = beatState.patternLabelFa,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE2E8F0),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveSpectrumBarSection(
    playbackStateFlow: StateFlow<MusicPlaybackState>,
    modifier: Modifier = Modifier
) {
    val spectrumState by remember(playbackStateFlow) {
        playbackStateFlow
            .map {
                Triple(
                    it.spectrumBars,
                    if (it.isPlaying) it.beatFlashPulse else 0f,
                    it.isPlaying
                )
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = playbackStateFlow.value.let {
            Triple(it.spectrumBars, if (it.isPlaying) it.beatFlashPulse else 0f, it.isPlaying)
        }
    )

    SpectrumBarCanvas(
        bars = spectrumState.first,
        beatPulse = spectrumState.second,
        modifier = modifier
    )
}

@Composable
private fun LiveChannelAndSourceRow(
    playbackStateFlow: StateFlow<MusicPlaybackState>,
    activeTrackAnalysisStatus: TrackAnalysisStatus?
) {
    val syncState by remember(playbackStateFlow) {
        playbackStateFlow
            .map {
                SourceSyncStatus(
                    isPlaying = it.isPlaying,
                    lamp0Active = it.lamp0Active,
                    lamp1Active = it.lamp1Active,
                    usingPreAnalysis = it.usingPreAnalysis,
                    usingLiveVisualizer = it.usingLiveVisualizer
                )
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = playbackStateFlow.value.let {
            SourceSyncStatus(
                isPlaying = it.isPlaying,
                lamp0Active = it.lamp0Active,
                lamp1Active = it.lamp1Active,
                usingPreAnalysis = it.usingPreAnalysis,
                usingLiveVisualizer = it.usingLiveVisualizer
            )
        }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiveChannelPill(
            label = "چپ",
            active = syncState.isPlaying && syncState.lamp0Active,
            activeColor = LedCyan
        )
        val sourceLabel = when {
            syncState.isPlaying && syncState.usingPreAnalysis -> "پیش‌تحلیل دقیق"
            syncState.isPlaying && activeTrackAnalysisStatus is TrackAnalysisStatus.Analyzing ->
                "در حال تحلیل (${(activeTrackAnalysisStatus.progress * 100f).toInt()}٪)"
            syncState.isPlaying && syncState.usingLiveVisualizer -> "تحلیل زنده FFT"
            syncState.isPlaying -> when {
                syncState.lamp0Active && syncState.lamp1Active -> "● جفت ●"
                syncState.lamp0Active -> "◀ سمت چپ"
                syncState.lamp1Active -> "سمت راست ▶"
                else -> "—"
            }
            else -> "آماده همگام‌سازی"
        }
        Text(
            text = sourceLabel,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = when {
                syncState.isPlaying && syncState.usingPreAnalysis -> StatusOnline
                syncState.isPlaying && activeTrackAnalysisStatus is TrackAnalysisStatus.Analyzing -> LedAmber
                syncState.isPlaying && (syncState.lamp0Active || syncState.lamp1Active) -> Color.White
                else -> Color(0xFF64748B)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LiveChannelPill(
            label = "راست",
            active = syncState.isPlaying && syncState.lamp1Active,
            activeColor = LedAmber
        )
    }
}

@Composable
private fun MusicSeekBarSection(
    playbackStateFlow: StateFlow<MusicPlaybackState>,
    onSeek: (Long) -> Unit
) {
    val positionPair by remember(playbackStateFlow) {
        playbackStateFlow
            .map { it.currentPositionMs to it.durationMs }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = playbackStateFlow.value.let { it.currentPositionMs to it.durationMs }
    )

    val rawDuration = positionPair.second
    val duration = rawDuration.coerceAtLeast(1L)
    val pos = positionPair.first.coerceIn(0L, duration)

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
                text = formatTime(rawDuration),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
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

private val SpectrumTrackColor = Color(0xFF141C2B)
private val SpectrumCorner = CornerRadius(6f, 6f)
private val SpectrumPeakCorner = CornerRadius(3f, 3f)

@Composable
private fun SpectrumBarCanvas(
    bars: List<Float>,
    beatPulse: Float = 0f,
    modifier: Modifier = Modifier
) {
    val cyanBrush = remember {
        Brush.verticalGradient(colors = listOf(LedCyan, LedCyan.copy(alpha = 0.38f)))
    }
    val amberBrush = remember {
        Brush.verticalGradient(colors = listOf(LedAmber, LedAmber.copy(alpha = 0.38f)))
    }
    Canvas(modifier = modifier) {
        val count = bars.size.coerceAtLeast(1)
        val gap = 6f
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
        val pulseBoost = 1f + beatPulse.coerceIn(0f, 1f) * 0.16f
        val half = count / 2
        for (idx in 0 until bars.size) {
            val v = (bars[idx] * pulseBoost).coerceIn(0.06f, 1f)
            val h = (size.height * v).coerceAtLeast(4f)
            val x = idx * (barW + gap)
            val y = size.height - h
            // Subtle background track
            drawRoundRect(
                color = SpectrumTrackColor,
                topLeft = Offset(x, 0f),
                size = Size(barW, size.height),
                cornerRadius = SpectrumCorner
            )
            // Active illuminated bar (shared brush avoids 24 allocations per frame)
            drawRoundRect(
                brush = if (idx < half) cyanBrush else amberBrush,
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = SpectrumCorner
            )
            // Crisp peak cap
            drawRoundRect(
                color = Color.White.copy(alpha = (0.65f * v + beatPulse * 0.25f).coerceIn(0f, 1f)),
                topLeft = Offset(x, y),
                size = Size(barW, 3f),
                cornerRadius = SpectrumPeakCorner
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
