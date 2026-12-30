package com.example.data

import com.example.model.AudioTrackItem
import com.example.model.MusicPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class PlaylistRepository(private val dao: PlaylistDao) {
    val playlists: Flow<List<MusicPlaylist>> =
        dao.getAllPlaylistsWithTracks()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    suspend fun getAllPlaylistsOnce(): List<MusicPlaylist> = withContext(Dispatchers.IO) {
        dao.getAllPlaylistsWithTracksOnce().map { it.toDomain() }
    }

    suspend fun createPlaylist(name: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, name: String) {
        dao.renamePlaylist(playlistId, name.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTracks(playlistId: Long, newTracks: List<Pair<String, String>>) {
        if (newTracks.isEmpty()) return
        val startOrder = dao.getMaxSortOrder(playlistId) + 1
        val entities = newTracks.mapIndexed { idx, (uriStr, title) ->
            PlaylistTrackEntity(
                playlistId = playlistId,
                uriString = uriStr,
                title = title,
                sortOrder = startOrder + idx
            )
        }
        dao.insertTracks(entities)
    }

    suspend fun removeTrack(trackRowId: Long) {
        dao.deleteTrackByRowId(trackRowId)
    }

    suspend fun clearPlaylist(playlistId: Long) {
        dao.clearPlaylistTracks(playlistId)
    }

    suspend fun swapTrackOrder(first: AudioTrackItem, firstNewOrder: Int, second: AudioTrackItem, secondNewOrder: Int) {
        val id1 = first.id.toLongOrNull() ?: return
        val id2 = second.id.toLongOrNull() ?: return
        dao.updateTrackOrder(id1, firstNewOrder)
        dao.updateTrackOrder(id2, secondNewOrder)
    }
}
