package com.tazzifood.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.PromotionTarget
import com.tazzifood.app.ui.screens.CartScreen
import com.tazzifood.app.ui.screens.FavoritesScreen
import com.tazzifood.app.ui.screens.HomeScreen
import com.tazzifood.app.ui.screens.MenuScreen
import com.tazzifood.app.ui.screens.OrdersTrackingScreen
import com.tazzifood.app.ui.screens.PlatformReadinessScreen
import com.tazzifood.app.ui.screens.ProductDetailScreen
import com.tazzifood.app.ui.screens.ProfileScreen
import com.tazzifood.app.ui.screens.RestaurantDetailScreen
import com.tazzifood.app.ui.screens.SearchScreen
import com.tazzifood.app.ui.screens.SplashScreen
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziNavy
import com.tazzifood.app.ui.theme.TazziSurfaceElevated
import com.tazzifood.app.ui.theme.TazziTextMuted
import com.tazzifood.app.ui.theme.TazziWhite
import com.tazzifood.app.ui.viewmodel.MainViewModel

sealed class TazziRoute(val route: String) {
    data object Splash : TazziRoute("splash")
    data object Home : TazziRoute("home")
    data object Search : TazziRoute("search")
    data object Orders : TazziRoute("orders")
    data object Favorites : TazziRoute("favorites")
    data object Profile : TazziRoute("profile")
    data object Cart : TazziRoute("cart")
    data object Platform : TazziRoute("platform")

    data object RestaurantDetails : TazziRoute("restaurant/{restaurantId}") {
        fun createRoute(restaurantId: String): String = "restaurant/$restaurantId"
    }

    data object Menu : TazziRoute("menu/{restaurantId}") {
        fun createRoute(restaurantId: String): String = "menu/$restaurantId"
    }

    data object ProductDetails : TazziRoute("product/{productId}") {
        fun createRoute(productId: String): String = "product/$productId"
    }
}

