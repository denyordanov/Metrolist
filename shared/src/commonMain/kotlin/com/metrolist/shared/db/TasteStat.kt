package com.metrolist.shared.db

/** Listening counts for one song or artist, used to rank radio recommendations. */
data class TasteStat(
    val id: String,
    val plays: Int,
    val skips: Int,
)
