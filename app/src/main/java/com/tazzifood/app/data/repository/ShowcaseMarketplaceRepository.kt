package com.tazzifood.app.data.repository

import com.tazzifood.app.R
import com.tazzifood.app.domain.model.CategoryKey
import com.tazzifood.app.domain.model.CulinaryCategory
import com.tazzifood.app.domain.model.MenuProductShowcase
import com.tazzifood.app.domain.model.PromotionShowcase
import com.tazzifood.app.domain.model.PromotionTarget
import com.tazzifood.app.domain.model.PromotionType
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.domain.model.TrackingStage
import com.tazzifood.app.domain.repository.MarketplaceRepository

/**
 * Implementação estrutural de vitrine para a etapa inicial do TAZZI FOOD.
 * Apresenta modelos visuais claros e transparentes sem inventar restaurantes reais,
 * preços ou pedidos.
 */
class ShowcaseMarketplaceRepository : MarketplaceRepository {

    private val categories = listOf(
        CulinaryCategory(CategoryKey.ALL, R.string.cat_all),
        CulinaryCategory(CategoryKey.CONTEMPORARY, R.string.cat_contemporary),
        CulinaryCategory(CategoryKey.ITALIAN, R.string.cat_italian),
        CulinaryCategory(CategoryKey.GRILL, R.string.cat_grill),
        CulinaryCategory(CategoryKey.JAPANESE, R.string.cat_japanese),
        CulinaryCategory(CategoryKey.HEALTHY, R.string.cat_healthy),
        CulinaryCategory(CategoryKey.BAKERY, R.string.cat_bakery),
    )

    private val restaurants = listOf(
        RestaurantShowcase(
            id = "showcase_contemporary",
            categoryKey = CategoryKey.CONTEMPORARY,
            nameRes = R.string.rest_contemporary_name,
            subtitleRes = R.string.rest_contemporary_subtitle,
            aboutRes = R.string.rest_contemporary_about,
            ratingLabelRes = R.string.metric_rating_pending,
            etaLabelRes = R.string.metric_eta_dynamic,
            deliveryFeeLabelRes = R.string.metric_delivery_calculated,
            imageRes = R.drawable.img_cuisine_contemporary,
            isFeatured = true,
            isNearby = true,
            menuItems = listOf(
                MenuProductShowcase(
                    id = "dish_contemp_01",
                    restaurantId = "showcase_contemporary",
                    sectionRes = R.string.menu_section_signatures,
                    nameRes = R.string.dish_contemporary_01_name,
                    descriptionRes = R.string.dish_contemporary_01_desc,
                    priceLabelRes = R.string.metric_price_catalog,
                    prepTimeLabelRes = R.string.metric_prep_dynamic,
                    imageRes = R.drawable.img_cuisine_contemporary,
                ),
                MenuProductShowcase(
                    id = "dish_contemp_02",
                    restaurantId = "showcase_contemporary",
                    sectionRes = R.string.menu_section_classics,
                    nameRes = R.string.dish_contemporary_02_name,
                    descriptionRes = R.string.dish_contemporary_02_desc,
                    priceLabelRes = R.string.metric_price_catalog,
                    prepTimeLabelRes = R.string.metric_prep_dynamic,
                    imageRes = R.drawable.img_tazzi_hero,
                ),
            ),
        ),
        RestaurantShowcase(
            id = "showcase_artisan",
            categoryKey = CategoryKey.ITALIAN,
            nameRes = R.string.rest_artisan_name,
            subtitleRes = R.string.rest_artisan_subtitle,
            aboutRes = R.string.rest_artisan_about,
            ratingLabelRes = R.string.metric_rating_pending,
            etaLabelRes = R.string.metric_eta_dynamic,
            deliveryFeeLabelRes = R.string.metric_delivery_calculated,
            imageRes = R.drawable.img_cuisine_artisan,
            isFeatured = true,
            isNearby = false,
            menuItems = listOf(
                MenuProductShowcase(
                    id = "dish_artisan_01",
                    restaurantId = "showcase_artisan",
                    sectionRes = R.string.menu_section_signatures,
                    nameRes = R.string.dish_artisan_01_name,
                    descriptionRes = R.string.dish_artisan_01_desc,
                    priceLabelRes = R.string.metric_price_catalog,
                    prepTimeLabelRes = R.string.metric_prep_dynamic,
                    imageRes = R.drawable.img_cuisine_artisan,
                ),
                MenuProductShowcase(
                    id = "dish_artisan_02",
                    restaurantId = "showcase_artisan",
                    sectionRes = R.string.menu_section_classics,
                    nameRes = R.string.dish_artisan_02_name,
                    descriptionRes = R.string.dish_artisan_02_desc,
                    priceLabelRes = R.string.metric_price_catalog,
                    prepTimeLabelRes = R.string.metric_prep_dynamic,
                    imageRes = R.drawable.img_tazzi_offer_banner,
                ),
            ),
        ),
        RestaurantShowcase(
            id = "showcase_grill",
            categoryKey = CategoryKey.GRILL,
            nameRes = R.string.rest_grill_name,
            subtitleRes = R.string.rest_grill_subtitle,
            aboutRes = R.string.rest_grill_about,
            ratingLabelRes = R.string.metric_rating_pending,
            etaLabelRes = R.string.metric_eta_dynamic,
            deliveryFeeLabelRes = R.string.metric_delivery_calculated,
            imageRes = R.drawable.img_tazzi_hero,
            isFeatured = false,
            isNearby = true,
            menuItems = listOf(
                MenuProductShowcase(
                    id = "dish_grill_01",
                    restaurantId = "showcase_grill",
                    sectionRes = R.string.menu_section_signatures,
                    nameRes = R.string.dish_grill_01_name,
                    descriptionRes = R.string.dish_grill_01_desc,
                    priceLabelRes = R.string.metric_price_catalog,
                    prepTimeLabelRes = R.string.metric_prep_dynamic,
                    imageRes = R.drawable.img_tazzi_hero,
                ),
                MenuProductShowcase(
                    id = "dish_grill_02",
                    restaurantId = "showcase_grill",
                    sectionRes = R.string.menu_section_classics,
                    nameRes = R.string.dish_grill_02_name,
                    descriptionRes = R.string.dish_grill_02_desc,
                    priceLabelRes = R.string.metric_price_catalog,
                    prepTimeLabelRes = R.string.metric_prep_dynamic,
                    imageRes = R.drawable.img_cuisine_contemporary,
                ),
            ),
        ),
        RestaurantShowcase(
            id = "showcase_healthy",
            categoryKey = CategoryKey.HEALTHY,
            nameRes = R.string.rest_executive_name,
            subtitleRes = R.string.rest_executive_subtitle,
            aboutRes = R.string.rest_executive_about,
            ratingLabelRes = R.string.metric_rating_pending,
            etaLabelRes = R.string.metric_eta_dynamic,
            deliveryFeeLabelRes = R.string.metric_delivery_calculated,
            imageRes = R.drawable.img_tazzi_offer_banner,
            isFeatured = true,
            isNearby = true,
            menuItems = listOf(
                MenuProductShowcase(
                    id = "dish_healthy_01",
                    restaurantId = "showcase_healthy",
                    sectionRes = R.string.menu_section_signatures,
                    nameRes = R.string.dish_healthy_01_name,
                    descriptionRes = R.string.dish_healthy_01_desc,
                    priceLabelRes = R.string.metric_price_catalog,
                    prepTimeLabelRes = R.string.metric_prep_dynamic,
                    imageRes = R.drawable.img_tazzi_offer_banner,
                ),
                MenuProductShowcase(
                    id = "dish_healthy_02",
                    restaurantId = "showcase_healthy",
                    sectionRes = R.string.menu_section_classics,
                    nameRes = R.string.dish_healthy_02_name,
                    descriptionRes = R.string.dish_healthy_02_desc,
                    priceLabelRes = R.string.metric_price_catalog,
                    prepTimeLabelRes = R.string.metric_prep_dynamic,
                    imageRes = R.drawable.img_cuisine_contemporary,
                ),
            ),
        ),
    )

