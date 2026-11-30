package com.siddumoni.fakecall.routines

/** A reminder waiting to be shown after a call. [id] is the finished call's identifier. */
data class FollowUp(
    val id: String,
    val dueEpochMillis: Long,
    val title: String,
    val note: String,
)
