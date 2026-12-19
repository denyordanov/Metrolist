package com.metrolist.shared.model

import com.metrolist.shared.settings.Settings
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.math.exp
import kotlin.time.Clock

internal fun tasteNowMs(): Long = Clock.System.now().toEpochMilliseconds()

/**
 * How much one listen says about taste, from -1 to 1.
 *
 * A skip in the first seconds is a clear "no", a skip half way is mostly "enough for now",
 * and a listen to the end is a "yes".
 */
object TasteSignal {
    const val QUICK_SKIP_MS = 10_000L
    const val SKIP_MS = 30_000L

    fun value(
        playTimeMs: Long,
        durationMs: Long?,
    ): Double {
        val fraction = durationMs?.takeIf { it > 0 }?.let { playTimeMs.toDouble() / it }
        return when {
            playTimeMs < QUICK_SKIP_MS && (fraction == null || fraction < 0.5) -> -1.0
            playTimeMs < SKIP_MS && (fraction == null || fraction < 0.5) -> -0.6
            fraction != null && fraction < 0.35 -> -0.35
            fraction != null && fraction < 0.6 -> 0.0
            else -> 1.0
        }
    }

    /** Weight of a listen that happened [ageMs] ago; halves every [halfLifeDays]. */
    fun decay(
        ageMs: Long,
        halfLifeDays: Double = 60.0,
    ): Double = exp(-ageMs.coerceAtLeast(0) / (halfLifeDays * DAY_MS) * LN2)

    private const val DAY_MS = 86_400_000.0
    private const val LN2 = 0.6931471805599453
}

/** A listen too short for play history; kept only for radio taste. */
data class ShortPlay(
    val songId: String,
    val artistIds: List<String>,
    val atMs: Long,
    val playTimeMs: Long,
    val durationMs: Long?,
)

/**
 * Play history only keeps listens over the history threshold, so quick skips never reach it.
 * This small rolling log keeps them, because they are the clearest sign of what to avoid.
 */
object ShortPlayLog {
    private const val MAX_ENTRIES = 900
    private val lock = SynchronizedObject()
    private var cachedSource: String? = null
    private var cached: List<ShortPlay> = emptyList()

    fun record(
        song: SongItem,
        playTimeMs: Long,
    ) {
        if (song.id.isBlank() || song.id.contains(',') || song.id.contains(';')) return
        val entry =
            ShortPlay(
                songId = song.id,
                artistIds = song.artists.mapNotNull { it.id?.takeIf(::isSafeId) },
                atMs = tasteNowMs(),
                playTimeMs = playTimeMs,
                durationMs = song.duration?.takeIf { it > 0 }?.times(1000),
            )
        synchronized(lock) {
            val updated = (load() + entry).takeLast(MAX_ENTRIES)
            val encoded = updated.joinToString(";") { it.encode() }
            Settings.shared.tasteShortPlays = encoded
            cachedSource = encoded
            cached = updated
        }
    }

    fun entries(): List<ShortPlay> = synchronized(lock) { load() }

    private fun load(): List<ShortPlay> {
        val source = Settings.shared.tasteShortPlays
        if (source != cachedSource) {
            cached = source.split(';').mapNotNull(::decode)
            cachedSource = source
        }
        return cached
    }

    private fun ShortPlay.encode(): String =
        listOf(
            songId,
            artistIds.joinToString("|"),
            (atMs / 60_000).toString(),
            (playTimeMs / 100).toString(),
            ((durationMs ?: 0) / 1000).toString(),
        ).joinToString(",")

    private fun decode(text: String): ShortPlay? {
        val parts = text.split(',')
        if (parts.size != 5 || parts[0].isBlank()) return null
        return ShortPlay(
            songId = parts[0],
            artistIds = parts[1].split('|').filter(String::isNotBlank),
            atMs = (parts[2].toLongOrNull() ?: return null) * 60_000,
            playTimeMs = (parts[3].toLongOrNull() ?: return null) * 100,
            durationMs = parts[4].toLongOrNull()?.takeIf { it > 0 }?.times(1000),
        )
    }
}

internal fun isSafeId(id: String): Boolean = id.isNotBlank() && id.none { it == ',' || it == ';' || it == '|' || it == ':' }

/** Artists the listener asked to hear less of in radio. They stay playable everywhere else. */
object NotInterested {
    private const val KEEP_DAYS = 120L
    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    fun add(artistId: String) {
        if (!isSafeId(artistId)) return
        val today = tasteNowMs() / DAY_MS
        val kept = entries().filterKeys { it != artistId } + (artistId to today)
        Settings.shared.notInterestedArtists = kept.entries.joinToString(",") { "${it.key}:${it.value}" }
        _changes.tryEmit(Unit)
    }

    fun artistIds(): Set<String> {
        val today = tasteNowMs() / DAY_MS
        return entries().filterValues { today - it <= KEEP_DAYS }.keys
    }

    private fun entries(): Map<String, Long> =
        Settings.shared.notInterestedArtists
            .split(',')
            .mapNotNull { entry ->
                val id = entry.substringBefore(':')
                val day = entry.substringAfter(':', "").toLongOrNull()
                if (id.isBlank() || day == null) null else id to day
            }.toMap()

    private const val DAY_MS = 86_400_000L
}

/**
 * Songs that turn up in radios started from many different songs are the generic hits that
 * YouTube falls back to. Counting the distinct starting songs per track lets radio push them down.
 */
