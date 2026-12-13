package com.tazzifood.app.ui.viewmodel

import android.content.Context
import android.util.Patterns
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tazzifood.app.R
import com.tazzifood.app.TazziApplication
import com.tazzifood.app.data.firebase.AuthUserMessageException
import com.tazzifood.app.data.firebase.GoogleSignInCancelledException
import com.tazzifood.app.data.repository.FirebaseNotConfiguredException
import com.tazzifood.app.domain.model.CartLineItem
import com.tazzifood.app.domain.model.CategoryKey
import com.tazzifood.app.domain.model.CulinaryCategory
import com.tazzifood.app.domain.model.DeliveryAddress
import com.tazzifood.app.domain.model.MenuProductShowcase
import com.tazzifood.app.domain.model.PlatformModule
import com.tazzifood.app.domain.model.PromotionShowcase
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.domain.model.ServicePillar
import com.tazzifood.app.domain.model.ServiceStep
import com.tazzifood.app.domain.model.TrackingStage
import com.tazzifood.app.domain.model.UserSessionState
import com.tazzifood.app.domain.repository.AuthRepository
import com.tazzifood.app.domain.repository.MarketplaceRepository
import com.tazzifood.app.domain.repository.PlatformOverviewRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthFeedbackState(
    val isLoading: Boolean = false,
    @param:StringRes val errorMessageRes: Int? = null,
    val errorDetail: String? = null,
    @param:StringRes val successMessageRes: Int? = null,
)

data class TazziUiState(
    val pillars: List<ServicePillar> = emptyList(),
    val serviceSteps: List<ServiceStep> = emptyList(),
    val platformModules: List<PlatformModule> = emptyList(),
    val sessionState: UserSessionState = UserSessionState.Unauthenticated,
    val isFirebaseIntegrationActive: Boolean = false,
    val authFeedback: AuthFeedbackState = AuthFeedbackState(),
    val hasCompletedSplash: Boolean = false,
    // Marketplace consumer state
    val deliveryAddress: DeliveryAddress = DeliveryAddress(),
    val categories: List<CulinaryCategory> = emptyList(),
    val selectedCategory: CategoryKey = CategoryKey.ALL,
    val searchQuery: String = "",
    val promotions: List<PromotionShowcase> = emptyList(),
    val restaurants: List<RestaurantShowcase> = emptyList(),
    val favoriteRestaurantIds: Set<String> = emptySet(),
    val cartItems: List<CartLineItem> = emptyList(),
    val trackingStages: List<TrackingStage> = emptyList(),
) {
    val totalCartCount: Int get() = cartItems.sumOf { it.quantity }
}

private data class MarketplaceMutableState(
    val deliveryAddress: DeliveryAddress = DeliveryAddress(),
    val selectedCategory: CategoryKey = CategoryKey.ALL,
    val searchQuery: String = "",
    val favoriteRestaurantIds: Set<String> = emptySet(),
    val cartItems: List<CartLineItem> = emptyList(),
)

