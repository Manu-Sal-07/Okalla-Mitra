package com.okallamitra.app.features.blocks.data

import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.okallamitra.app.features.blocks.data.model.Block
import com.okallamitra.app.features.blocks.domain.BlockRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class BlockRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : BlockRepository {

    private val blocks get() = firestore.collection("blocks")

    private fun ref(block: Block) = blocks.document(Block.idFor(block.blockerId, block.blockedId))

    override fun blocksBy(userId: String): Flow<List<Block>> = callbackFlow {
        val listener = blocks.whereEqualTo("blockerId", userId).addSnapshotListener { snapshot, error ->
            if (error != null) Log.e("BlockRepositoryImpl", "Failed to load blocked users", error)
            if (snapshot != null) trySend(snapshot.toObjects(Block::class.java))
        }
        awaitClose { listener.remove() }
    }

    override suspend fun block(block: Block) {
        ref(block).set(
            mapOf(
                "blockerId" to block.blockerId,
                "blockedId" to block.blockedId,
                "blockedName" to block.blockedName,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    override suspend fun unblock(block: Block) {
        ref(block).delete().await()
    }
}
