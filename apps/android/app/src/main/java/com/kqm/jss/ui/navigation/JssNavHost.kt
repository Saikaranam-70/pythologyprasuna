package com.kqm.jss.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kqm.jss.NotificationDeepLink
import com.kqm.jss.data.local.AppThemeMode
import com.kqm.jss.ui.screens.auth.*
import com.kqm.jss.ui.screens.catalog.*
import com.kqm.jss.ui.screens.library.*
import com.kqm.jss.ui.screens.reader.BookReaderScreen
import com.kqm.jss.ui.viewmodel.AuthViewModel
import com.kqm.jss.ui.viewmodel.CatalogViewModel
import com.kqm.jss.ui.viewmodel.NotificationsViewModel
import com.kqm.jss.ui.viewmodel.ReaderViewModel

@Composable
fun JssNavHost(
    isOnboarded: Boolean,
    themeMode: AppThemeMode,
    pendingDeepLink: NotificationDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {},
    onToggleTheme: (AppThemeMode) -> Unit,
    onRouteChanged: (String) -> Unit
) {
    val navController = rememberNavController()
    val authVm: AuthViewModel = hiltViewModel()
    val catalogVm: CatalogViewModel = hiltViewModel()
    val readerVm: ReaderViewModel = hiltViewModel()
    val notificationsVm: NotificationsViewModel = hiltViewModel()

    val authState by authVm.uiState.collectAsState()
    val catalogState by catalogVm.state.collectAsState()
    val notificationsState by notificationsVm.state.collectAsState()
    val libraryBooks by readerVm.libraryBooks.collectAsState()
    val allBookmarks by readerVm.allBookmarks.collectAsState()
    val readerSettings by readerVm.readerSettings.collectAsState()
    val readerState by readerVm.readerState.collectAsState()

    val permissionPromptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        notificationsVm.refreshPermissionState()
    }
    var askedNotificationPermissionThisSession by remember { mutableStateOf(false) }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "splash"

    LaunchedEffect(currentRoute) {
        onRouteChanged(currentRoute)
        if (
            !askedNotificationPermissionThisSession &&
            currentRoute in setOf("onboarding", "login", "home") &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationsState.hasSystemPermission
        ) {
            askedNotificationPermissionThisSession = true
            permissionPromptLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(authState.otpSent) {
        if (authState.otpSent && currentRoute == "login") {
            navController.navigate("otp")
        }
    }

    LaunchedEffect(authState.deviceConflict) {
        if (authState.deviceConflict && currentRoute != "device_verification") {
            navController.navigate("device_verification")
        }
    }

    LaunchedEffect(authState.isAuthenticated, authState.needsProfileCompletion) {
        if (authState.isAuthenticated) {
            if (catalogState.allBooks.isEmpty() && !catalogState.isLoading) {
                catalogVm.refreshCatalog()
            }
            readerVm.syncLibrary()
            notificationsVm.refreshNotifications(force = false, emitSystemPopup = true)
            if (
                !askedNotificationPermissionThisSession &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !notificationsState.hasSystemPermission &&
                !authState.needsProfileCompletion
            ) {
                askedNotificationPermissionThisSession = true
                permissionPromptLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (currentRoute == "otp" || currentRoute == "login" || currentRoute == "device_verification") {
                val dest = if (authState.needsProfileCompletion) "complete_profile" else "home"
                navController.navigate(dest) {
                    popUpTo(0) { inclusive = true }
                }
            } else if (currentRoute == "complete_profile" && !authState.needsProfileCompletion) {
                navController.navigate("home") {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    LaunchedEffect(pendingDeepLink, authState.isAuthenticated) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        if (!authState.isAuthenticated) return@LaunchedEffect
        link.notificationId?.let { notificationsVm.markRead(it) }
        if (link.route == "book_details" && !link.bookSlug.isNullOrBlank()) {
            catalogVm.selectBookBySlug(link.bookSlug)
            navController.navigate("book_details") { launchSingleTop = true }
        } else if (link.route in setOf("home", "explore", "library", "wishlist", "profile", "notifications", "devices")) {
            navController.navigate(link.route) { launchSingleTop = true }
        } else {
            navController.navigate("notifications") { launchSingleTop = true }
        }
        onConsumeDeepLink()
    }

    val bottomTabs = listOf(
        Triple("home", "Home", Icons.Default.Home),
        Triple("explore", "Explore", Icons.Default.Explore),
        Triple("library", "Library", Icons.Default.LibraryBooks),
        Triple("wishlist", "Wishlist", Icons.Default.Favorite),
        Triple("profile", "Profile", Icons.Default.Person)
    )
    val showBottomBar = currentRoute in bottomTabs.map { it.first }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { (route, label, icon) ->
                            val isSelected = currentRoute == route
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    navController.navigate(route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = { Icon(icon, contentDescription = label) },
                                label = {
                                    Text(
                                        label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "splash",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("splash") {
                SplashScreen {
                    val dest = when {
                        authState.isAuthenticated && authState.needsProfileCompletion -> "complete_profile"
                        authState.isAuthenticated -> "home"
                        isOnboarded -> "login"
                        else -> "onboarding"
                    }
                    navController.navigate(dest) { popUpTo("splash") { inclusive = true } }
                }
            }
            composable("onboarding") {
                OnboardingScreen {
                    authVm.markOnboarded()
                    navController.navigate("login") { popUpTo("onboarding") { inclusive = true } }
                }
            }
            composable("login") {
                EmailLoginScreen(authState, authVm::onEmailChange, authVm::requestOtp)
            }
            composable("otp") {
                OtpVerificationScreen(
                    state = authState,
                    onOtpChange = authVm::onOtpChange,
                    onVerify = authVm::verifyOtpAndBindDevice,
                    onResend = authVm::requestOtp,
                    onBack = {
                        authVm.resetOtpStep()
                        navController.popBackStack()
                    }
                )
            }
            composable("complete_profile") {
                CompleteProfileScreen(
                    state = authState,
                    onSubmit = authVm::submitProfileCompletion
                )
            }
            composable("device_verification") {
                DeviceVerificationScreen(
                    state = authState,
                    onSubmitReplacement = authVm::submitDeviceReplacement,
                    onBackToLogin = { navController.navigate("login") }
                )
            }
            composable("home") {
                HomeScreen(
                    catalog = catalogState,
                    library = libraryBooks,
                    onOpenSearch = { navController.navigate("search") },
                    onOpenBook = { slug ->
                        catalogVm.selectBookBySlug(slug)
                        navController.navigate("book_details")
                    },
                    onOpenReader = { book ->
                        readerVm.openBook(book)
                        navController.navigate("reader")
                    },
                    onOpenCategories = { navController.navigate("categories") },
                    onToggleWishlist = catalogVm::toggleWishlist,
                    onOpenNotifications = { navController.navigate("notifications") },
                    unreadNotificationCount = notificationsState.unreadCount,
                    onSelectCategory = { slug ->
                        catalogVm.search("", slug)
                        navController.navigate("search")
                    }
                )
            }
            composable("explore") {
                ExploreScreen(
                    catalog = catalogState,
                    onOpenBook = { slug ->
                        catalogVm.selectBookBySlug(slug)
                        navController.navigate("book_details")
                    },
                    onToggleWishlist = catalogVm::toggleWishlist
                )
            }
            composable("search") {
                SearchScreen(
                    catalog = catalogState,
                    onSearch = { catalogVm.search(it) },
                    onOpenBook = { slug ->
                        catalogVm.selectBookBySlug(slug)
                        navController.navigate("book_details")
                    }
                )
            }
            composable("categories") {
                CategoriesScreen(catalogState) { slug ->
                    catalogVm.search("", slug)
                    navController.navigate("search")
                }
            }
            composable("book_details") {
                val selected = catalogState.selectedBook
                val ownedBook = selected?.let { sb -> libraryBooks.find { it.bookId == sb.id } }
                BookDetailsScreen(
                    book = selected,
                    ownedLibraryBook = ownedBook,
                    wishlisted = selected?.id in catalogState.wishlistBookIds,
                    catalogState = catalogState,
                    authEmail = authState.email,
                    onToggleWishlist = catalogVm::toggleWishlist,
                    onRefreshLibrary = {
                        readerVm.syncLibrary()
                        catalogVm.refreshCatalog()
                    },
                    onReadNow = { libBook ->
                        readerVm.openBook(libBook)
                        navController.navigate("reader")
                    },
                    onSubmitReview = catalogVm::submitBookReview
                )
            }
            composable("library") {
                MyLibraryScreen(
                    books = libraryBooks,
                    onRefresh = readerVm::syncLibrary,
                    onOpenReader = { book ->
                        readerVm.openBook(book)
                        navController.navigate("reader")
                    }
                )
            }
            composable("wishlist") {
                WishlistScreen(
                    catalog = catalogState,
                    onOpenBook = { slug ->
                        catalogVm.selectBookBySlug(slug)
                        navController.navigate("book_details")
                    },
                    onToggleWishlist = catalogVm::toggleWishlist,
                    onExploreBooks = {
                        navController.navigate("explore") {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable("reader") {
                val bookBookmarks by readerVm.observeBookmarksForCurrentBook(readerState.bookId).collectAsState(initial = emptyList())
                val bookNotes by readerVm.observeNotesForCurrentBook(readerState.bookId).collectAsState(initial = emptyList())
                BookReaderScreen(
                    state = readerState,
                    settings = readerSettings,
                    bookmarks = bookBookmarks,
                    notes = bookNotes,
                    onBack = {
                        readerVm.syncLibrary()
                        navController.popBackStack()
                    },
                    onPageChanged = readerVm::setPage,
                    onUpdateSettings = readerVm::updateSettings,
                    onToggleFullscreen = readerVm::toggleFullScreen,
                    onAddBookmark = readerVm::bookmarkCurrentPage,
                    onAddNote = readerVm::saveNoteOnCurrentPage
                )
            }
            composable("bookmarks") {
                BookmarksScreen(allBookmarks, onBack = { navController.popBackStack() })
            }
            composable("history") {
                ReadingHistoryScreen(
                    books = libraryBooks,
                    onOpenReader = { book ->
                        readerVm.openBook(book)
                        navController.navigate("reader")
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("notifications") {
                NotificationsScreen(
                    state = notificationsState,
                    onRefresh = { notificationsVm.refreshNotifications(force = true, emitSystemPopup = false) },
                    onSelectFilter = notificationsVm::selectFilter,
                    onMarkRead = notificationsVm::markRead,
                    onMarkAllRead = notificationsVm::markAllRead,
                    onOpenTarget = { item ->
                        if (item.actionRoute == "book_details" && !item.bookSlug.isNullOrBlank()) {
                            catalogVm.selectBookBySlug(item.bookSlug)
                            navController.navigate("book_details")
                        } else if (item.actionRoute in setOf("explore", "library", "devices")) {
                            navController.navigate(item.actionRoute!!)
                        }
                    },
                    onUpdatePreferences = notificationsVm::updatePreferences,
                    onPermissionResult = notificationsVm::refreshPermissionState,
                    onSendTestNotification = notificationsVm::sendTestNotification,
                    onDismissBanner = notificationsVm::clearBanner,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("profile") {
                ProfileScreen(
                    authState = authState,
                    booksCount = libraryBooks.size,
                    bookmarksCount = allBookmarks.size,
                    unreadNotificationCount = notificationsState.unreadCount,
                    themeMode = themeMode,
                    onToggleTheme = onToggleTheme,
                    onNavigate = { route -> navController.navigate(route) },
                    onLogout = {
                        notificationsVm.resetOnLogout()
                        authVm.logout()
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    }
                )
            }
            composable("devices") {
                DeviceManagementScreen(authState, authVm::loadDeviceHistory, onBack = { navController.popBackStack() })
            }
            composable("support") {
                SupportScreen(onBack = { navController.popBackStack() })
            }
            composable("about_publisher") {
                AboutPublisherScreen(onBack = { navController.popBackStack() })
            }
            composable("privacy_policy") {
                LegalDocumentScreen(
                    title = "Privacy Policy",
                    subtitle = "Effective for JSS Mobile Application & Knowledge of Quantum Medicine (pathologyprasunna.com)",
                    sections = listOf(
                        "1. Data We Collect" to "We collect your verified email or phone identifier for OTP login, installation device identifiers for 1-active-device licensing, and reading progress, bookmarks, and notes synced to your account.",
                        "2. Security & Encryption" to "Authentication tokens and offline access keys are stored inside encrypted Android Keystore storage. Reader screens enforce FLAG_SECURE content protection over HTTPS/TLS.",
                        "3. Payments & Third-Party Processing" to "Card, UPI, and banking credentials are processed securely via authorized payment providers and are never stored on Knowledge of Quantum Medicine servers.",
                        "4. Data Deletion & Contact" to "You may submit a permanent account and data deletion request directly in-app or write to support@pathologyprasunna.com."
                    ),
                    onBack = { navController.popBackStack() }
                )
            }
            composable("terms") {
                LegalDocumentScreen(
                    title = "Terms & Conditions",
                    subtitle = "Governing Knowledge of Quantum Medicine & JSS Mobile Editions",
                    sections = listOf(
                        "1. Educational Study License" to "All textbooks and learning resources authored by Dr. Siva Kumar are licensed strictly for personal, non-commercial educational study by the verified account holder.",
                        "2. One Active Device Policy" to "Each JSS account supports one active mobile device at a time. Switching phones requires submitting a Device Replacement Request for administrator approval.",
                        "3. Content Protection & Intellectual Property" to "Unauthorized sharing, scraping, redistribution, or commercial reproduction of encrypted JSS editions is prohibited.",
                        "4. Educational Reference Disclaimer" to "Medical educational publications are intended for academic study and do not substitute clinical judgment or patient-specific diagnosis."
                    ),
                    onBack = { navController.popBackStack() }
                )
            }
            composable("refund_policy") {
                LegalDocumentScreen(
                    title = "Refund Policy",
                    subtitle = "Digital Content Entitlements & Billing Resolution",
                    sections = listOf(
                        "1. Digital Access Policy" to "Digital books unlock immediately in My Library upon payment confirmation and are generally non-refundable once accessed.",
                        "2. Duplicate or Failed Captures" to "If a duplicate debit occurred or entitlement did not activate after payment, email support@pathologyprasunna.com with your order ID within 7 days.",
                        "3. Entitlement Revocation" to "When an approved refund is processed, access to the corresponding book entitlement is automatically revoked."
                    ),
                    onBack = { navController.popBackStack() }
                )
            }
            composable("account_deletion") {
                AccountDeletionScreen(
                    authState = authState,
                    onSubmitDeletion = authVm::submitAccountDeletionRequest,
                    onLogout = {
                        authVm.logout()
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("settings") {
                SettingsScreen(
                    themeMode = themeMode,
                    readerSettings = readerSettings,
                    onToggleTheme = onToggleTheme,
                    onUpdateReader = readerVm::updateSettings,
                    onOpenAccountDeletion = { navController.navigate("account_deletion") },
                    onLogout = {
                        authVm.logout()
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
