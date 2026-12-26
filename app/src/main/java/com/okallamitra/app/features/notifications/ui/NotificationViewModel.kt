package com.okallamitra.app.features.notifications.ui

import com.okallamitra.app.i18n.tr
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.notifications.data.model.AppNotification
import com.okallamitra.app.features.notifications.domain.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface NotificationUiState {
    object Loading : NotificationUiState
    data class Success(val notifications: List<AppNotification>) : NotificationUiState
    data class Error(val message: String) : NotificationUiState
    object Empty : NotificationUiState
}

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val TAG = "NotificationViewModel"

    private val _uiState = MutableStateFlow<NotificationUiState>(NotificationUiState.Loading)
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    init {
        loadNotifications()
        loadUnreadCount()
    }

    fun loadNotifications() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        _uiState.value = NotificationUiState.Loading
        viewModelScope.launch {
            notificationRepository.getNotifications(uid).collect { result ->
                result.onSuccess { list ->
                    if (list.isEmpty()) {
                        _uiState.value = NotificationUiState.Empty
                    } else {
                        _uiState.value = NotificationUiState.Success(list)
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load notifications", error)
                    _uiState.value = NotificationUiState.Error(error.message ?: tr("ಏನೋ ತಪ್ಪಾಗಿದೆ", "Unknown error"))
                }
            }
        }
    }

    private fun loadUnreadCount() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        viewModelScope.launch {
            notificationRepository.getUnreadCount(uid).collect { result ->
                result.onSuccess { count ->
                    _unreadCount.value = count
                }
            }
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Notification marked as read: $notificationId")
                }
            }
        }
    }

    fun markAllAsRead() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        viewModelScope.launch {
            notificationRepository.markAllAsRead(uid).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "All notifications marked as read")
                }
            }
        }
    }
}
