package com.metrolist.shared.model

import com.metrolist.shared.db.TasteEventRow
import kotlin.math.exp
import kotlin.math.min
import kotlin.random.Random

/** Weighted "yes" and "no" evidence for one song or artist, already faded by age. */
class Affinity(
    val pos: Double,
    val neg: Double,
) {
    fun score(prior: Double): Double = (pos - 1.4 * neg) / (pos + neg + prior)
}

/** Everything radio knows about the listener's taste for a set of candidate songs. */
class TasteEvidence(
    val songs: Map<String, Affinity>,
    val artists: Map<String, Affinity>,
    /** 0..1, how freshly a song was heard in full; recent songs get a rest. */
    val fatigue: Map<String, Double>,
    /** Songs heard in full in the last few hours; radio leaves them out. */
    val justPlayed: Set<String>,
    val liked: Set<String>,
    val saved: Set<String>,
    val artistLikes: Map<String, Int>,
    val followedArtists: Set<String>,
) {
    companion object {
        val EMPTY = TasteEvidence(emptyMap(), emptyMap(), emptyMap(), emptySet(), emptySet(), emptySet(), emptyMap(), emptySet())

        private const val JUST_PLAYED_MS = 8 * 3_600_000L
        private const val FATIGUE_HOURS = 48.0

        fun build(
            events: List<TasteEventRow>,
            recentEvents: List<TasteEventRow>,
            shortPlays: List<ShortPlay>,
            songIds: Set<String>,
            artistIds: Set<String>,
            nowMs: Long,
            liked: Set<String>,
            saved: Set<String>,
            artistLikes: Map<String, Int>,
            followedArtists: Set<String>,
        ): TasteEvidence {
            val songPos = HashMap<String, Double>()
            val songNeg = HashMap<String, Double>()
            val artistPos = HashMap<String, Double>()
            val artistNeg = HashMap<String, Double>()

            fun add(
                songId: String,
                artists: Collection<String>,
                atMs: Long,
                playTimeMs: Long,
                durationMs: Long?,
            ) {
                val value = TasteSignal.value(playTimeMs, durationMs)
                if (value == 0.0) return
                val weight = TasteSignal.decay(nowMs - atMs)
                val (pos, neg) = if (value > 0) value * weight to 0.0 else 0.0 to -value * weight
                if (songId in songIds) {
                    songPos[songId] = (songPos[songId] ?: 0.0) + pos
                    songNeg[songId] = (songNeg[songId] ?: 0.0) + neg
                }
                for (artist in artists) {
                    if (artist !in artistIds) continue
                    artistPos[artist] = (artistPos[artist] ?: 0.0) + pos
                    artistNeg[artist] = (artistNeg[artist] ?: 0.0) + neg
                }
            }

            events.groupBy(TasteEventRow::eventId).values.forEach { rows ->
                val row = rows.first()
                add(
                    row.songId,
                    rows.mapNotNull { it.artistId }.toSet(),
                    row.timestamp,
                    row.playTime,
                    row.duration
                        .toLong()
                        .takeIf { it > 0 }
                        ?.times(1000),
                )
            }
            shortPlays.forEach { add(it.songId, it.artistIds, it.atMs, it.playTimeMs, it.durationMs) }

            val fatigue = HashMap<String, Double>()
            val justPlayed = HashSet<String>()
            recentEvents.distinctBy(TasteEventRow::eventId).forEach { row ->
                val durationMs =
                    row.duration
                        .toLong()
                        .takeIf { it > 0 }
                        ?.times(1000)
                if (TasteSignal.value(row.playTime, durationMs) <= 0) return@forEach
                val ageMs = nowMs - row.timestamp
                if (ageMs < JUST_PLAYED_MS) justPlayed += row.songId
                fatigue[row.songId] = min(1.0, (fatigue[row.songId] ?: 0.0) + exp(-ageMs / 3_600_000.0 / FATIGUE_HOURS))
            }

            fun affinities(
                pos: Map<String, Double>,
                neg: Map<String, Double>,
            ) = (pos.keys + neg.keys).associateWith { Affinity(pos[it] ?: 0.0, neg[it] ?: 0.0) }

            return TasteEvidence(
                songs = affinities(songPos, songNeg),
                artists = affinities(artistPos, artistNeg),
                fatigue = fatigue,
                justPlayed = justPlayed,
                liked = liked,
                saved = saved,
                artistLikes = artistLikes,
                followedArtists = followedArtists,
            )
        }
    }
}

/** Everything about the current radio that is not long-term taste. */
class RankContext(
    /** 0..1, how close a candidate is to the song the radio started from and to what is landing now. */
    val coherence: (SongItem) -> Double = { 0.5 },
    /** 0 keeps to familiar music, 100 leans to new artists. */
    val discovery: Int = 50,
    val session: SessionTaste.Snapshot = SessionTaste.Snapshot.EMPTY,
    val notInterested: Set<String> = emptySet(),
    val hubSeedCount: (String) -> Int = { 0 },
    val random: Random = Random.Default,
    val jitter: Double = 0.12,
)

/**
 * Orders radio candidates for the listener.
 *
 * It keeps the radio close to where it started, lets the last few skips and likes steer it,
 * fades old evidence, rests songs that were just played, pushes down the generic hits that
 * every radio falls back to, and keeps a little room for artists the listener has not heard.
 */
