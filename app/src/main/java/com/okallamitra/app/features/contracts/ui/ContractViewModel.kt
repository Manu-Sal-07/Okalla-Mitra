package com.okallamitra.app.features.contracts.ui

import com.okallamitra.app.i18n.tr
import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.auth.domain.UserRepository
import com.okallamitra.app.features.contracts.data.model.Contract
import com.okallamitra.app.features.contracts.domain.ContractRepository
import com.okallamitra.app.features.payments.ui.TestCheckout
import com.okallamitra.app.features.profile.domain.LabourerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ContractUiState {
    object Loading : ContractUiState
    data class Success(val contracts: List<Contract>) : ContractUiState
    data class Error(val message: String) : ContractUiState
    object Empty : ContractUiState
}

@HiltViewModel
class ContractViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val contractRepository: ContractRepository,
    private val labourerRepository: LabourerRepository,
    private val testCheckout: TestCheckout
) : ViewModel() {

    private val TAG = "ContractViewModel"

    private val _uiState = MutableStateFlow<ContractUiState>(ContractUiState.Loading)
    val uiState: StateFlow<ContractUiState> = _uiState.asStateFlow()

    /** One-shot user-facing messages (success/failure of actions), shown as a snackbar. */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** Contract id currently being acted on, so the UI can disable its buttons. */
    private val _busyContractId = MutableStateFlow<String?>(null)
    val busyContractId: StateFlow<String?> = _busyContractId.asStateFlow()

    init {
        loadContracts()
    }

    fun loadContracts() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        _uiState.value = ContractUiState.Loading
        viewModelScope.launch {
            userRepository.getUserProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    if (profile?.role?.lowercase() == "farmer") {
                        observe(contractRepository.getContractsForFarmer(uid))
                    } else {
                        observe(contractRepository.getContractsForLabourer(uid))
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load user profile for contracts", error)
                    _uiState.value = ContractUiState.Error(error.message ?: tr("ಏನೋ ತಪ್ಪಾಗಿದೆ", "Unknown error"))
                }
            }
        }
    }

    private fun observe(source: Flow<Result<List<Contract>>>) {
        viewModelScope.launch {
            source.collect { result ->
                result.onSuccess { list ->
                    _uiState.value = if (list.isEmpty()) ContractUiState.Empty
                    else ContractUiState.Success(list.sortedByDescending { it.updatedAt ?: it.createdAt })
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load contracts", error)
                    _uiState.value = ContractUiState.Error(error.message ?: tr("ಏನೋ ತಪ್ಪಾಗಿದೆ", "Unknown error"))
                }
            }
        }
    }

    private fun runAction(contractId: String, successMsg: String, action: () -> Flow<Result<Unit>>) {
        if (_busyContractId.value != null) return
        _busyContractId.value = contractId
        viewModelScope.launch {
            val result = action().first()
            _busyContractId.value = null
            result.onSuccess { _messages.tryEmit(successMsg) }
            result.onFailure { error ->
                Log.e(TAG, "Contract action failed for $contractId", error)
                _messages.tryEmit(error.message ?: tr("ಏನೋ ತಪ್ಪಾಗಿದೆ", "Something went wrong. Please try again."))
            }
        }
    }

    fun requestCompletion(contractId: String, firstRequest: Boolean) = runAction(
        contractId, tr("ವಿನಂತಿ ಕಳುಹಿಸಲಾಗಿದೆ", "Completion request sent")
    ) { contractRepository.requestCompletion(contractId, firstRequest) }

    fun approveCompletion(contractId: String) = runAction(
        contractId, tr("ಅನುಮೋದಿಸಲಾಗಿದೆ. ಈಗ ಪಾವತಿಸಿ", "Approved. Please pay the worker now.")
    ) { contractRepository.approveCompletion(contractId) }

    fun rejectCompletionRequest(contractId: String) = runAction(
        contractId, tr("ವಿನಂತಿ ತಿರಸ್ಕರಿಸಲಾಗಿದೆ", "Completion request rejected")
    ) { contractRepository.rejectCompletionRequest(contractId) }

    fun markPaid(contractId: String, method: String, reference: String) = runAction(
        contractId, tr("ಪಾವತಿ ದಾಖಲಿಸಲಾಗಿದೆ. ಕಾರ್ಮಿಕರ ದೃಢೀಕರಣಕ್ಕಾಗಿ ಕಾಯಲಾಗುತ್ತಿದೆ.", "Payment recorded. Waiting for worker to confirm.")
    ) { contractRepository.markPaid(contractId, method, reference.trim()) }

    /** Razorpay test checkout; only offered in builds made with -PtestPayments=true. */
    fun payOnlineTest(activity: Activity, contract: Contract) = runAction(
        contract.contractId, tr("ಪರೀಕ್ಷಾ ಪಾವತಿ ಯಶಸ್ವಿ. ನಿಜವಾದ ಹಣ ಹೋಗಿಲ್ಲ.", "Test payment successful. No real money was sent.")
    ) {
        flow {
            val paid = runCatching { testCheckout.pay(activity, contract.contractId, contract.jobTitle) }
            emit(paid.mapCatching { check(it) { tr("ಪಾವತಿ ಪೂರ್ಣಗೊಂಡಿಲ್ಲ", "Payment not completed") } })
        }
    }

    fun confirmPaymentReceived(contractId: String) = runAction(
        contractId, tr("ಧನ್ಯವಾದಗಳು! ಒಪ್ಪಂದ ಪೂರ್ಣಗೊಂಡಿದೆ", "Thank you! Contract completed.")
    ) { contractRepository.confirmPaymentReceived(contractId) }

    fun disputePayment(contractId: String) = runAction(
        contractId, tr("ರೈತರಿಗೆ ತಿಳಿಸಲಾಗಿದೆ", "Marked as not received. The farmer will see this.")
    ) { contractRepository.disputePayment(contractId) }

    /** Labourer's UPI ID, if they added one to their profile (blank otherwise). */
    suspend fun labourerUpiId(labourerId: String): String =
        labourerRepository.getLabourerProfile(labourerId).first().getOrNull()?.upiId.orEmpty()
}
