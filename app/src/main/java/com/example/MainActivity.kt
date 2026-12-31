package com.example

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
import com.example.data.AppPreferencesStore
import com.example.data.SecureSessionStore
import com.example.data.SettingsRepository
import com.example.data.SupabaseAuthClient
import com.example.data.SupabaseRepository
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
            AppAuthGate()
        }
    }
}

@Composable
fun AppAuthGate(authViewModel: AuthViewModel = viewModel()) {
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
                    val activeSession = authState.session!!
                    key(activeSession.userId) {
                        AuthenticatedMarketplaceApp(
                            session = activeSession,
                            initialSettings = authState.appSettings,
                            authClient = authViewModel.authClient,
                            sessionStore = authViewModel.sessionStore,
                            preferencesStore = authViewModel.preferencesStore,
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

@Composable
private fun AuthenticatedMarketplaceApp(
    session: AuthSession,
    initialSettings: UserSettings,
    authClient: SupabaseAuthClient,
    sessionStore: SecureSessionStore,
    preferencesStore: AppPreferencesStore,
    onSignOut: () -> Unit,
    onSessionUpdated: (AuthSession) -> Unit,
    onAccountDeleted: () -> Unit,
    onGlobalLanguageChanged: (AppLanguage) -> Unit,
    onGlobalThemeChanged: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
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
                            onNearbyDenied = { viewModel.showMessage(context.getString(R.string.loc_permission_denied)) },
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
                            defaultAllowCalls = uiState.settings.allowCalls,
                            defaultAllowWhatsapp = uiState.settings.allowWhatsapp,
                            defaultShowPhone = uiState.settings.showPhoneNumber,
                            onRequestLocation = { viewModel.updateUserLocation(context, enableNearbySort = false) },
                            onLocationDenied = { viewModel.showMessage(context.getString(R.string.loc_permission_denied)) },
                            onPublish = { uri, title, price, category, condition, city, locality, loc, brand, warranty, desc, phone, allowCalls, allowWhatsapp, showPhone, neg, feat ->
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
                                    allowWhatsapp = allowWhatsapp,
                                    showPhone = showPhone,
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
                        val productId = entry.arguments?.getString("productId").orEmpty()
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
                                onBlockSeller = { seller ->
                                    viewModel.blockUser(seller.id, seller.name, blockedToast)
                                },
                                onUnblockSeller = { seller ->
                                    viewModel.unblockUser(seller.id, unblockedToast)
                                },
                                onReportClick = {
                                    initialReportCategory = ProblemReportCategory.COMPLAINT
                                    navController.navigate(SettingsRoutes.REPORT_PROBLEM)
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
                            onBack = { navController.popBackStack() },
                            onLoadReports = viewModel::loadProblemReports,
                            onSubmit = { category, description, screenshotUri, onDone ->
                                viewModel.submitProblemReport(
                                    context = context,
                                    category = category,
                                    description = description,
                                    screenshotUri = screenshotUri,
                                    successMessage = submittedMsg,
                                    onSubmitted = onDone,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
