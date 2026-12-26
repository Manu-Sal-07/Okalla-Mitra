package com.okallamitra.app.features.blocks.data.model

import java.util.Date

/** [blockerId] doesn't want to deal with [blockedId]. Only the blocker can see it. */
data class Block(
    val blockerId: String = "",
    val blockedId: String = "",
    val blockedName: String = "",
    val createdAt: Date? = null
) {
    companion object {
        fun idFor(blockerId: String, blockedId: String) = "${blockerId}_$blockedId"
    }
}
