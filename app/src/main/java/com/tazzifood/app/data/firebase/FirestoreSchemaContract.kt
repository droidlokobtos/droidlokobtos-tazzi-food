package com.tazzifood.app.data.firebase

/**
 * Contrato estrutural das coleções planejadas para o Cloud Firestore.
 * Mantém a nomenclatura centralizada para evitar divergências entre camadas
 * quando a persistência em nuvem for ativada.
 */
object FirestoreSchemaContract {
    object Collections {
        const val USERS = "users"
        const val ADMINISTRATORS = "administrators"
        const val RESTAURANTS = "restaurants"
        const val ORDERS = "orders"
        const val PROMOTIONS = "promotions"
        const val SPONSORED_CAMPAIGNS = "sponsoredCampaigns"
    }

    object Subcollections {
        const val MENU_ITEMS = "menuItems"
        const val ADDRESSES = "addresses"
        const val ORDER_EVENTS = "events"
    }

    object Fields {
        const val OWNER_ID = "ownerId"
        const val CREATED_AT = "createdAt"
        const val UPDATED_AT = "updatedAt"
        const val STATUS = "status"
        const val PROMOTION_TYPE = "promotionType"
        const val DISCOUNT_PERCENT = "discountPercent"
        const val DISPLAY_PRICE = "displayPrice"
        const val IS_SPONSORED = "isSponsored"
        const val IS_ACTIVE = "isActive"
        const val TARGET_RESTAURANT_ID = "targetRestaurantId"
        const val TARGET_PRODUCT_ID = "targetProductId"
        const val MANAGED_BY_ADMIN_ID = "managedByAdminId"
        const val DISPLAY_ORDER = "displayOrder"
    }
}
