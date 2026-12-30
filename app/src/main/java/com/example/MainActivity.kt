package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.SecureSessionStore
import com.example.data.SupabaseAuthClient
import com.example.data.SupabaseRepository
import com.example.model.AuthSession
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SellProductScreen
import com.example.ui.theme.BuySellIndiaTheme
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.MarketplaceViewModel

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val SELL = "sell"
    const val CHATS = "chats"
    const val PROFILE = "profile"
    const val PRODUCT_DETAIL = "product_detail/{productId}"
    const val CHAT_ROOM = "chat_room/{conversationId}"

    fun productDetail(productId: String) = "product_detail/$productId"
    fun chatRoom(conversationId: String) = "chat_room/$conversationId"
}

private val TopLevelTabs = listOf(
    BottomNavTab(Routes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
    BottomNavTab(Routes.SEARCH, R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search, "nav_tab_search"),
    BottomNavTab(Routes.SELL, R.string.nav_sell, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_tab_sell"),
    BottomNavTab(Routes.CHATS, R.string.nav_chat, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_tab_chats"),
    BottomNavTab(Routes.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_profile"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BuySellIndiaTheme {
                AppAuthGate()
            }
        }
    }
}

@Composable
fun AppAuthGate(authViewModel: AuthViewModel = viewModel()) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()

    when {
        authState.isInitializing -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        authState.session == null -> {
            AuthScreen(
                uiState = authState,
                onSignIn = authViewModel::signIn,
                onSignUp = authViewModel::signUp,
                onClearError = authViewModel::clearError,
            )
        }

        else -> {
            val activeSession = authState.session!!
            key(activeSession.userId) {
                AuthenticatedMarketplaceApp(
                    session = activeSession,
                    authClient = authViewModel.authClient,
                    sessionStore = authViewModel.sessionStore,
                    onSignOut = authViewModel::signOut,
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedMarketplaceApp(
    session: AuthSession,
    authClient: SupabaseAuthClient,
    sessionStore: SecureSessionStore,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: MarketplaceViewModel = viewModel(
        key = session.userId,
        factory = viewModelFactory {
            initializer {
                MarketplaceViewModel(
                    repository = SupabaseRepository(authClient, sessionStore, session),
                    initialSession = session,
                )
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    var profileInitialTab by remember { mutableIntStateOf(0) }

    val showTopLevelNav = currentRoute in TopLevelTabs.map { it.route }

    LaunchedEffect(uiState.bannerMessage) {
        val message = uiState.bannerMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearBannerMessage()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val err = uiState.errorMessage
        if (err != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearErrorMessage()
        }
    }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = if (showTopLevelNav) WindowInsets.statusBars else WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        TopLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == Routes.PROFILE) profileInitialTab = 0
                                    navigateToTopLevel(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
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
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        TopLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == Routes.PROFILE) profileInitialTab = 0
                                    navigateToTopLevel(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            uiState = uiState,
                            onCitySelected = viewModel::selectCity,
                            onCategorySelected = viewModel::selectHomeCategory,
                            onSearchBarClick = { navigateToTopLevel(Routes.SEARCH) },
                            onSeeAllClick = { category ->
                                viewModel.openCategoryInSearch(category)
                                navigateToTopLevel(Routes.SEARCH)
                            },
                            onProductClick = { productId ->
                                navController.navigate(Routes.productDetail(productId))
                            },
                            onToggleWishlist = viewModel::toggleWishlist,
                            onSellClick = { navigateToTopLevel(Routes.SELL) },
                            onSavedClick = {
                                profileInitialTab = 1
                                navigateToTopLevel(Routes.PROFILE)
                            },
                            onRefreshClick = { viewModel.refreshAll(initial = false) },
                        )
                    }

                    composable(Routes.SEARCH) {
                        SearchScreen(
                            uiState = uiState,
                            onQueryChange = viewModel::updateSearchQuery,
                            onQuerySubmit = viewModel::submitSearchQuery,
                            onCategorySelect = viewModel::selectSearchCategory,
                            onConditionSelect = viewModel::selectSearchCondition,
                            onSortSelect = viewModel::selectSortOption,
                            onCitySelected = viewModel::selectCity,
                            onRequestNearbyLocation = { viewModel.updateUserLocation(context, enableNearbySort = true) },
                            onNearbyDenied = { viewModel.showMessage("Location permission denied. Use the City filter instead.") },
                            onRadiusSelect = viewModel::selectNearbyRadius,
                            onResetFilters = viewModel::resetSearchFilters,
                            onProductClick = { productId ->
                                navController.navigate(Routes.productDetail(productId))
                            },
                            onToggleWishlist = viewModel::toggleWishlist,
                        )
                    }

                    composable(Routes.SELL) {
                        SellProductScreen(
                            defaultCity = uiState.currentUser.city,
                            defaultPhone = uiState.currentUser.phone,
                            currentLocation = uiState.userLocation,
                            isFetchingLocation = uiState.isFetchingLocation,
                            isSubmitting = uiState.isSubmitting,
                            isUploadingPhoto = uiState.isUploadingPhoto,
                            onRequestLocation = { viewModel.updateUserLocation(context, enableNearbySort = false) },
                            onLocationDenied = { viewModel.showMessage("Location permission denied. Listing will use City & Locality.") },
                            onPublish = { uri, title, price, category, condition, city, locality, loc, brand, warranty, desc, phone, allowCalls, neg, feat ->
                                viewModel.publishListing(
                                    context = context,
                                    selectedImageUri = uri,
                                    title = title,
                                    priceInr = price,
                                    category = category,
                                    condition = condition,
                                    city = city,
                                    locality = locality,
                                    location = loc,
                                    brand = brand,
                                    warrantyInfo = warranty,
                                    description = desc,
                                    sellerPhone = phone,
                                    allowCalls = allowCalls,
                                    negotiable = neg,
                                    featured = feat,
                                    onCreated = { createdId ->
                                        navController.navigate(Routes.productDetail(createdId))
                                    },
                                )
                            },
                        )
                    }

                    composable(Routes.CHATS) {
                        ChatsListScreen(
                            conversations = uiState.conversations,
                            onConversationClick = { convId ->
                                viewModel.openConversationById(convId)
                                navController.navigate(Routes.chatRoom(convId))
                            },
                            onRefresh = viewModel::refreshConversations,
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            uiState = uiState,
                            initialTab = profileInitialTab,
                            onSignOutClick = onSignOut,
                            onUpdateProfile = viewModel::updateProfile,
                            onCitySelected = viewModel::selectCity,
                            onProductClick = { productId ->
                                navController.navigate(Routes.productDetail(productId))
                            },
                            onToggleWishlist = viewModel::toggleWishlist,
                            onToggleSold = viewModel::toggleListingSold,
                            onDeleteListing = viewModel::deleteListing,
                            onRespondOffer = viewModel::respondToOffer,
                            onSellClick = { navigateToTopLevel(Routes.SELL) },
                        )
                    }

                    composable(
                        route = Routes.PRODUCT_DETAIL,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType }),
                    ) { entry ->
                        val productId = entry.arguments?.getString("productId").orEmpty()
                        val product = uiState.products.find { it.id == productId }
                            ?: uiState.myListings.find { it.id == productId }
                        if (product != null) {
                            val similar = remember(uiState.products, product.id) {
                                uiState.products.filter {
                                    it.id != product.id && it.category == product.category
                                }.ifEmpty {
                                    uiState.products.filter { it.id != product.id }.take(4)
                                }
                            }
                            ProductDetailScreen(
                                product = product,
                                isWishlisted = uiState.wishlistIds.contains(product.id),
                                similarProducts = similar,
                                wishlistIds = uiState.wishlistIds,
                                onBack = { navController.popBackStack() },
                                onToggleWishlist = viewModel::toggleWishlist,
                                onProductClick = { id ->
                                    navController.navigate(Routes.productDetail(id))
                                },
                                onChatClick = { item ->
                                    viewModel.startOrOpenChat(item) { convId ->
                                        navController.navigate(Routes.chatRoom(convId))
                                    }
                                },
                                onActionMessage = viewModel::showMessage,
                                onSubmitOffer = { amount, note, type ->
                                    viewModel.submitOffer(product, amount, note, type)
                                },
                            )
                        }
                    }

                    composable(
                        route = Routes.CHAT_ROOM,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType }),
                    ) { entry ->
                        val convId = entry.arguments?.getString("conversationId").orEmpty()
                        val conv = uiState.conversations.find { it.id == convId }
                            ?: uiState.activeConversation?.takeIf { it.id == convId }
                        ChatRoomScreen(
                            conversationId = convId,
                            conversation = conv,
                            messages = uiState.activeMessages,
                            isSending = uiState.isSendingMessage,
                            onBack = { navController.popBackStack() },
                            onRefreshMessages = { viewModel.loadMessages(convId) },
                            onSendMessage = { text -> viewModel.sendChatMessage(convId, text) },
                            onActionMessage = viewModel::showMessage,
                        )
                    }
                }
            }
        }
    }
}