class MainViewModel(
    private val authRepository: AuthRepository,
    platformOverviewRepository: PlatformOverviewRepository,
    private val marketplaceRepository: MarketplaceRepository,
) : ViewModel() {

    private val _hasCompletedSplash = MutableStateFlow(false)
    private val _marketplaceState = MutableStateFlow(MarketplaceMutableState())
    private val _authFeedback = MutableStateFlow(AuthFeedbackState())
    private var hasAttemptedSilentSignIn = false

    private val pillars = platformOverviewRepository.getServicePillars()
    private val steps = platformOverviewRepository.getServiceSteps()
    private val modules = platformOverviewRepository.getPlatformModules()
    private val categories = marketplaceRepository.getCategories()
    private val promotions = marketplaceRepository.getPromotions()
    private val restaurants = marketplaceRepository.getRestaurants()
    private val trackingStages = marketplaceRepository.getTrackingStages()

    val uiState: StateFlow<TazziUiState> = combine(
        authRepository.sessionState,
        _hasCompletedSplash,
        _marketplaceState,
        _authFeedback,
    ) { session, splashDone, market, authFeedback ->
        TazziUiState(
            pillars = pillars,
            serviceSteps = steps,
            platformModules = modules,
            sessionState = session,
            isFirebaseIntegrationActive = authRepository.isFirebaseIntegrationActive,
            authFeedback = authFeedback,
            hasCompletedSplash = splashDone,
            deliveryAddress = market.deliveryAddress,
            categories = categories,
            selectedCategory = market.selectedCategory,
            searchQuery = market.searchQuery,
            promotions = promotions,
            restaurants = restaurants,
            favoriteRestaurantIds = market.favoriteRestaurantIds,
            cartItems = market.cartItems,
            trackingStages = trackingStages,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TazziUiState(
            pillars = pillars,
            serviceSteps = steps,
            platformModules = modules,
            sessionState = authRepository.sessionState.value,
            isFirebaseIntegrationActive = authRepository.isFirebaseIntegrationActive,
            hasCompletedSplash = false,
            categories = categories,
            promotions = promotions,
            restaurants = restaurants,
            trackingStages = trackingStages,
        ),
    )

    fun markSplashCompleted() {
        _hasCompletedSplash.value = true
    }

    fun clearAuthFeedback() {
        _authFeedback.value = AuthFeedbackState()
    }

    fun signInWithEmail(email: String, password: String) {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            _authFeedback.value = AuthFeedbackState(errorMessageRes = R.string.auth_error_invalid_email)
            return
        }
        if (password.length < 6) {
            _authFeedback.value = AuthFeedbackState(errorMessageRes = R.string.auth_error_invalid_password)
            return
        }
        viewModelScope.launch {
            _authFeedback.value = AuthFeedbackState(isLoading = true)
            val result = authRepository.signInWithEmail(cleanEmail, password)
            _authFeedback.value = mapAuthResultToFeedback(result)
        }
    }

    fun signUpWithEmail(name: String, email: String, password: String) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanName.length < 2) {
            _authFeedback.value = AuthFeedbackState(errorMessageRes = R.string.auth_error_invalid_name)
            return
        }
        if (!isValidEmail(cleanEmail)) {
            _authFeedback.value = AuthFeedbackState(errorMessageRes = R.string.auth_error_invalid_email)
            return
        }
        if (password.length < 6) {
            _authFeedback.value = AuthFeedbackState(errorMessageRes = R.string.auth_error_invalid_password)
            return
        }
        viewModelScope.launch {
            _authFeedback.value = AuthFeedbackState(isLoading = true)
            val result = authRepository.signUpWithEmail(cleanName, cleanEmail, password)
            _authFeedback.value = mapAuthResultToFeedback(result)
        }
    }

    fun sendPasswordReset(email: String) {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            _authFeedback.value = AuthFeedbackState(errorMessageRes = R.string.auth_error_invalid_email)
            return
        }
        viewModelScope.launch {
            _authFeedback.value = AuthFeedbackState(isLoading = true)
            val result = authRepository.sendPasswordResetEmail(cleanEmail)
            _authFeedback.value = mapAuthResultToFeedback(
                result = result,
                successMessageRes = R.string.auth_reset_sent,
            )
        }
    }

    fun requestGoogleSignIn(context: Context) {
        viewModelScope.launch {
            _authFeedback.value = AuthFeedbackState(isLoading = true)
            val result = authRepository.signInWithGoogle(context)
            _authFeedback.value = mapAuthResultToFeedback(result)
        }
    }

    fun attemptSilentSignIn(context: Context) {
        if (hasAttemptedSilentSignIn) return
        hasAttemptedSilentSignIn = true
        viewModelScope.launch {
            authRepository.attemptSilentSignIn(context)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _authFeedback.value = AuthFeedbackState()
        }
    }

    private fun mapAuthResultToFeedback(
        result: Result<Unit>,
        @StringRes successMessageRes: Int? = null,
    ): AuthFeedbackState =
        result.fold(
            onSuccess = { AuthFeedbackState(successMessageRes = successMessageRes) },
            onFailure = { error ->
                when (error) {
                    is GoogleSignInCancelledException -> AuthFeedbackState()
                    is FirebaseNotConfiguredException -> AuthFeedbackState(
                        errorMessageRes = R.string.auth_error_firebase_not_configured,
                    )
                    is AuthUserMessageException -> AuthFeedbackState(
                        errorMessageRes = error.messageRes,
                    )
                    else -> AuthFeedbackState(errorDetail = error.localizedMessage)
                }
            },
        )

    private fun isValidEmail(email: String): Boolean =
        email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()

    fun updateDeliveryAddress(street: String, complement: String) {
        _marketplaceState.update {
            it.copy(
                deliveryAddress = DeliveryAddress(
                    street = street.trim(),
                    complement = complement.trim(),
                ),
            )
        }
    }

    fun clearDeliveryAddress() {
        _marketplaceState.update {
            it.copy(deliveryAddress = DeliveryAddress())
        }
    }

    fun selectCategory(categoryKey: CategoryKey) {
        _marketplaceState.update { it.copy(selectedCategory = categoryKey) }
    }

    fun updateSearchQuery(query: String) {
        _marketplaceState.update { it.copy(searchQuery = query) }
    }

    fun toggleFavorite(restaurantId: String) {
        _marketplaceState.update { current ->
            val updated = if (restaurantId in current.favoriteRestaurantIds) {
                current.favoriteRestaurantIds - restaurantId
            } else {
                current.favoriteRestaurantIds + restaurantId
            }
            current.copy(favoriteRestaurantIds = updated)
        }
    }

    fun addToCart(
        product: MenuProductShowcase,
        @StringRes restaurantNameRes: Int,
        quantity: Int,
        notes: String,
    ) {
        if (quantity <= 0) return
        val normalizedNotes = notes.trim()
        _marketplaceState.update { current ->
            val existingIndex = current.cartItems.indexOfFirst {
                it.product.id == product.id && it.notes == normalizedNotes
            }
            val updatedList = current.cartItems.toMutableList()
            if (existingIndex >= 0) {
                val existing = updatedList[existingIndex]
                updatedList[existingIndex] = existing.copy(quantity = existing.quantity + quantity)
            } else {
                updatedList.add(
                    CartLineItem(
                        product = product,
                        restaurantNameRes = restaurantNameRes,
                        quantity = quantity,
                        notes = normalizedNotes,
                    ),
                )
            }
            current.copy(cartItems = updatedList)
        }
    }

    fun updateCartItemQuantity(index: Int, delta: Int) {
        _marketplaceState.update { current ->
            if (index !in current.cartItems.indices) return@update current
            val updatedList = current.cartItems.toMutableList()
            val item = updatedList[index]
            val nextQty = item.quantity + delta
            if (nextQty <= 0) {
                updatedList.removeAt(index)
            } else {
                updatedList[index] = item.copy(quantity = nextQty)
            }
            current.copy(cartItems = updatedList)
        }
    }

    fun clearCart() {
        _marketplaceState.update { it.copy(cartItems = emptyList()) }
    }

    fun getRestaurantById(restaurantId: String): RestaurantShowcase? =
        marketplaceRepository.getRestaurantById(restaurantId)

    fun getProductById(productId: String): Pair<RestaurantShowcase, MenuProductShowcase>? =
        marketplaceRepository.getProductById(productId)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TazziApplication
                MainViewModel(
                    authRepository = app.container.authRepository,
                    platformOverviewRepository = app.container.platformOverviewRepository,
                    marketplaceRepository = app.container.marketplaceRepository,
                )
            }
        }
    }
}
