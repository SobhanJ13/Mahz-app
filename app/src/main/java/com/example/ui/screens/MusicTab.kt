package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.MusicPlaybackState
import com.example.model.AudioTrackItem
import com.example.model.MusicPlaylist
import com.example.model.MusicSettings
import com.example.ui.components.CockpitCard
import com.example.ui.components.CockpitSectionTitle
import com.example.ui.components.PulsingDot
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StatusOffline

@Composable
fun MusicTab(
    playlists: List<MusicPlaylist>,
    activePlaylistId: Long,
    playlist: List<AudioTrackItem>,
    activeTrackIndex: Int,
    searchQuery: String,
    playbackState: MusicPlaybackState,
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
    var showAdvanced by remember { mutableStateOf(false) }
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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

        // Live Dual-Band Spectrum Visualizer
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF080C14),
                contentColor = Color.White,
                border = BorderStroke(1.dp, Color(0xFF25324A)),
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PulsingDot(
                                color = if (playbackState.isPlaying) LedCyan else Color(0xFF475569),
                                animate = playbackState.isPlaying,
                                size = 7.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "اکولایزر زنده ریتم",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = LedAmber.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (musicSettings.stereoMode) "استریو چپ/راست" else "بم (چپ) · زیر (راست)",
                                style = MaterialTheme.typography.labelSmall,
                                color = LedAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SpectrumBarCanvas(
                        bars = playbackState.spectrumBars,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    )
                }
            }
        }

        // Now Playing & Transport Deck
        item {
            CockpitCard(
                accentGlow = if (playbackState.isPlaying) LedAmber else null,
                contentPadding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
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
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (playbackState.isPlaying) "در حال پخش" else "آماده پخش",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (playbackState.isPlaying) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = activeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val duration = playbackState.durationMs.coerceAtLeast(1L)
                val pos = playbackState.currentPositionMs.coerceIn(0L, duration)
                Slider(
                    value = pos.toFloat(),
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..duration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = LedAmber,
                        activeTrackColor = LedAmber
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatTime(pos), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatTime(playbackState.durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                            tint = if (musicSettings.shuffle) LedCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onNextTrack,
                        modifier = Modifier.testTag("music_next_button")
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = "بعدی")
                    }
                    Button(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("music_play_pause_button"),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LedAmber, contentColor = Color(0xFF1F1200))
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "توقف" else "پخش",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(
                        onClick = onPrevTrack,
                        modifier = Modifier.testTag("music_prev_button")
                    ) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "قبلی")
                    }
                    IconButton(
                        onClick = { onUpdateSettings { it.copy(repeatAll = !it.repeatAll) } },
                        modifier = Modifier.testTag("music_repeat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "تکرار لیست",
                            tint = if (musicSettings.repeatAll) LedAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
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

        // Sensitivity & Advanced Stereo Settings
        item {
            CockpitCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حساسیت ریتم", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = LedAmber.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${musicSettings.sensitivity}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = LedAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                Slider(
                    value = musicSettings.sensitivity.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(sensitivity = v.toInt()) } },
                    valueRange = 10f..100f,
                    colors = SliderDefaults.colors(thumbColor = LedAmber, activeTrackColor = LedAmber),
                    modifier = Modifier.testTag("sensitivity_slider")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showAdvanced = !showAdvanced }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = LedCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تنظیمات پیشرفته (استریو)", style = MaterialTheme.typography.labelLarge)
                    }
                    Icon(
                        imageVector = if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("حالت استریو (چپ و راست)", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "چراغ هر سمت با صدای همان سمت آهنگ می‌زند. جداسازی بم و زیر غیرفعال است.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = musicSettings.stereoMode,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(stereoMode = c) } }
                            )
                        }

                        if (musicSettings.stereoMode) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("شدت جداسازی چپ و راست", style = MaterialTheme.typography.labelLarge)
                                Text("${musicSettings.separation}%", color = LedCyan, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = musicSettings.separation.toFloat(),
                                onValueChange = { v -> onUpdateSettings { it.copy(separation = v.toInt()) } },
                                valueRange = 0f..100f
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("جابه‌جا کردن چپ و راست", style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = musicSettings.swapChannels,
                                    onCheckedChange = { c -> onUpdateSettings { it.copy(swapChannels = c) } }
                                )
                            }
                        }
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (track.isBuiltInDemo) {
                                Text(
                                    text = "بیت آماده تست",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LedCyan
                                )
                            }
                        }

                        if (isUserPlaylist && searchQuery.isBlank()) {
                            IconButton(
                                onClick = { onMoveTrack(origIdx, -1) },
                                enabled = origIdx > 0,
                                modifier = Modifier
                                    .size(36.dp)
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
                                    .size(36.dp)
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
private fun SpectrumBarCanvas(bars: List<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val count = bars.size.coerceAtLeast(1)
        val gap = 6f
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
        bars.forEachIndexed { idx, value ->
            val v = value.coerceIn(0.06f, 1f)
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
                    colors = listOf(color, color.copy(alpha = 0.35f)),
                    startY = y,
                    endY = size.height
                ),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Crisp peak cap
            drawRoundRect(
                color = Color.White.copy(alpha = 0.65f * v),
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
