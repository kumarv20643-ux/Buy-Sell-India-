package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AdminRepository
import com.example.data.AppPreferencesStore
import com.example.data.SecureSessionStore
import com.example.data.SettingsRepository
import com.example.data.SupabaseAuthClient
import com.example.data.SupabaseRepository
import com.example.util.NetworkMonitor
import com.example.util.SystemNotificationHelper
import com.example.model.AppLanguage
import com.example.model.AuthSession
import com.example.model.NearbyRadiusOption
import com.example.model.ProblemReportCategory
import com.example.model.SortOption
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.ui.i18n.AppLocaleProvider
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsInboxScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SellProductScreen
import com.example.ui.screens.settings.AboutAppScreen
import com.example.ui.screens.settings.AccountSettingsScreen
import com.example.ui.screens.settings.AppVersionScreen
import com.example.ui.screens.settings.AppearanceSettingsScreen
import com.example.ui.screens.settings.BlockedUsersScreen
import com.example.ui.screens.settings.ContactPreferencesScreen
import com.example.ui.screens.settings.HelpSupportScreen
import com.example.ui.screens.settings.LanguageSettingsScreen
import com.example.ui.screens.settings.LocationSettingsScreen
import com.example.ui.screens.settings.MyActivityScreen
import com.example.ui.screens.settings.NotificationSettingsScreen
import com.example.ui.screens.settings.PrivacySecurityScreen
import com.example.ui.screens.settings.ReportProblemScreen
import com.example.ui.screens.settings.SearchHistoryScreen
import com.example.ui.screens.admin.AdminPanelScreen
import com.example.ui.screens.admin.AdminViewModel
import com.example.ui.screens.monetization.MonetizationHubScreen
import com.example.ui.screens.settings.SettingsMainScreen
import com.example.ui.screens.settings.SettingsRoutes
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
    const val EDIT_LISTING = "edit_listing/{productId}"
    const val CHAT_ROOM = "chat_room/{conversationId}"

    fun productDetail(productId: String) = "product_detail/${Uri.encode(productId)}"
    fun editListing(productId: String) = "edit_listing/${Uri.encode(productId)}"
    fun chatRoom(conversationId: String) = "chat_room/${Uri.encode(conversationId)}"
}

