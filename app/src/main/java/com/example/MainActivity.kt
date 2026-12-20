package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.localization.ArabicStrings
import com.example.core.localization.EnglishStrings
import com.example.core.localization.LocalAppStrings
import com.example.core.preferences.AppPreferences
import com.example.core.security.RootDetector
import com.example.core.security.StoreContactConfig
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.StoreRepository
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutWithCleanup
import com.example.ui.components.FloatingSupportButton
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.EmployeeDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProductDetailsScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AbuDarghamTheme
import com.example.ui.viewmodel.StoreEvent
import com.example.ui.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val PRODUCTS = "products"
    const val PRODUCT_DETAILS = "product_details/{productId}"
    const val SERVICES = "services/{serviceType}"
    const val CONTACT = "contact"
    const val PROFILE = "profile"
    const val AUTH = "auth"
    const val SETTINGS = "settings"
    const val ADMIN = "admin"
    const val EMPLOYEE = "employee"
}

private data class BottomNavDest(
    val route: String,
    val baseRoute: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelProvider: (com.example.core.localization.AppStrings) -> String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val db = remember(context) {
                FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            }
            val vm: StoreViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        StoreViewModel(
                            authRepository = AuthRepository(db),
                            storeRepository = StoreRepository(db),
                            chatRepository = ChatRepository(db),
                            preferences = AppPreferences(context.applicationContext)
                        )
                    }
                }
            )
            AbuDarghamRootApp(vm)
        }
    }
}

