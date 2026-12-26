package com.okallamitra.app.features.contracts.domain

import com.okallamitra.app.features.contracts.data.model.Contract
import kotlinx.coroutines.flow.Flow

interface ContractRepository {
    fun createContract(contract: Contract): Flow<Result<Unit>>
    fun getContractsForFarmer(farmerId: String): Flow<Result<List<Contract>>>
    fun getContractsForLabourer(labourerId: String): Flow<Result<List<Contract>>>
    fun getContractById(contractId: String): Flow<Result<Contract?>>
    fun requestCompletion(contractId: String, firstRequest: Boolean): Flow<Result<Unit>>
    fun approveCompletion(contractId: String): Flow<Result<Unit>>
    fun rejectCompletionRequest(contractId: String): Flow<Result<Unit>>
    /** Farmer records that they paid the labourer directly (UPI or cash). */
    fun markPaid(contractId: String, method: String, reference: String): Flow<Result<Unit>>
    /** Labourer confirms the money arrived; closes the contract. */
    fun confirmPaymentReceived(contractId: String): Flow<Result<Unit>>
    /** Labourer says the money did not arrive; contract goes back to payment pending. */
    fun disputePayment(contractId: String): Flow<Result<Unit>>
    fun updateContractStatus(contractId: String, status: String): Flow<Result<Unit>>
}
