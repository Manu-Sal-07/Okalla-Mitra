package com.okallamitra.app.features.reports.ui

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.reports.data.model.Report
import com.okallamitra.app.features.reports.domain.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val reportRepository: ReportRepository
) : ViewModel() {

    var isSending by mutableStateOf(false)
        private set

    fun send(targetType: String, targetId: String, reason: String, details: String, onDone: (Boolean) -> Unit) {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        if (isSending) return
        isSending = true
        viewModelScope.launch {
            val ok = try {
                reportRepository.send(Report(targetType, targetId, uid, reason, details.trim()))
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ReportViewModel", "Failed to send report", e)
                false
            }
            isSending = false
            onDone(ok)
        }
    }
}
