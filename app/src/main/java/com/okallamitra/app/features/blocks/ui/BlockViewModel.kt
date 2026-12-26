package com.okallamitra.app.features.blocks.ui

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.blocks.data.model.Block
import com.okallamitra.app.features.blocks.domain.BlockRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlockViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val blockRepository: BlockRepository
) : ViewModel() {

    private val uid = authRepository.getCurrentUser()?.uid

    var blocks by mutableStateOf<List<Block>>(emptyList())
        private set

    init {
        if (uid != null) viewModelScope.launch { blockRepository.blocksBy(uid).collect { blocks = it } }
    }

    fun isBlocked(userId: String) = blocks.any { it.blockedId == userId }

    fun block(userId: String, name: String, onDone: (Boolean) -> Unit) {
        if (uid == null) return
        run(onDone) { blockRepository.block(Block(uid, userId, name.take(MAX_NAME))) }
    }

    fun unblock(block: Block, onDone: (Boolean) -> Unit) = run(onDone) { blockRepository.unblock(block) }

    private fun run(onDone: (Boolean) -> Unit, action: suspend () -> Unit) {
        viewModelScope.launch {
            val ok = try {
                action()
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BlockViewModel", "Block change failed", e)
                false
            }
            onDone(ok)
        }
    }

    private companion object {
        const val MAX_NAME = 100 // firestore.rules has the same limit
    }
}
