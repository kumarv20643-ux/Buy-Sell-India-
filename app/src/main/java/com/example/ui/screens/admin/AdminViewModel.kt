package com.example.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.model.AdminBlockedRecord
import com.example.model.AdminDashboardStats
import com.example.model.AdminReportRecord
import com.example.model.AdminUserRecord
import com.example.model.FeatureFlags
import com.example.model.LocalBusinessAd
import com.example.model.MonetizationOrderRecord
import com.example.model.Product
import com.example.model.ProductStatus
import com.example.model.SubcategoryOption
import com.example.model.SupportConfig
import com.example.model.VerificationRequestRecord
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val isAuthorized: Boolean = false,
    val isLoading: Boolean = false,
    val isActionRunning: Boolean = false,
    val stats: AdminDashboardStats = AdminDashboardStats(),
    val users: List<AdminUserRecord> = emptyList(),
    val products: List<Product> = emptyList(),
    val ads: List<LocalBusinessAd> = emptyList(),
    val orders: List<MonetizationOrderRecord> = emptyList(),
    val verifications: List<VerificationRequestRecord> = emptyList(),
    val reports: List<AdminReportRecord> = emptyList(),
    val blockedUsers: List<AdminBlockedRecord> = emptyList(),
    val message: String? = null,
    val error: String? = null,
)

class AdminViewModel(
    private val adminRepository: AdminRepository,
    private val isAdmin: Boolean,
    private val onGlobalDataChanged: () -> Unit,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState(isAuthorized = isAdmin))
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        if (isAdmin) {
            refreshAll()
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(message = null, error = null) }
    }

    fun refreshAll() {
        if (!isAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                coroutineScope {
                    val statsDef = async { adminRepository.fetchDashboardStats() }
                    val usersDef = async { adminRepository.fetchAllUsers() }
                    val productsDef = async { adminRepository.fetchAllProducts() }
                    val adsDef = async { adminRepository.fetchAllAds() }
                    val ordersDef = async { adminRepository.fetchAllOrders() }
                    val verDef = async { adminRepository.fetchAllVerifications() }
                    val reportsDef = async { adminRepository.fetchAllReports() }
                    val blockedDef = async { adminRepository.fetchAllBlockedUsers() }

                    val statsRes = statsDef.await()
                    val usersRes = usersDef.await()
                    val productsRes = productsDef.await()

                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            stats = statsRes.getOrDefault(current.stats),
                            users = usersRes.getOrDefault(current.users),
                            products = productsRes.getOrDefault(current.products),
                            ads = adsDef.await().getOrDefault(current.ads),
                            orders = ordersDef.await().getOrDefault(current.orders),
                            verifications = verDef.await().getOrDefault(current.verifications),
                            reports = reportsDef.await().getOrDefault(current.reports),
                            blockedUsers = blockedDef.await().getOrDefault(current.blockedUsers),
                            error = statsRes.exceptionOrNull()?.localizedMessage
                                ?: usersRes.exceptionOrNull()?.localizedMessage
                                ?: productsRes.exceptionOrNull()?.localizedMessage,
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.localizedMessage ?: "Admin refresh failed.")
                }
            }
        }
    }

    fun toggleUserBan(user: AdminUserRecord, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.updateUserFlags(userId = user.id, isBanned = !user.isBanned)
        }
    }

    fun toggleUserVerified(user: AdminUserRecord, successMsg: String) {
        val next = !user.isVerifiedSeller
        runAdminAction(successMsg) {
            adminRepository.updateUserFlags(
                userId = user.id,
                isVerifiedSeller = next,
                verificationStatus = if (next) "VERIFIED" else "NONE",
            )
        }
    }

    fun setProductStatus(productId: String, status: ProductStatus, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.moderateProduct(productId = productId, status = status)
        }
    }

    fun toggleProductFeatured(product: Product, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.moderateProduct(productId = product.id, featured = !product.isFeatured)
        }
    }

    fun deleteProduct(productId: String, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.deleteProductAdmin(productId)
        }
    }

    fun upsertSubcategory(sub: SubcategoryOption, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.upsertSubcategory(sub)
        }
    }

    fun setAdStatus(adId: String, status: String, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.updateAdStatus(adId, status)
        }
    }

    fun setOrderStatus(orderId: String, status: String, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.updateOrderStatus(orderId, status)
        }
    }

    fun resolveVerification(reqId: String, userId: String, approve: Boolean, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.resolveVerification(reqId, userId, approve)
        }
    }

    fun setReportStatus(reportId: String, status: String, successMsg: String) {
        runAdminAction(successMsg) {
            adminRepository.updateReportStatus(reportId, status)
        }
    }

    fun saveAppConfig(
        support: SupportConfig,
        flags: FeatureFlags,
        successMsg: String,
    ) {
        if (!isAdmin || _uiState.value.isActionRunning) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionRunning = true, error = null, message = null) }
            val pairs = listOf(
                "support_email" to support.email.orEmpty(),
                "support_phone" to support.phone.orEmpty(),
                "support_hours" to support.hours.orEmpty(),
                "ads_enabled" to flags.adsEnabled.toString(),
                "transaction_commission_enabled" to flags.transactionCommissionEnabled.toString(),
                "payment_gateway_configured" to flags.paymentGatewayConfigured.toString(),
            )
            var failure: Throwable? = null
            for ((k, v) in pairs) {
                val r = adminRepository.upsertAppConfig(k, v)
                if (r.isFailure) {
                    failure = r.exceptionOrNull()
                    break
                }
            }
            _uiState.update {
                it.copy(
                    isActionRunning = false,
                    message = if (failure == null) successMsg else null,
                    error = failure?.localizedMessage,
                )
            }
            if (failure == null) {
                onGlobalDataChanged()
            }
        }
    }

    private fun runAdminAction(successMsg: String, block: suspend () -> Result<Unit>) {
        if (!isAdmin || _uiState.value.isActionRunning) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionRunning = true, error = null, message = null) }
            val res = block()
            _uiState.update {
                it.copy(
                    isActionRunning = false,
                    message = if (res.isSuccess) successMsg else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
            if (res.isSuccess) {
                refreshAll()
                onGlobalDataChanged()
            }
        }
    }
}