private data class TopLevelNavItem(
    val route: TazziRoute,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val topLevelDestinations = listOf(
    TopLevelNavItem(
        route = TazziRoute.Home,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home_item",
    ),
    TopLevelNavItem(
        route = TazziRoute.Search,
        labelRes = R.string.nav_search,
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search,
        testTag = "nav_search_item",
    ),
    TopLevelNavItem(
        route = TazziRoute.Orders,
        labelRes = R.string.nav_orders,
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_orders_item",
    ),
    TopLevelNavItem(
        route = TazziRoute.Favorites,
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_favorites_item",
    ),
    TopLevelNavItem(
        route = TazziRoute.Profile,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.PersonOutline,
        testTag = "nav_profile_item",
    ),
)

@Composable
fun TazziAppRoot(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()

    LaunchedEffect(Unit) {
        viewModel.attemptSilentSignIn(context)
    }

    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showTopLevelChrome = currentRoute in setOf(
        TazziRoute.Home.route,
        TazziRoute.Search.route,
        TazziRoute.Orders.route,
        TazziRoute.Favorites.route,
        TazziRoute.Profile.route,
    )

    fun navigateTopLevel(destination: TazziRoute) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(TazziBackground),
    ) {
        val useNavigationRail = maxWidth >= 600.dp && showTopLevelChrome

        Scaffold(
            containerColor = TazziBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelChrome && !useNavigationRail) {
                    NavigationBar(
                        containerColor = TazziSurfaceElevated,
                        contentColor = TazziWhite,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        topLevelDestinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route.route
                            } == true

                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TazziWhite,
                                    selectedTextColor = TazziAccent,
                                    indicatorColor = TazziNavy,
                                    unselectedIconColor = TazziTextMuted,
                                    unselectedTextColor = TazziTextMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = TazziSurfaceElevated,
                        contentColor = TazziWhite,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        topLevelDestinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route.route
                            } == true

                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(item.labelRes))
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TazziWhite,
                                    selectedTextColor = TazziAccent,
                                    indicatorColor = TazziNavy,
                                    unselectedIconColor = TazziTextMuted,
                                    unselectedTextColor = TazziTextMuted,
                                ),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = TazziRoute.Splash.route,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable(TazziRoute.Splash.route) {
                        SplashScreen(
                            onFinished = {
                                viewModel.markSplashCompleted()
                                navController.navigate(TazziRoute.Home.route) {
                                    popUpTo(TazziRoute.Splash.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(TazziRoute.Home.route) {
                        HomeScreen(
                            deliveryAddress = uiState.deliveryAddress,
                            cartCount = uiState.totalCartCount,
                            categories = uiState.categories,
                            selectedCategory = uiState.selectedCategory,
                            promotions = uiState.promotions,
                            restaurants = uiState.restaurants,
                            favoriteIds = uiState.favoriteRestaurantIds,
                            onSaveAddress = viewModel::updateDeliveryAddress,
                            onClearAddress = viewModel::clearDeliveryAddress,
                            onSelectCategory = viewModel::selectCategory,
                            onSearchBarClick = { navigateTopLevel(TazziRoute.Search) },
                            onCartClick = { navController.navigate(TazziRoute.Cart.route) },
                            onPromotionClick = { target ->
                                when (target) {
                                    is PromotionTarget.Restaurant -> navController.navigate(
                                        TazziRoute.RestaurantDetails.createRoute(target.restaurantId),
                                    )
                                    is PromotionTarget.Product -> navController.navigate(
                                        TazziRoute.ProductDetails.createRoute(target.productId),
                                    )
                                }
                            },
                            onRestaurantClick = { restaurantId ->
                                navController.navigate(TazziRoute.RestaurantDetails.createRoute(restaurantId))
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                        )
                    }

                    composable(TazziRoute.Search.route) {
                        SearchScreen(
                            query = uiState.searchQuery,
                            categories = uiState.categories,
                            selectedCategory = uiState.selectedCategory,
                            restaurants = uiState.restaurants,
                            favoriteIds = uiState.favoriteRestaurantIds,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSelectCategory = viewModel::selectCategory,
                            onRestaurantClick = { restaurantId ->
                                navController.navigate(TazziRoute.RestaurantDetails.createRoute(restaurantId))
                            },
                            onProductClick = { productId ->
                                navController.navigate(TazziRoute.ProductDetails.createRoute(productId))
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                        )
                    }

                    composable(TazziRoute.Orders.route) {
                        OrdersTrackingScreen(
                            trackingStages = uiState.trackingStages,
                        )
                    }

                    composable(TazziRoute.Favorites.route) {
                        FavoritesScreen(
                            restaurants = uiState.restaurants,
                            favoriteIds = uiState.favoriteRestaurantIds,
                            onRestaurantClick = { restaurantId ->
                                navController.navigate(TazziRoute.RestaurantDetails.createRoute(restaurantId))
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onExploreClick = { navigateTopLevel(TazziRoute.Home) },
                        )
                    }

                    composable(TazziRoute.Profile.route) {
                        ProfileScreen(
                            sessionState = uiState.sessionState,
                            isFirebaseIntegrationActive = uiState.isFirebaseIntegrationActive,
                            authFeedback = uiState.authFeedback,
                            deliveryAddress = uiState.deliveryAddress,
                            onSignInWithEmail = viewModel::signInWithEmail,
                            onSignUpWithEmail = viewModel::signUpWithEmail,
                            onSendPasswordReset = viewModel::sendPasswordReset,
                            onGoogleSignInClick = viewModel::requestGoogleSignIn,
                            onSignOutClick = viewModel::signOut,
                            onClearAuthFeedback = viewModel::clearAuthFeedback,
                            onSaveAddress = viewModel::updateDeliveryAddress,
                            onClearAddress = viewModel::clearDeliveryAddress,
                            onOpenOrders = { navigateTopLevel(TazziRoute.Orders) },
                            onOpenCart = { navController.navigate(TazziRoute.Cart.route) },
                            onOpenPlatformArchitecture = {
                                navController.navigate(TazziRoute.Platform.route)
                            },
                        )
                    }

                    composable(
                        route = TazziRoute.RestaurantDetails.route,
                        arguments = listOf(navArgument("restaurantId") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val restaurantId = backStackEntry.arguments?.getString("restaurantId").orEmpty()
                        val restaurant = viewModel.getRestaurantById(restaurantId)
                        if (restaurant != null) {
                            RestaurantDetailScreen(
                                restaurant = restaurant,
                                isFavorite = restaurant.id in uiState.favoriteRestaurantIds,
                                onBackClick = { navController.popBackStack() },
                                onToggleFavorite = { viewModel.toggleFavorite(restaurant.id) },
                                onOpenMenu = {
                                    navController.navigate(TazziRoute.Menu.createRoute(restaurant.id))
                                },
                                onProductClick = { productId ->
                                    navController.navigate(TazziRoute.ProductDetails.createRoute(productId))
                                },
                            )
                        }
                    }

                    composable(
                        route = TazziRoute.Menu.route,
                        arguments = listOf(navArgument("restaurantId") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val restaurantId = backStackEntry.arguments?.getString("restaurantId").orEmpty()
                        val restaurant = viewModel.getRestaurantById(restaurantId)
                        if (restaurant != null) {
                            MenuScreen(
                                restaurant = restaurant,
                                cartCount = uiState.totalCartCount,
                                onBackClick = { navController.popBackStack() },
                                onProductClick = { productId ->
                                    navController.navigate(TazziRoute.ProductDetails.createRoute(productId))
                                },
                                onOpenCart = { navController.navigate(TazziRoute.Cart.route) },
                            )
                        }
                    }

                    composable(
                        route = TazziRoute.ProductDetails.route,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val productId = backStackEntry.arguments?.getString("productId").orEmpty()
                        val pair = viewModel.getProductById(productId)
                        if (pair != null) {
                            val (restaurant, product) = pair
                            ProductDetailScreen(
                                restaurant = restaurant,
                                product = product,
                                onBackClick = { navController.popBackStack() },
                                onAddToCart = { quantity, notes ->
                                    viewModel.addToCart(
                                        product = product,
                                        restaurantNameRes = restaurant.nameRes,
                                        quantity = quantity,
                                        notes = notes,
                                    )
                                    navController.navigate(TazziRoute.Cart.route)
                                },
                            )
                        }
                    }

                    composable(TazziRoute.Cart.route) {
                        CartScreen(
                            cartItems = uiState.cartItems,
                            deliveryAddress = uiState.deliveryAddress,
                            onBackClick = { navController.popBackStack() },
                            onUpdateQuantity = viewModel::updateCartItemQuantity,
                            onClearCart = viewModel::clearCart,
                            onExploreRestaurants = { navigateTopLevel(TazziRoute.Home) },
                        )
                    }

                    composable(TazziRoute.Platform.route) {
                        PlatformReadinessScreen(
                            sessionState = uiState.sessionState,
                            isFirebaseIntegrationActive = uiState.isFirebaseIntegrationActive,
                            modules = uiState.platformModules,
                            onBackClick = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
