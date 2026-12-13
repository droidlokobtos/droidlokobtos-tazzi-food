package com.tazzifood.app.domain.repository

import com.tazzifood.app.domain.model.CulinaryCategory
import com.tazzifood.app.domain.model.MenuProductShowcase
import com.tazzifood.app.domain.model.PromotionShowcase
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.domain.model.TrackingStage

/**
 * Contrato do catálogo de apresentação do marketplace.
 * Preparado para ser substituído por fonte em tempo real do Cloud Firestore
 * e gerenciamento de promoções pelo ADM Master.
 */
interface MarketplaceRepository {
    fun getCategories(): List<CulinaryCategory>
    fun getPromotions(): List<PromotionShowcase>
    fun getRestaurants(): List<RestaurantShowcase>
    fun getRestaurantById(restaurantId: String): RestaurantShowcase?
    fun getProductById(productId: String): Pair<RestaurantShowcase, MenuProductShowcase>?
    fun getTrackingStages(): List<TrackingStage>
}