private val TopLevelTabs = listOf(
    BottomNavTab(Routes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
    BottomNavTab(Routes.SEARCH, R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search, "nav_tab_search"),
    BottomNavTab(Routes.SELL, R.string.nav_sell, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_tab_sell"),
    BottomNavTab(Routes.CHATS, R.string.nav_chat, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_tab_chats"),
    BottomNavTab(Routes.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_profile"),
)

class MainActivity : ComponentActivity() {
    private var pendingProductId by mutableStateOf<String?>(null)
    private var pendingOpenNotifications by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SystemNotificationHelper.ensureChannel(applicationContext)
        consumeNotificationIntent(intent)
        setContent {
            AppAuthGate(
                pendingProductId = pendingProductId,
                pendingOpenNotifications = pendingOpenNotifications,
                onDeepLinkHandled = {
                    pendingProductId = null
                    pendingOpenNotifications = false
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNotificationIntent(intent)
    }

    private fun consumeNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val pid = intent.getStringExtra(SystemNotificationHelper.EXTRA_OPEN_PRODUCT_ID)
        if (!pid.isNullOrBlank()) {
            pendingProductId = pid
            intent.removeExtra(SystemNotificationHelper.EXTRA_OPEN_PRODUCT_ID)
        } else if (intent.getBooleanExtra(SystemNotificationHelper.EXTRA_OPEN_NOTIFICATIONS, false)) {
            pendingOpenNotifications = true
            intent.removeExtra(SystemNotificationHelper.EXTRA_OPEN_NOTIFICATIONS)
        }
    }
}

@Composable
fun AppAuthGate(
    pendingProductId: String? = null,
    pendingOpenNotifications: Boolean = false,
    onDeepLinkHandled: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(),
) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val darkTheme = when (authState.appSettings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    AppLocaleProvider(language = authState.appSettings.language) {
        BuySellIndiaTheme(darkTheme = darkTheme) {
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
                        selectedLanguage = authState.appSettings.language,
                        onLanguageSelected = authViewModel::setLanguage,
                    )
                }

                else -> {
                    val activeSession = authState.session
                    if (activeSession != null) {
                        key(activeSession.userId) {
                            AuthenticatedMarketplaceApp(
                                session = activeSession,
                                initialSettings = authState.appSettings,
                                authClient = authViewModel.authClient,
                                sessionStore = authViewModel.sessionStore,
                                preferencesStore = authViewModel.preferencesStore,
                                pendingProductId = pendingProductId,
                                pendingOpenNotifications = pendingOpenNotifications,
                                onDeepLinkHandled = onDeepLinkHandled,
                                onSignOut = authViewModel::signOut,
                                onSessionUpdated = authViewModel::updateSessionLocally,
                                onAccountDeleted = authViewModel::clearSessionAfterAccountDeletion,
                                onGlobalLanguageChanged = authViewModel::setLanguage,
                                onGlobalThemeChanged = authViewModel::setThemeMode,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMarketplaceApp(
    session: AuthSession,
    initialSettings: UserSettings,
    authClient: SupabaseAuthClient,
    sessionStore: SecureSessionStore,
    preferencesStore: AppPreferencesStore,
    pendingProductId: String?,
    pendingOpenNotifications: Boolean,
    onDeepLinkHandled: () -> Unit,
    onSignOut: () -> Unit,
    onSessionUpdated: (AuthSession) -> Unit,
    onAccountDeleted: () -> Unit,
    onGlobalLanguageChanged: (AppLanguage) -> Unit,
    onGlobalThemeChanged: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val viewModel: MarketplaceViewModel = viewModel(
        key = session.userId,
        factory = viewModelFactory {
            initializer {
                val repo = SupabaseRepository(authClient, sessionStore, session)
                MarketplaceViewModel(
                    repository = repo,
                    settingsRepository = SettingsRepository(repo),
                    preferencesStore = preferencesStore,
                    authClient = authClient,
                    initialSession = session,
                    initialSettings = initialSettings,
                    onSessionUpdated = onSessionUpdated,
                    onAccountDeleted = onAccountDeleted,
                    onNewNotificationAlert = { notif ->
                        SystemNotificationHelper.showNewProductNotification(appContext, notif)
                    },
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
    var initialReportCategory by remember { mutableStateOf(ProblemReportCategory.APP_BUG) }
    var reportListingId by remember { mutableStateOf<String?>(null) }

    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()
    DisposableEffect(networkMonitor) {
        networkMonitor.start()
        onDispose { networkMonitor.stop() }
    }
    LaunchedEffect(isOnline) {
        viewModel.setOnlineStatus(isOnline)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, isOnline) {
        if (!isOnline) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(20_000L)
                viewModel.pollNotifications()
            }
        }
    }

    LaunchedEffect(pendingProductId, pendingOpenNotifications) {
        if (!pendingProductId.isNullOrBlank()) {
            viewModel.markAllNotificationsRead()
            navController.navigate(Routes.productDetail(pendingProductId))
            onDeepLinkHandled()
        } else if (pendingOpenNotifications) {
            navController.navigate(SettingsRoutes.NOTIFICATIONS)
            onDeepLinkHandled()
        }
    }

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
                            onNotificationsClick = {
                                navController.navigate(SettingsRoutes.NOTIFICATIONS)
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
                            onNearbyDenied = { viewModel.showMessage(context.getString(R.string.loc_permission_denied)) },
                            onRadiusSelect = viewModel::selectNearbyRadius,
                            onResetFilters = viewModel::resetSearchFilters,
                            onProductClick = { productId ->
                                navController.navigate(Routes.productDetail(productId))
                            },
                            onToggleWishlist = viewModel::toggleWishlist,
                            onSubcategorySelect = viewModel::selectSearchSubcategory,
                        )
                    }

                    composable(Routes.SELL) {
                        SellProductScreen(
                            defaultSellerName = uiState.currentUser.name,
                            defaultCity = uiState.currentUser.city,
                            defaultPhone = uiState.currentUser.phone,
                            defaultState = uiState.settings.locationState,
                            defaultDistrict = uiState.settings.locationDistrict,
                            defaultVillage = uiState.settings.locationCityVillage,
                            language = uiState.settings.language,
                            dynamicSubcategories = uiState.dynamicSubcategories,
                            currentLocation = uiState.userLocation,
                            isFetchingLocation = uiState.isFetchingLocation,
                            isSubmitting = uiState.isSubmitting,
                            isUploadingPhoto = uiState.isUploadingPhoto,
                            defaultAllowCalls = uiState.settings.allowCalls,
                            defaultAllowWhatsapp = uiState.settings.allowWhatsapp,
                            defaultShowPhone = uiState.settings.showPhoneNumber,
                            onRequestLocation = { viewModel.updateUserLocation(context, enableNearbySort = false) },
                            onLocationDenied = { viewModel.showMessage(context.getString(R.string.loc_permission_denied)) },
                            onSubmitListing = { uri, title, price, category, subId, condition, city, locality, stateName, district, village, pin, address, loc, brand, model, warranty, desc, sellerName, phone, allowCalls, allowWhatsapp, showPhone, neg ->
                                viewModel.publishListing(
                                    context = context,
                                    selectedImageUri = uri,
                                    title = title,
                                    priceInr = price,
                                    category = category,
                                    subcategoryId = subId,
                                    condition = condition,
                                    city = city,
                                    locality = locality,
                                    state = stateName,
                                    district = district,
                                    village = village,
                                    pinCode = pin,
                                    fullAddress = address,
                                    location = loc,
                                    brand = brand,
                                    model = model,
                                    warrantyInfo = warranty,
                                    description = desc,
                                    sellerName = sellerName,
                                    sellerPhone = phone,
                                    allowCalls = allowCalls,
                                    allowWhatsapp = allowWhatsapp,
                                    showPhone = showPhone,
                                    negotiable = neg,
                                    featured = false,
                                    onCreated = { createdId ->
                                        navController.navigate(Routes.productDetail(createdId))
                                    },
                                )
                            },
                        )
                    }

                    composable(
                        route = Routes.EDIT_LISTING,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType }),
                    ) { entry ->
                        val productId = Uri.decode(entry.arguments?.getString("productId").orEmpty())
                        val editing = uiState.ownerListings.find { it.id == productId }
                            ?: uiState.products.find { it.id == productId && it.isOwnerListing }
                        if (editing != null) {
                            SellProductScreen(
                                defaultSellerName = editing.seller.name,
                                defaultCity = editing.city,
                                defaultPhone = editing.seller.phone.orEmpty(),
                                defaultState = editing.state,
                                defaultDistrict = editing.district,
                                defaultVillage = editing.village,
                                language = uiState.settings.language,
                                dynamicSubcategories = uiState.dynamicSubcategories,
                                currentLocation = uiState.userLocation,
                                isFetchingLocation = uiState.isFetchingLocation,
                                isSubmitting = uiState.isSubmitting,
                                isUploadingPhoto = uiState.isUploadingPhoto,
                                defaultAllowCalls = editing.seller.allowCalls,
                                defaultAllowWhatsapp = editing.seller.allowWhatsapp,
                                defaultShowPhone = editing.seller.showPhone,
                                editingProduct = editing,
                                onCancelEdit = { navController.popBackStack() },
                                onRequestLocation = { viewModel.updateUserLocation(context, enableNearbySort = false) },
                                onLocationDenied = { viewModel.showMessage(context.getString(R.string.loc_permission_denied)) },
                                onSubmitListing = { uri, title, price, category, subId, condition, city, locality, stateName, district, village, pin, address, loc, brand, model, warranty, desc, sellerName, phone, allowCalls, allowWhatsapp, showPhone, neg ->
                                    viewModel.updateExistingListing(
                                        context = context,
                                        listingId = editing.id,
                                        selectedImageUri = uri,
                                        existingImageUrl = editing.imageUrl,
                                        title = title,
                                        priceInr = price,
                                        category = category,
                                        subcategoryId = subId,
                                        condition = condition,
                                        city = city,
                                        locality = locality,
                                        state = stateName,
                                        district = district,
                                        village = village,
                                        pinCode = pin,
                                        fullAddress = address,
                                        location = loc,
                                        brand = brand,
                                        model = model,
                                        warrantyInfo = warranty,
                                        description = desc,
                                        sellerName = sellerName,
                                        sellerPhone = phone,
                                        allowCalls = allowCalls,
                                        allowWhatsapp = allowWhatsapp,
                                        showPhone = showPhone,
                                        negotiable = neg,
                                        onUpdated = { navController.popBackStack() },
                                    )
                                },
                            )
                        }
                    }

                    composable(Routes.CHATS) {
                        ChatsListScreen(
                            conversations = uiState.conversations,
                            blockedUserIds = uiState.blockedUserIds,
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
                            onUpdateProfile = { name, phone, city, onDone ->
                                viewModel.updateProfile(
                                    displayName = name,
                                    phone = phone,
                                    city = city,
                                    onDone = onDone,
                                )
                            },
                            onCitySelected = viewModel::selectCity,
                            onProductClick = { productId ->
                                navController.navigate(Routes.productDetail(productId))
                            },
                            onToggleWishlist = viewModel::toggleWishlist,
                            onToggleSold = viewModel::toggleListingSold,
                            onSetListingStatus = viewModel::setListingStatus,
                            onEditListing = { id -> navController.navigate(Routes.editListing(id)) },
                            onDeleteListing = viewModel::deleteListing,
                            onRespondOffer = viewModel::respondToOffer,
                            onSellClick = { navigateToTopLevel(Routes.SELL) },
                            onOpenSettings = { navController.navigate(SettingsRoutes.MAIN) },
                        )
                    }

                    composable(
                        route = Routes.PRODUCT_DETAIL,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType }),
                    ) { entry ->
                        val productId = Uri.decode(entry.arguments?.getString("productId").orEmpty())
                        LaunchedEffect(productId) {
                            viewModel.recordProductViewed(productId)
                        }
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
                            val blockedToast = stringResource(R.string.blocked_blocked_toast)
                            val unblockedToast = stringResource(R.string.blocked_unblocked_toast)
                            ProductDetailScreen(
                                product = product,
                                isWishlisted = uiState.wishlistIds.contains(product.id),
                                similarProducts = similar,
                                wishlistIds = uiState.wishlistIds,
                                isSellerBlocked = uiState.isUserBlocked(product.seller.id),
                                language = uiState.settings.language,
                                dynamicSubcategories = uiState.dynamicSubcategories,
                                onBack = { navController.popBackStack() },
                                onToggleWishlist = viewModel::toggleWishlist,
                                onProductClick = { id ->
                                    navController.navigate(Routes.productDetail(id))
                                },
                                onEditClick = { id ->
                                    navController.navigate(Routes.editListing(id))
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
                                onBlockSeller = { seller ->
                                    viewModel.blockUser(seller.id, seller.name, blockedToast)
                                },
                                onUnblockSeller = { seller ->
                                    viewModel.unblockUser(seller.id, unblockedToast)
                                },
                                onReportClick = {
                                    initialReportCategory = ProblemReportCategory.COMPLAINT
                                    reportListingId = product.id
                                    navController.navigate(SettingsRoutes.REPORT_PROBLEM)
                                },
                            )
                        }
                    }

                    composable(
                        route = Routes.CHAT_ROOM,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType }),
                    ) { entry ->
                        val convId = Uri.decode(entry.arguments?.getString("conversationId").orEmpty())
                        val conv = uiState.conversations.find { it.id == convId }
                            ?: uiState.activeConversation?.takeIf { it.id == convId }
                        val blockedToast = stringResource(R.string.blocked_blocked_toast)
                        val unblockedToast = stringResource(R.string.blocked_unblocked_toast)
                        ChatRoomScreen(
                            conversationId = convId,
                            conversation = conv,
                            messages = uiState.activeMessages,
                            isSending = uiState.isSendingMessage,
                            isBlocked = conv != null && uiState.isUserBlocked(conv.counterpartId),
                            onBack = { navController.popBackStack() },
                            onRefreshMessages = { viewModel.loadMessages(convId) },
                            onSendMessage = { text -> viewModel.sendChatMessage(convId, text) },
                            onActionMessage = viewModel::showMessage,
                            onBlockUser = {
                                if (conv != null) {
                                    viewModel.blockUser(conv.counterpartId, conv.counterpartName, blockedToast)
                                }
                            },
                            onUnblockUser = {
                                if (conv != null) {
                                    viewModel.unblockUser(conv.counterpartId, unblockedToast)
                                }
                            },
                        )
                    }

                    // ==================== 15-SECTION SETTINGS ROUTES ====================

                    composable(SettingsRoutes.MAIN) {
                        SettingsMainScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onNavigate = { route -> navController.navigate(route) },
                            onConfirmLogout = onSignOut,
                        )
                    }

                    composable(SettingsRoutes.ACCOUNT) {
                        val photoUpdated = stringResource(R.string.account_photo_updated)
                        val pwdUpdated = stringResource(R.string.account_password_updated)
                        AccountSettingsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onUploadAvatar = { uri ->
                                viewModel.uploadProfilePhoto(context, uri, photoUpdated)
                            },
                            onSaveProfile = { name, phone, city ->
                                viewModel.updateProfile(displayName = name, phone = phone, city = city)
                            },
                            onChangePassword = { currentPwd, newPwd, onSuccess ->
                                viewModel.changePassword(currentPwd, newPwd, pwdUpdated, onSuccess)
                            },
                            onDeleteAccount = viewModel::deleteAccountPermanently,
                        )
                    }

                    composable(SettingsRoutes.LANGUAGE) {
                        val savedToast = stringResource(R.string.lang_saved)
                        LanguageSettingsScreen(
                            selectedLanguage = uiState.settings.language,
                            onBack = { navController.popBackStack() },
                            onSelectLanguage = { lang ->
                                viewModel.setLanguage(lang, savedToast)
                                onGlobalLanguageChanged(lang)
                            },
                        )
                    }

                    composable(SettingsRoutes.APPEARANCE) {
                        val savedToast = stringResource(R.string.theme_saved)
                        AppearanceSettingsScreen(
                            selectedTheme = uiState.settings.themeMode,
                            onBack = { navController.popBackStack() },
                            onSelectTheme = { mode ->
                                viewModel.setThemeMode(mode, savedToast)
                                onGlobalThemeChanged(mode)
                            },
                        )
                    }

                    composable(SettingsRoutes.NOTIFICATIONS) {
                        NotificationsInboxScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onOpenPreferences = { navController.navigate(SettingsRoutes.NOTIFICATION_PREFS) },
                            onProductClick = { productId ->
                                navController.navigate(Routes.productDetail(productId))
                            },
                            onMarkAllRead = viewModel::markAllNotificationsRead,
                            onRefresh = viewModel::pollNotifications,
                            onEnableNotifications = {
                                viewModel.updateNotificationSettings { it.copy(notificationsEnabled = true, notifProductUpdates = true) }
                            },
                        )
                    }

                    composable(SettingsRoutes.NOTIFICATION_PREFS) {
                        NotificationSettingsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onUpdateSettings = viewModel::updateNotificationSettings,
                            onShowMessage = viewModel::showMessage,
                        )
                    }

                    composable(SettingsRoutes.LOCATION) {
                        val savedToast = stringResource(R.string.loc_saved_toast)
                        LocationSettingsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onAllowAndDetectGps = { apply10Km ->
                                viewModel.updateUserLocation(context, enableNearbySort = true, apply10Km = apply10Km)
                            },
                            onDisableGps = viewModel::disableGpsUsage,
                            onSaveLocation = { stateName, district, cityVillage, radiusKm ->
                                viewModel.saveLocationSettings(stateName, district, cityVillage, radiusKm) {
                                    viewModel.showMessage(savedToast)
                                }
                            },
                            onFind10KmNow = {
                                viewModel.selectNearbyRadius(NearbyRadiusOption.KM_10)
                                viewModel.selectSortOption(SortOption.NEAREST)
                                navigateToTopLevel(Routes.SEARCH)
                            },
                        )
                    }

                    composable(SettingsRoutes.PRIVACY) {
                        val pwdUpdated = stringResource(R.string.account_password_updated)
                        PrivacySecurityScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onTogglePhoneVisibility = { show ->
                                viewModel.updateNotificationSettings { it.copy(showPhoneNumber = show) }
                            },
                            onChangePassword = { currentPwd, newPwd, onSuccess ->
                                viewModel.changePassword(currentPwd, newPwd, pwdUpdated, onSuccess)
                            },
                            onOpenBlockedUsers = { navController.navigate(SettingsRoutes.BLOCKED_USERS) },
                            onOpenContactPrefs = { navController.navigate(SettingsRoutes.CONTACT_PREFS) },
                            onConfirmLogout = onSignOut,
                        )
                    }

                    composable(SettingsRoutes.HELP) {
                        HelpSupportScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onOpenReportProblem = { cat ->
                                initialReportCategory = cat
                                reportListingId = null
                                navController.navigate(SettingsRoutes.REPORT_PROBLEM)
                            },
                        )
                    }

                    composable(SettingsRoutes.ABOUT) {
                        AboutAppScreen(
                            onBack = { navController.popBackStack() },
                            onShowMessage = viewModel::showMessage,
                        )
                    }

                    composable(SettingsRoutes.ACTIVITY) {
                        MyActivityScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onProductClick = { productId ->
                                navController.navigate(Routes.productDetail(productId))
                            },
                            onSetListingStatus = viewModel::setListingStatus,
                            onDeleteListing = viewModel::deleteListing,
                            onToggleWishlist = viewModel::toggleWishlist,
                            onEditListing = { id -> navController.navigate(Routes.editListing(id)) },
                        )
                    }

                    composable(SettingsRoutes.VERSION) {
                        AppVersionScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onCheckUpdates = viewModel::checkForAppUpdates,
                        )
                    }

                    composable(SettingsRoutes.SEARCH_HISTORY) {
                        val clearedMsg = stringResource(R.string.history_cleared)
                        SearchHistoryScreen(
                            recentSearches = uiState.recentSearches,
                            onBack = { navController.popBackStack() },
                            onSearchQueryTap = { query ->
                                viewModel.submitSearchQuery(query)
                                navigateToTopLevel(Routes.SEARCH)
                            },
                            onDeleteItem = viewModel::deleteSearchHistoryItem,
                            onClearAll = {
                                viewModel.clearAllSearchHistory {
                                    viewModel.showMessage(clearedMsg)
                                }
                            },
                        )
                    }

                    composable(SettingsRoutes.BLOCKED_USERS) {
                        val unblockedMsg = stringResource(R.string.blocked_unblocked_toast)
                        BlockedUsersScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onUnblock = { userId ->
                                viewModel.unblockUser(userId, unblockedMsg)
                            },
                        )
                    }

                    composable(SettingsRoutes.CONTACT_PREFS) {
                        val savedMsg = stringResource(R.string.contact_saved_toast)
                        ContactPreferencesScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSave = { allowCalls, allowWhatsapp, showPhone, preferred ->
                                viewModel.saveContactPreferences(
                                    allowCalls = allowCalls,
                                    allowWhatsapp = allowWhatsapp,
                                    showPhoneNumber = showPhone,
                                    preferredContact = preferred,
                                    toast = savedMsg,
                                )
                            },
                        )
                    }

                    composable(SettingsRoutes.REPORT_PROBLEM) {
                        val submittedMsg = stringResource(R.string.report_submitted)
                        ReportProblemScreen(
                            uiState = uiState,
                            initialCategory = initialReportCategory,
                            listingId = reportListingId,
                            onBack = {
                                reportListingId = null
                                navController.popBackStack()
                            },
                            onLoadReports = viewModel::loadProblemReports,
                            onSubmit = { category, description, screenshotUri, onDone ->
                                viewModel.submitProblemReport(
                                    context = context,
                                    category = category,
                                    description = description,
                                    screenshotUri = screenshotUri,
                                    successMessage = submittedMsg,
                                    listingId = reportListingId,
                                    onSubmitted = {
                                        reportListingId = null
                                        onDone()
                                    },
                                )
                            },
                        )
                    }

                    composable(SettingsRoutes.MONETIZATION) {
                        val savedToast = stringResource(R.string.monetize_request_saved)
                        MonetizationHubScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onLoadData = viewModel::loadMonetizationData,
                            onRequestFeatured = { listingId, plan ->
                                viewModel.requestFeaturedPlan(listingId, plan, savedToast)
                            },
                            onRequestMembership = { plan ->
                                viewModel.requestMembershipPlan(plan, savedToast)
                            },
                            onSubmitVerification = { biz, note, onDone ->
                                viewModel.submitVerification(biz, note, savedToast, onDone)
                            },
                            onSubmitLocalAd = { biz, headline, desc, city, phone, url, placement, onDone ->
                                viewModel.submitLocalAd(
                                    businessName = biz,
                                    headline = headline,
                                    description = desc,
                                    city = city,
                                    phone = phone,
                                    targetUrl = url,
                                    placement = placement,
                                    successMsg = savedToast,
                                    onDone = onDone,
                                )
                            },
                        )
                    }

                    if (uiState.currentUser.isAdmin) {
                        composable(SettingsRoutes.ADMIN_PANEL) {
                            val adminVm: AdminViewModel = viewModel(
                                key = "admin_${session.userId}",
                                factory = viewModelFactory {
                                    initializer {
                                        AdminViewModel(
                                            adminRepository = AdminRepository(viewModel.mainRepository),
                                            isAdmin = uiState.currentUser.isAdmin,
                                            onGlobalDataChanged = { viewModel.refreshAll(initial = false) },
                                        )
                                    }
                                },
                            )
                            AdminPanelScreen(
                                adminViewModel = adminVm,
                                marketplaceUiState = uiState,
                                onBack = { navController.popBackStack() },
                                onShowMessage = viewModel::showMessage,
                            )
                        }
                    }
                }
            }
        }
    }
}
