package com.metrolist.shared.db

/** One listen, as radio taste reads it. [timestamp] is epoch milliseconds (UTC). */
data class TasteEventRow(
    val eventId: Long,
    val songId: String,
    val artistId: String?,
    val timestamp: Long,
    val playTime: Long,
    val duration: Int,
)

/** How many of an artist's songs are liked or saved in the library. */
data class ArtistLibraryCount(
    val id: String,
    val liked: Int,
    val saved: Int,
)