object TasteRanker {
    private const val COHERENCE_WEIGHT = 1.3
    private const val SONG_WEIGHT = 1.2
    private const val ARTIST_WEIGHT = 0.8
    private const val FATIGUE_WEIGHT = 0.7
    private const val HUB_WEIGHT = 0.28
    private const val SESSION_ARTIST_WEIGHT = 0.45
    private const val SESSION_ORIGIN_WEIGHT = 0.3
    private const val DISCOVERY_SLOT_EVERY = 5

    var maxSameArtistInRow = 2

    fun rank(
        songs: List<SongItem>,
        evidence: TasteEvidence,
        context: RankContext = RankContext(),
    ): List<SongItem> {
        val kept = songs.filterNot { isRejected(it, evidence, context) }
        // Never return an empty queue because of the filter.
        val candidates = kept.ifEmpty { songs.filterNot { it.id in evidence.justPlayed }.ifEmpty { songs } }
        val scored =
            candidates
                .map { song -> song to score(song, evidence, context) + context.random.nextDouble() * context.jitter }
                .sortedByDescending { it.second }
                .map { it.first }
        val withSlots = if (context.discovery >= 35) placeDiscoverySlots(scored, evidence) else scored
        return spreadArtists(withSlots)
    }

    private fun isRejected(
        song: SongItem,
        evidence: TasteEvidence,
        context: RankContext,
    ): Boolean {
        if (song.id in evidence.justPlayed) return true
        if (song.artists.any { it.id != null && it.id in context.notInterested }) return true
        if ((context.session.songs[song.id] ?: 0.0) < 0) return true
        // Two quick skips of the same artist in this session are enough for now.
        if (context.session.artistScore(song) <= -1.6) return true
        val affinity = evidence.songs[song.id] ?: return false
        return song.id !in evidence.liked && affinity.neg >= 2.0 && affinity.neg / (affinity.pos + affinity.neg) >= 0.7
    }

    internal fun score(
        song: SongItem,
        evidence: TasteEvidence,
        context: RankContext,
    ): Double {
        val songAffinity = evidence.songs[song.id]
        val artistIds = song.artists.mapNotNull { it.id }
        val artistAffinities = artistIds.mapNotNull(evidence.artists::get)
        val songScore = songAffinity?.score(prior = 2.0) ?: 0.0
        // The weakest credited artist decides the penalty, the strongest one the boost.
        val artistScores = artistAffinities.map { it.score(prior = 4.0) }
        val artistScore = (artistScores.minOrNull()?.coerceAtMost(0.0) ?: 0.0) + (artistScores.maxOrNull()?.coerceAtLeast(0.0) ?: 0.0)

        val liked = song.id in evidence.liked
        val libraryBoost =
            (if (liked) 0.6 else 0.0) +
                (if (!liked && song.id in evidence.saved) 0.25 else 0.0) +
                0.15 * min(3, artistIds.maxOfOrNull { evidence.artistLikes[it] ?: 0 } ?: 0) / 3.0 +
                (if (artistIds.any { it in evidence.followedArtists }) 0.2 else 0.0)

        val fatigue = (evidence.fatigue[song.id] ?: 0.0) * if (liked) 0.5 else 1.0

        val knownSong = liked || song.id in evidence.saved || (songAffinity?.pos ?: 0.0) > 0.5
        val knownArtist =
            artistAffinities.any { it.pos > 1.0 } || artistIds.any { it in evidence.followedArtists || (evidence.artistLikes[it] ?: 0) > 0 }

        // Generic hits found in many unrelated radios, unless the listener actually likes them.
        val hubSeeds = context.hubSeedCount(song.id)
        val hub = if (hubSeeds >= 3 && songScore < 0.2 && !liked) HUB_WEIGHT * min(3, hubSeeds - 2) else 0.0

        val lean = (context.discovery - 50) / 50.0
        val novelty = (if (knownSong) -0.3 else 0.3) * lean + (if (knownArtist) -0.1 else 0.2) * lean

        val session =
            SESSION_ARTIST_WEIGHT * context.session.artistScore(song).coerceIn(-2.0, 2.0) +
                SESSION_ORIGIN_WEIGHT * context.session.originScore(song).coerceIn(-2.0, 2.0)

        return COHERENCE_WEIGHT * context.coherence(song) +
            SONG_WEIGHT * songScore +
            ARTIST_WEIGHT * artistScore +
            libraryBoost -
            FATIGUE_WEIGHT * fatigue -
            hub +
            novelty +
            session
    }

    /** Makes sure about every fifth song is by an artist the listener has not heard yet. */
    private fun placeDiscoverySlots(
        songs: List<SongItem>,
        evidence: TasteEvidence,
    ): List<SongItem> {
        fun isNew(song: SongItem): Boolean {
            val ids = song.artists.mapNotNull { it.id }
            return ids.isNotEmpty() &&
                ids.none { id ->
                    (evidence.artists[id]?.pos ?: 0.0) > 0.5 || id in evidence.followedArtists || (evidence.artistLikes[id] ?: 0) > 0
                }
        }
        val pending = songs.toMutableList()
        val result = ArrayList<SongItem>(songs.size)
        while (pending.isNotEmpty()) {
            val slot = result.size % DISCOVERY_SLOT_EVERY == DISCOVERY_SLOT_EVERY - 1
            val recentHasNew = result.takeLast(DISCOVERY_SLOT_EVERY - 1).any(::isNew)
            val index = if (slot && !recentHasNew) pending.indexOfFirst(::isNew).takeIf { it >= 0 } ?: 0 else 0
            result += pending.removeAt(index)
        }
        return result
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