    private val promotions = listOf(
        PromotionShowcase(
            id = "promo_demo_discount",
            type = PromotionType.PERCENTAGE_DISCOUNT,
            badgeLabelRes = R.string.promo_badge_discount_demo,
            titleRes = R.string.promo_discount_title,
            descriptionRes = R.string.promo_discount_desc,
            imageRes = R.drawable.img_cuisine_contemporary,
            target = PromotionTarget.Product("dish_contemp_01"),
            discountPercentage = null,
            registeredPriceLabel = null,
            isSponsored = true,
            isDemo = true,
        ),
        PromotionShowcase(
            id = "promo_demo_combo",
            type = PromotionType.COMBO,
            badgeLabelRes = R.string.promo_badge_combo_demo,
            titleRes = R.string.promo_combo_title,
            descriptionRes = R.string.promo_combo_desc,
            imageRes = R.drawable.img_cuisine_artisan,
            target = PromotionTarget.Restaurant("showcase_artisan"),
            discountPercentage = null,
            registeredPriceLabel = null,
            isSponsored = false,
            isDemo = true,
        ),
        PromotionShowcase(
            id = "promo_demo_sponsored",
            type = PromotionType.SPECIAL_OFFER,
            badgeLabelRes = R.string.promo_badge_special_demo,
            titleRes = R.string.promo_sponsored_title,
            descriptionRes = R.string.promo_sponsored_desc,
            imageRes = R.drawable.img_tazzi_hero,
            target = PromotionTarget.Restaurant("showcase_grill"),
            discountPercentage = null,
            registeredPriceLabel = null,
            isSponsored = true,
            isDemo = true,
        ),
        PromotionShowcase(
            id = "promo_demo_seasonal",
            type = PromotionType.SPECIAL_OFFER,
            badgeLabelRes = R.string.promo_badge_special_demo,
            titleRes = R.string.promo_seasonal_title,
            descriptionRes = R.string.promo_seasonal_desc,
            imageRes = R.drawable.img_tazzi_offer_banner,
            target = PromotionTarget.Product("dish_healthy_01"),
            discountPercentage = null,
            registeredPriceLabel = null,
            isSponsored = false,
            isDemo = true,
        ),
    )

    private val trackingStages = listOf(
        TrackingStage(1, R.string.tracking_step_1_title, R.string.tracking_step_1_desc),
        TrackingStage(2, R.string.tracking_step_2_title, R.string.tracking_step_2_desc),
        TrackingStage(3, R.string.tracking_step_3_title, R.string.tracking_step_3_desc),
        TrackingStage(4, R.string.tracking_step_4_title, R.string.tracking_step_4_desc),
    )

    override fun getCategories(): List<CulinaryCategory> = categories

    override fun getPromotions(): List<PromotionShowcase> = promotions

    override fun getRestaurants(): List<RestaurantShowcase> = restaurants

    override fun getRestaurantById(restaurantId: String): RestaurantShowcase? =
        restaurants.find { it.id == restaurantId }

    override fun getProductById(productId: String): Pair<RestaurantShowcase, MenuProductShowcase>? {
        restaurants.forEach { restaurant ->
            val item = restaurant.menuItems.find { it.id == productId }
            if (item != null) return restaurant to item
        }
        return null
    }

    override fun getTrackingStages(): List<TrackingStage> = trackingStages
}