object RadioHubs {
    private const val MAX_SONGS = 400
    private const val MAX_SEEDS_PER_SONG = 6
    private val lock = SynchronizedObject()
    private var cachedSource: String? = null
    private var cached: MutableMap<String, List<String>> = mutableMapOf()

    fun observe(
        seedId: String,
        songs: List<SongItem>,
    ) {
        if (!isSafeId(seedId) || songs.isEmpty()) return
        synchronized(lock) {
            val map = load()
            var changed = false
            for (song in songs) {
                if (!isSafeId(song.id) || song.id == seedId) continue
                val seeds = map[song.id].orEmpty()
                if (seedId in seeds) continue
                // Re-insert so the most recently seen songs survive the size cap.
                map.remove(song.id)
                map[song.id] = (seeds + seedId).takeLast(MAX_SEEDS_PER_SONG)
                changed = true
            }
            if (!changed) return
            // Songs seen from a single seed are not hubs yet; drop those first when full.
            while (map.size > MAX_SONGS) {
                val single = map.entries.firstOrNull { it.value.size < 2 }?.key ?: map.keys.first()
                map.remove(single)
            }
            val encoded = map.entries.joinToString(",") { "${it.key}:${it.value.joinToString("|")}" }
            Settings.shared.radioHubSongs = encoded
            cachedSource = encoded
        }
    }

    /** Number of different starting songs whose radio contained [songId]. */
    fun seedCount(songId: String): Int = synchronized(lock) { load()[songId]?.size ?: 0 }

    private fun load(): MutableMap<String, List<String>> {
        val source = Settings.shared.radioHubSongs
        if (source != cachedSource) {
            cached =
                source
                    .split(',')
                    .mapNotNull { entry ->
                        val id = entry.substringBefore(':')
                        if (id.isBlank()) null else id to entry.substringAfter(':', "").split('|').filter(String::isNotBlank)
                    }.toMap(LinkedHashMap())
            cachedSource = source
        }
        return cached
    }
}

/**
 * What the listener did in the last stretch of listening. It reacts within the same session,
 * so a run of skips moves the rest of the radio queue right away.
 */
object SessionTaste {
    private const val SESSION_GAP_MS = 45 * 60_000L
    private val lock = SynchronizedObject()
    private val artistScores = mutableMapOf<String, Double>()
    private val songScores = mutableMapOf<String, Double>()
    private val originScores = mutableMapOf<String, Double>()
    private val origins = mutableMapOf<String, String>()
    private val goodSongs = ArrayList<Pair<SongItem, Long>>()
    private var lastActivityMs = 0L
    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    class Snapshot(
        val artists: Map<String, Double>,
        val songs: Map<String, Double>,
        val origins: Map<String, Double>,
        val originOf: Map<String, String>,
    ) {
        fun artistScore(song: SongItem): Double = song.artists.mapNotNull { it.id?.let(artists::get) }.minOrNull() ?: 0.0

        fun originScore(song: SongItem): Double = originOf[song.id]?.let(origins::get) ?: 0.0

        companion object {
            val EMPTY = Snapshot(emptyMap(), emptyMap(), emptyMap(), emptyMap())
        }
    }

    /** Remembers where generated songs came from, so skips can count against that source. */
    fun tagOrigins(map: Map<String, String>) {
        synchronized(lock) { origins.putAll(map) }
    }

    fun onFinished(
        song: SongItem,
        playTimeMs: Long,
    ) {
        if (song.id.isBlank()) return
        val value = TasteSignal.value(playTimeMs, song.duration?.takeIf { it > 0 }?.times(1000))
        synchronized(lock) {
            startIfIdle()
            songScores[song.id] = (songScores[song.id] ?: 0.0) + value
            song.artists.mapNotNull { it.id }.forEach { id -> artistScores[id] = ((artistScores[id] ?: 0.0) + value).coerceIn(-3.0, 3.0) }
            origins[song.id]?.let { key -> originScores[key] = ((originScores[key] ?: 0.0) + value).coerceIn(-3.0, 3.0) }
            if (value > 0.5) goodSongs += song to tasteNowMs()
        }
        _changes.tryEmit(Unit)
    }

    fun onLiked(song: SongItem) {
        synchronized(lock) {
            startIfIdle()
            song.artists.mapNotNull { it.id }.forEach { id -> artistScores[id] = ((artistScores[id] ?: 0.0) + 1.5).coerceIn(-3.0, 3.0) }
            goodSongs += song to tasteNowMs()
        }
        _changes.tryEmit(Unit)
    }

    /** Songs enjoyed since [sinceMs], newest first. Used to steer radio toward what is landing now. */
    fun enjoyedSince(sinceMs: Long): List<SongItem> =
        synchronized(lock) {
            goodSongs
                .filter { it.second >= sinceMs }
                .asReversed()
                .map { it.first }
                .distinctBy(SongItem::id)
        }

    fun snapshot(): Snapshot =
        synchronized(lock) {
            if (tasteNowMs() - lastActivityMs > SESSION_GAP_MS) {
                Snapshot.EMPTY
            } else {
                Snapshot(artistScores.toMap(), songScores.toMap(), originScores.toMap(), origins.toMap())
            }
        }

    private fun startIfIdle() {
        val now = tasteNowMs()
        if (now - lastActivityMs > SESSION_GAP_MS) {
            artistScores.clear()
            songScores.clear()
            originScores.clear()
            goodSongs.clear()
        }
        lastActivityMs = now
        if (goodSongs.size > 200) goodSongs.subList(0, goodSongs.size - 200).clear()
        if (origins.size > 600) origins.keys.take(origins.size - 600).forEach(origins::remove)
    }
}
