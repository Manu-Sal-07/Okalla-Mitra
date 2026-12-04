package com.example.okalla_mitra.features.contracts.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.okalla_mitra.features.auth.domain.AuthRepository
import com.example.okalla_mitra.features.auth.domain.UserRepository
import com.example.okalla_mitra.features.contracts.data.model.Contract
import com.example.okalla_mitra.features.contracts.domain.ContractRepository
import com.example.okalla_mitra.features.payments.data.PaymentEvent
import com.example.okalla_mitra.features.payments.data.PaymentResultListenerBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val paymentBus: PaymentResultListenerBus
) : ViewModel() {

    private val TAG = "ContractViewModel"

    private val _uiState = MutableStateFlow<ContractUiState>(ContractUiState.Loading)
    val uiState: StateFlow<ContractUiState> = _uiState.asStateFlow()

    private var activeContractId: String? = null

    init {
        loadContracts()
        observePaymentResults()
    }

    private fun observePaymentResults() {
        viewModelScope.launch {
            paymentBus.paymentResult.collect { event ->
                val contractId = activeContractId ?: return@collect
                when (event) {
                    is PaymentEvent.Success -> {
                        Log.d(TAG, "Payment success event received for contract: $contractId, txId=${event.razorpayPaymentId}")
                        completePaymentAndContract(contractId, event.razorpayPaymentId)
                        activeContractId = null
                    }
                    is PaymentEvent.Error -> {
                        Log.e(TAG, "Payment error event received for contract: $contractId, error=${event.description}")
                        failPayment(contractId, event.description)
                        activeContractId = null
                    }
                }
            }
        }
    }

    fun setActivePaymentContract(contractId: String) {
        activeContractId = contractId
    }

    fun loadContracts() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        _uiState.value = ContractUiState.Loading
        viewModelScope.launch {
            userRepository.getUserProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    val isFarmer = profile?.role?.lowercase() == "farmer"
                    if (isFarmer) {
                        loadFarmerContracts(uid)
                    } else {
                        loadLabourerContracts(uid)
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load user profile for contracts", error)
                    _uiState.value = ContractUiState.Error(error.message ?: "Unknown error")
                }
            }
        }
    }

    private fun loadFarmerContracts(farmerId: String) {
        viewModelScope.launch {
            contractRepository.getContractsForFarmer(farmerId).collect { result ->
                result.onSuccess { list ->
                    if (list.isEmpty()) {
                        _uiState.value = ContractUiState.Empty
                    } else {
                        _uiState.value = ContractUiState.Success(list)
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load farmer contracts", error)
                    _uiState.value = ContractUiState.Error(error.message ?: "Unknown error")
                }
            }
        }
    }

    private fun loadLabourerContracts(labourerId: String) {
        viewModelScope.launch {
            contractRepository.getContractsForLabourer(labourerId).collect { result ->
                result.onSuccess { list ->
                    if (list.isEmpty()) {
                        _uiState.value = ContractUiState.Empty
                    } else {
                        _uiState.value = ContractUiState.Success(list)
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load labourer contracts", error)
                    _uiState.value = ContractUiState.Error(error.message ?: "Unknown error")
                }
            }
        }
    }

    fun requestCompletion(contractId: String) {
        viewModelScope.launch {
            contractRepository.requestCompletion(contractId).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Completion request successful for $contractId")
                }
                result.onFailure { error ->
                    Log.e(TAG, "Completion request failed for $contractId", error)
                }
            }
        }
    }

    fun approveCompletion(contractId: String) {
        viewModelScope.launch {
            contractRepository.approveCompletion(contractId).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Approve completion successful for $contractId")
                }
                result.onFailure { error ->
                    Log.e(TAG, "Approve completion failed for $contractId", error)
                }
            }
        }
    }

    fun rejectCompletionRequest(contractId: String) {
        viewModelScope.launch {
            contractRepository.rejectCompletionRequest(contractId).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Reject completion request successful for $contractId")
                }
                result.onFailure { error ->
                    Log.e(TAG, "Reject completion request failed for $contractId", error)
                }
            }
        }
    }

    fun completePaymentAndContract(contractId: String, transactionId: String) {
        viewModelScope.launch {
            contractRepository.completePaymentAndContract(contractId, transactionId).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Payment and contract completion successful for $contractId")
                }
                result.onFailure { error ->
                    Log.e(TAG, "Payment and contract completion failed for $contractId", error)
                }
            }
        }
    }

    fun failPayment(contractId: String, reason: String) {
        viewModelScope.launch {
            contractRepository.failPayment(contractId, reason).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "failPayment successful for $contractId")
                }
                result.onFailure { error ->
                    Log.e(TAG, "failPayment failed for $contractId", error)
                }
            }
        }
    }
}
