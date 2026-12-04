package com.example.okalla_mitra.features.contracts.domain

import com.example.okalla_mitra.features.contracts.data.model.Contract
import kotlinx.coroutines.flow.Flow

interface ContractRepository {
    fun createContract(contract: Contract): Flow<Result<Unit>>
    fun getContractsForFarmer(farmerId: String): Flow<Result<List<Contract>>>
    fun getContractsForLabourer(labourerId: String): Flow<Result<List<Contract>>>
    fun getContractById(contractId: String): Flow<Result<Contract?>>
    fun requestCompletion(contractId: String): Flow<Result<Unit>>
    fun approveCompletion(contractId: String): Flow<Result<Unit>>
    fun rejectCompletionRequest(contractId: String): Flow<Result<Unit>>
    fun completePaymentAndContract(contractId: String, transactionId: String): Flow<Result<Unit>>
    fun failPayment(contractId: String, failureReason: String): Flow<Result<Unit>>
    fun updateContractStatus(contractId: String, status: String): Flow<Result<Unit>>
}