@Composable
private fun AbuDarghamRootApp(vm: StoreViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val darkMode by vm.darkMode.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val notificationsEnabled by vm.notificationsEnabled.collectAsStateWithLifecycle()
    val onboardingDone by vm.onboardingDone.collectAsStateWithLifecycle()

    val firebaseUser by vm.firebaseUser.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val userRole by vm.userRole.collectAsStateWithLifecycle()

    val categories by vm.categoriesState.collectAsStateWithLifecycle()
    val productsState by vm.productsState.collectAsStateWithLifecycle()
    val filteredProducts by vm.filteredProducts.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val ordersState by vm.ordersState.collectAsStateWithLifecycle()
    val serviceRequestsState by vm.serviceRequestsState.collectAsStateWithLifecycle()
    val messagesState by vm.messagesState.collectAsStateWithLifecycle()
    val usersState by vm.usersState.collectAsStateWithLifecycle()

    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val priceFilter by vm.priceFilter.collectAsStateWithLifecycle()

    val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val serviceRequests = (serviceRequestsState as? UiState.Success)?.data ?: emptyList()
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val users = (usersState as? UiState.Success)?.data ?: emptyList()

    val strings = if (language == "en") EnglishStrings else ArabicStrings
    val layoutDirection = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    // متابعة حالة Firebase Auth + تسجيل الدخول الصامت عند البدء
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            vm.onAuthStateChanged(auth.currentUser)
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { vm.onAuthStateChanged(Firebase.auth.currentUser) },
            onUnauthenticated = {},
            scope = scope
        )
    }

    // الاستماع لرسائل Snackbar
    LaunchedEffect(Unit) {
        vm.events.collect { ev ->
            if (ev is StoreEvent.Snackbar) snackbarHostState.showSnackbar(ev.message)
        }
    }

    // تنبيه Root Check
    var showRootWarning by remember { mutableStateOf(RootDetector.isDeviceRooted()) }

    // مؤقّت تسجيل الخروج التلقائي بعد 15 دقيقة من عدم النشاط
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showSessionExpiredDialog by remember { mutableStateOf(false) }
    LaunchedEffect(firebaseUser) {
        while (firebaseUser != null) {
            delay(30_000L)
            if (System.currentTimeMillis() - lastInteractionMs >= StoreContactConfig.INACTIVITY_TIMEOUT_MS) {
                signOutWithCleanup(credentialManager, scope) {
                    showSessionExpiredDialog = true
                }
                break
            }
        }
    }

    val navItems = remember {
        listOf(
            BottomNavDest(Routes.HOME, Routes.HOME, Icons.Rounded.Home, Icons.Outlined.Home) { it.navHome },
            BottomNavDest(Routes.PRODUCTS, Routes.PRODUCTS, Icons.Rounded.Storefront, Icons.Outlined.Storefront) { it.navProducts },
            BottomNavDest("services/maintenance", "services", Icons.Rounded.Build, Icons.Outlined.Build) { it.navServices },
            BottomNavDest(Routes.CONTACT, Routes.CONTACT, Icons.Rounded.SupportAgent, Icons.Outlined.SupportAgent) { it.navSupport },
            BottomNavDest(Routes.PROFILE, Routes.PROFILE, Icons.Rounded.Person, Icons.Outlined.Person) { it.navProfile }
        )
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.SPLASH
    val showChrome = currentRoute in setOf(Routes.HOME, Routes.PRODUCTS, Routes.SERVICES, Routes.CONTACT, Routes.PROFILE)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings
    ) {
        AbuDarghamTheme(darkTheme = darkMode) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                lastInteractionMs = System.currentTimeMillis()
                            }
                        }
                    }
            ) {
                val useRail = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (showChrome && useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            navItems.forEach { dest ->
                                val selected = currentRoute.startsWith(dest.baseRoute)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, dest.labelProvider(strings)) },
                                    label = { Text(dest.labelProvider(strings), maxLines = 1) }
                                )
                            }
                        }
                    }

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        floatingActionButton = {
                            if (currentRoute == Routes.HOME || currentRoute == Routes.PRODUCTS) {
                                FloatingSupportButton(
                                    onClick = { navController.navigate(Routes.CONTACT) }
                                )
                            }
                        },
                        bottomBar = {
                            if (showChrome && !useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    navItems.forEach { dest ->
                                        val selected = currentRoute.startsWith(dest.baseRoute)
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                navController.navigate(dest.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.labelProvider(strings)
                                                )
                                            },
                                            label = { Text(dest.labelProvider(strings), maxLines = 1) },
                                            modifier = Modifier.testTag("nav_${dest.baseRoute}")
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = Routes.SPLASH,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable(Routes.SPLASH) {
                                SplashScreen(
                                    onFinished = {
                                        val target = if (onboardingDone) Routes.HOME else Routes.ONBOARDING
                                        navController.navigate(target) {
                                            popUpTo(Routes.SPLASH) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(Routes.ONBOARDING) {
                                OnboardingScreen(
                                    onFinish = {
                                        vm.completeOnboarding()
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(Routes.HOME) {
                                HomeScreen(
                                    categories = categories,
                                    products = allProducts,
                                    favorites = favorites,
                                    searchQuery = searchQuery,
                                    onSearchChange = vm::setSearchQuery,
                                    onCategorySelected = { catId ->
                                        vm.setSelectedCategory(catId)
                                        navController.navigate(Routes.PRODUCTS)
                                    },
                                    onOpenProducts = { navController.navigate(Routes.PRODUCTS) },
                                    onProductClick = { navController.navigate("product_details/${it.id}") },
                                    onToggleFavorite = vm::toggleFavorite,
                                    onOpenServices = { type -> navController.navigate("services/$type") },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }
                            composable(Routes.PRODUCTS) {
                                ProductsScreen(
                                    categories = categories,
                                    products = filteredProducts,
                                    favorites = favorites,
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    priceFilter = priceFilter,
                                    onSearchChange = vm::setSearchQuery,
                                    onCategoryChange = vm::setSelectedCategory,
                                    onPriceFilterChange = vm::setPriceFilter,
                                    onProductClick = { navController.navigate("product_details/${it.id}") },
                                    onToggleFavorite = vm::toggleFavorite
                                )
                            }
                            composable(Routes.PRODUCT_DETAILS) { entry ->
                                val pid = entry.arguments?.getString("productId")
                                val product = allProducts.firstOrNull { it.id == pid } ?: allProducts.firstOrNull()
                                if (product != null) {
                                    ProductDetailsScreen(
                                        product = product,
                                        isFavorite = product.id in favorites,
                                        isSignedIn = firebaseUser != null,
                                        defaultCustomerName = userProfile?.name ?: firebaseUser?.displayName ?: "",
                                        defaultPhone = userProfile?.phone ?: "",
                                        onBack = { navController.popBackStack() },
                                        onToggleFavorite = { vm.toggleFavorite(product.id) },
                                        onPlaceOrder = { qty, name, phone, note ->
                                            vm.placeOrder(product, qty, name, phone, note)
                                        },
                                        onRequireSignIn = { navController.navigate(Routes.AUTH) }
                                    )
                                }
                            }
                            composable(Routes.SERVICES) { entry ->
                                val typeArg = entry.arguments?.getString("serviceType") ?: "maintenance"
                                ServicesScreen(
                                    initialType = typeArg,
                                    isSignedIn = firebaseUser != null,
                                    defaultName = userProfile?.name ?: firebaseUser?.displayName ?: "",
                                    defaultPhone = userProfile?.phone ?: "",
                                    serviceRequests = serviceRequests,
                                    onSubmitRequest = { name, phone, model, type, desc, onDone ->
                                        vm.submitServiceRequest(name, phone, model, type, desc, onDone)
                                    },
                                    onRequireSignIn = { navController.navigate(Routes.AUTH) }
                                )
                            }
                            composable(Routes.CONTACT) {
                                val myUid = firebaseUser?.uid
                                val myMessages = if (myUid == null) emptyList() else messages.filter { it.userId == myUid }
                                ContactScreen(
                                    currentUserId = myUid,
                                    messages = myMessages,
                                    onSendMessage = { text ->
                                        if (myUid != null) vm.sendChatMessage(myUid, text)
                                    },
                                    onRequireSignIn = { navController.navigate(Routes.AUTH) }
                                )
                            }
                            composable(Routes.PROFILE) {
                                val favProducts = allProducts.filter { it.id in favorites }
                                ProfileScreen(
                                    userProfile = userProfile,
                                    userRole = userRole,
                                    favoriteProducts = favProducts,
                                    orders = orders,
                                    onSignInClick = { navController.navigate(Routes.AUTH) },
                                    onSignOutClick = {
                                        signOutWithCleanup(credentialManager, scope) {
                                            vm.onAuthStateChanged(null)
                                        }
                                    },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenAdminDashboard = { navController.navigate(Routes.ADMIN) },
                                    onOpenEmployeeDashboard = { navController.navigate(Routes.EMPLOYEE) },
                                    onProductClick = { navController.navigate("product_details/${it.id}") },
                                    onToggleFavorite = vm::toggleFavorite
                                )
                            }
                            composable(Routes.AUTH) {
                                AuthScreen(
                                    onBack = { navController.popBackStack() },
                                    onAuthSuccess = {
                                        vm.onAuthStateChanged(Firebase.auth.currentUser)
                                        navController.popBackStack()
                                    }
                                )
                            }
                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    darkMode = darkMode,
                                    language = language,
                                    notificationsEnabled = notificationsEnabled,
                                    onToggleDarkMode = vm::setDarkMode,
                                    onToggleLanguage = vm::setLanguage,
                                    onToggleNotifications = vm::setNotificationsEnabled,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.ADMIN) {
                                if (userRole == UserRole.ADMIN) {
                                    AdminDashboardScreen(
                                        products = allProducts,
                                        categories = categories,
                                        orders = orders,
                                        serviceRequests = serviceRequests,
                                        messages = messages,
                                        users = users,
                                        onSaveProduct = { p, isNew -> vm.saveProduct(p, isNew) },
                                        onDeleteProduct = vm::deleteProduct,
                                        onSaveCategory = { vm.saveCategory(it) },
                                        onDeleteCategory = vm::deleteCategory,
                                        onUpdateOrderStatus = vm::updateOrderStatus,
                                        onUpdateServiceStatus = vm::updateServiceStatus,
                                        onReplyMessage = { uid, txt -> vm.sendChatMessage(uid, txt) },
                                        onUpdateUserRole = vm::updateUserRole,
                                        onSeedCatalog = vm::seedCatalog,
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    AuthScreen(
                                        onBack = { navController.popBackStack() },
                                        onAuthSuccess = { vm.onAuthStateChanged(Firebase.auth.currentUser) }
                                    )
                                }
                            }
                            composable(Routes.EMPLOYEE) {
                                if (userRole == UserRole.EMPLOYEE || userRole == UserRole.ADMIN) {
                                    EmployeeDashboardScreen(
                                        products = allProducts,
                                        categories = categories,
                                        orders = orders,
                                        serviceRequests = serviceRequests,
                                        messages = messages,
                                        onSaveProduct = { p, isNew -> vm.saveProduct(p, isNew) },
                                        onUpdateOrderStatus = vm::updateOrderStatus,
                                        onUpdateServiceStatus = vm::updateServiceStatus,
                                        onReplyMessage = { uid, txt -> vm.sendChatMessage(uid, txt) },
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    AuthScreen(
                                        onBack = { navController.popBackStack() },
                                        onAuthSuccess = { vm.onAuthStateChanged(Firebase.auth.currentUser) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showRootWarning) {
                    AlertDialog(
                        onDismissRequest = { showRootWarning = false },
                        title = { Text(strings.rootWarningTitle) },
                        text = { Text(strings.rootWarningBody) },
                        confirmButton = {
                            TextButton(onClick = { showRootWarning = false }) { Text("OK") }
                        }
                    )
                }

                if (showSessionExpiredDialog) {
                    AlertDialog(
                        onDismissRequest = { showSessionExpiredDialog = false },
                        title = { Text(strings.sessionExpiredTitle) },
                        text = { Text(strings.sessionExpiredBody) },
                        confirmButton = {
                            TextButton(onClick = { showSessionExpiredDialog = false }) { Text("OK") }
                        }
                    )
                }
            }
        }
    }
}
