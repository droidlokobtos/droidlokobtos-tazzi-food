package com.tazzifood.app.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class DeliveryAddress(
    val street: String = "",
    val complement: String = "",
) {
    val isConfigured: Boolean get() = street.isNotBlank()

    fun formatted(): String = buildString {
        append(street.trim())
        if (complement.isNotBlank()) {
            append(" · ")
            append(complement.trim())
        }
    }
}

enum class CategoryKey {
    ALL,
    CONTEMPORARY,
    ITALIAN,
    GRILL,
    JAPANESE,
    HEALTHY,
    BAKERY,
}

data class CulinaryCategory(
    val key: CategoryKey,
    @param:StringRes val nameRes: Int,
)

data class MenuProductShowcase(
    val id: String,
    val restaurantId: String,
    @param:StringRes val sectionRes: Int,
    @param:StringRes val nameRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:StringRes val priceLabelRes: Int,
    @param:StringRes val prepTimeLabelRes: Int,
    @param:DrawableRes val imageRes: Int,
)

data class RestaurantShowcase(
    val id: String,
    val categoryKey: CategoryKey,
    @param:StringRes val nameRes: Int,
    @param:StringRes val subtitleRes: Int,
    @param:StringRes val aboutRes: Int,
    @param:StringRes val ratingLabelRes: Int,
    @param:StringRes val etaLabelRes: Int,
    @param:StringRes val deliveryFeeLabelRes: Int,
    @param:DrawableRes val imageRes: Int,
    val isFeatured: Boolean,
    val isNearby: Boolean,
    val menuItems: List<MenuProductShowcase>,
)

data class CartLineItem(
    val product: MenuProductShowcase,
    val restaurantNameRes: Int,
    val quantity: Int,
    val notes: String = "",
)

data class TrackingStage(
    val stepNumber: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
)

enum class PromotionType {
    PERCENTAGE_DISCOUNT,
    SPECIAL_OFFER,
    COMBO,
}

sealed interface PromotionTarget {
    data class Restaurant(val restaurantId: String) : PromotionTarget
    data class Product(val productId: String) : PromotionTarget
}

/**
 * Modelo de promoção e campanha patrocinada preparado para gerenciamento
 * centralizado pelo painel administrativo (ADM Master) via Cloud Firestore.
 */
data class PromotionShowcase(
    val id: String,
    val type: PromotionType,
    @param:StringRes val badgeLabelRes: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:DrawableRes val imageRes: Int,
    val target: PromotionTarget,
    val discountPercentage: Int? = null,
    val registeredPriceLabel: String? = null,
    val isSponsored: Boolean = false,
    val isDemo: Boolean = true,
)
