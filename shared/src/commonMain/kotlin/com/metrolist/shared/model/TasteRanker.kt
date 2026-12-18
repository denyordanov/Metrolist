package com.metrolist.shared.model

import com.metrolist.shared.db.TasteStat
import kotlin.random.Random

/**
 * Reorders radio recommendations using local listening history.
 *
 * Songs and artists that are usually skipped go down, artists that are usually
 * played through go up, and no artist gets more than [maxSameArtistInRow]
 * songs in a row.
 */
object TasteRanker {
    // Songs skipped at least this many times with this skip rate are dropped.
    private const val DROP_MIN_SKIPS = 3
    private const val DROP_SKIP_RATE = 0.75

    private const val SONG_SKIP_WEIGHT = 1.5
    private const val ARTIST_SKIP_WEIGHT = 1.0
    private const val ARTIST_LOVE_WEIGHT = 0.8
    private const val JITTER = 0.3

    var maxSameArtistInRow = 2

    fun rank(
        songs: List<SongItem>,
        songStats: Map<String, TasteStat>,
        artistStats: Map<String, TasteStat>,
        random: Random = Random.Default,
    ): List<SongItem> {
        val kept = songs.filterNot { song -> songStats[song.id]?.let(::isRejected) == true }
        // Never return an empty queue because of the filter.
        val candidates = kept.ifEmpty { songs }
        val scored =
            candidates
                .map { song -> song to score(song, songStats, artistStats) + random.nextDouble() * JITTER }
                .sortedByDescending { it.second }
                .map { it.first }
        return spreadArtists(scored)
    }

    private fun isRejected(stat: TasteStat): Boolean = stat.skips >= DROP_MIN_SKIPS && stat.skips.toDouble() / stat.plays >= DROP_SKIP_RATE

    private fun score(
        song: SongItem,
        songStats: Map<String, TasteStat>,
        artistStats: Map<String, TasteStat>,
    ): Double {
        // Smoothed rates, so one play does not decide everything.
        val songSkipRate = songStats[song.id]?.let { it.skips / (it.plays + 2.0) } ?: 0.0
        val artists = song.artists.mapNotNull { it.id?.let(artistStats::get) }
        val artistSkipRate = artists.maxOfOrNull { it.skips / (it.plays + 3.0) } ?: 0.0
        val artistLove = artists.maxOfOrNull { (it.plays - it.skips) / (it.plays + 5.0) } ?: 0.0
        return 1.0 - SONG_SKIP_WEIGHT * songSkipRate - ARTIST_SKIP_WEIGHT * artistSkipRate + ARTIST_LOVE_WEIGHT * artistLove
    }

    private fun spreadArtists(songs: List<SongItem>): List<SongItem> {
        val pending = songs.toMutableList()
        val result = ArrayList<SongItem>(songs.size)
        while (pending.isNotEmpty()) {
            val recent = result.takeLast(maxSameArtistInRow).map(::mainArtistKey)
            val blocked = recent.size == maxSameArtistInRow && recent.distinct().size == 1
            val index = if (blocked) pending.indexOfFirst { mainArtistKey(it) != recent.first() } else 0
            result += pending.removeAt(if (index >= 0) index else 0)
        }
        return result
    }

    private fun mainArtistKey(song: SongItem): String =
        song.artists
            .firstOrNull()
            ?.let { it.id ?: it.name }
            .orEmpty()
}
