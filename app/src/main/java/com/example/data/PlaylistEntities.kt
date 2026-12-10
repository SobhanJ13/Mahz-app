package com.example.data

import androidx.core.net.toUri
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.model.AudioTrackItem
import com.example.model.MusicPlaylist

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistTrackEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val playlistId: Long,
    val uriString: String,
    val title: String,
    val sortOrder: Int
) {
    fun toDomain(): AudioTrackItem = AudioTrackItem(
        id = rowId.toString(),
        title = title,
        uri = uriString.toUri(),
        isBuiltInDemo = false
    )
}

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId"
    )
    val tracks: List<PlaylistTrackEntity>
) {
    fun toDomain(): MusicPlaylist = MusicPlaylist(
        id = playlist.id,
        name = playlist.name,
        tracks = tracks.sortedBy { it.sortOrder }.map { it.toDomain() },
        isDemoPlaylist = false
    )
}
