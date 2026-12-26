package com.okallamitra.app.features.blocks.domain

import com.okallamitra.app.features.blocks.data.model.Block
import kotlinx.coroutines.flow.Flow

interface BlockRepository {
    /** Live list of the people [userId] has blocked. */
    fun blocksBy(userId: String): Flow<List<Block>>
    suspend fun block(block: Block)
    suspend fun unblock(block: Block)
}
