package com.pedidosagua.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.pedidosagua.app.about.AboutScreen
import com.pedidosagua.app.flavors.FlavorFormScreen
import com.pedidosagua.app.flavors.FlavorsScreen
import com.pedidosagua.app.flavors.FlavorsViewModel
import com.pedidosagua.app.login.LoginScreen
import com.pedidosagua.app.login.LoginViewModel
import com.pedidosagua.app.notifications.PushRegistrationViewModel
import com.pedidosagua.app.orders.OrderDetailScreen
import com.pedidosagua.app.orders.OrderDetailViewModel
import com.pedidosagua.app.orders.OrdersScreen
import com.pedidosagua.app.orders.OrdersViewModel
import com.pedidosagua.app.pricing.PricingSettingsScreen
import com.pedidosagua.app.pricing.PricingSettingsViewModel
import com.pedidosagua.app.sales.SalesSummaryScreen
import com.pedidosagua.app.sales.SalesSummaryViewModel
import com.pedidosagua.app.session.SessionViewModel
import com.pedidosagua.app.splash.SplashScreen
import com.pedidosagua.app.ui.theme.PedidosTheme
import com.pedidosagua.app.users.UsersScreen
import com.pedidosagua.app.users.UsersViewModel

private object Routes {
    const val Splash = "splash"
    const val Login = "login"
    const val Orders = "orders"
    const val Assignments = "assignments"
    const val OrderDetail = "order-detail/{orderId}"
    const val Flavors = "flavors"
    const val FlavorForm = "flavor-form/{flavorId}"
    const val Pricing = "pricing"
    const val SalesSummary = "sales-summary"
    const val Users = "users"
    const val About = "about"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidosApp(initialOrderId: Int = 0) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val sessionViewModel: SessionViewModel = hiltViewModel()
    val pushRegistrationViewModel: PushRegistrationViewModel = hiltViewModel()
    val isAuthenticated by sessionViewModel.isAuthenticated.collectAsStateWithLifecycle()
    val isAdmin by sessionViewModel.isAdmin.collectAsStateWithLifecycle()
    val isManager by sessionViewModel.isManager.collectAsStateWithLifecycle()
    val currentUserRole by sessionViewModel.userRole.collectAsStateWithLifecycle()
    val currentUserEmail by sessionViewModel.userEmail.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var menuExpanded by remember { mutableStateOf(false) }
    val notificationsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated && currentRoute == Routes.Login) {
            navController.navigate(Routes.Orders) {
                popUpTo(Routes.Login) { inclusive = true }
            }
        }
    }

    LaunchedEffect(isAuthenticated, currentRoute) {
        if (!isAuthenticated && currentRoute != Routes.Splash && currentRoute != Routes.Login) {
            navController.navigate(Routes.Login) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    LaunchedEffect(isAuthenticated, initialOrderId) {
        if (isAuthenticated && initialOrderId > 0) {
            navController.navigate("order-detail/$initialOrderId")
        }
    }

    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) {
            pushRegistrationViewModel.syncStoredToken()
            runCatching {
                if (FirebaseApp.getApps(context).isNotEmpty()) {
                    FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                        pushRegistrationViewModel.syncToken(token)
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasNotificationsPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

                if (!hasNotificationsPermission) {
                    notificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    PedidosTheme {
        Scaffold(
            topBar = {
                if (currentRoute != Routes.Splash && currentRoute != Routes.Login) {
                    TopAppBar(
                        title = {
                            Text(
                                when {
                                    currentRoute == Routes.Orders -> "Gestor de pedidos"
                                    currentRoute == Routes.Assignments -> "Asignar pedidos"
                                    currentRoute == Routes.Flavors -> "Gestor de pedidos"
                                    currentRoute == Routes.Pricing -> "Configuracion de precios"
                                    currentRoute == Routes.SalesSummary -> "Ventas por dia"
                                    currentRoute == Routes.Users -> "Usuarios"
                                    currentRoute == Routes.About -> "Acerca de"
                                    currentRoute?.startsWith("order-detail/") == true -> "Detalle del pedido"
                                    currentRoute?.startsWith("flavor-form/") == true -> "Editar sabor"
                                    else -> "Gestor de pedidos"
                                }
                            )
                        },
                        navigationIcon = {
                            if (
                                currentRoute == Routes.About ||
                                currentRoute == Routes.Pricing ||
                                currentRoute == Routes.SalesSummary ||
                                currentRoute == Routes.Users
                            ) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Volver"
                                    )
                                }
                            } else if (
                                currentRoute == Routes.Orders ||
                                currentRoute == Routes.Assignments ||
                                currentRoute == Routes.Flavors
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Inventory2,
                                    contentDescription = "Gestor de pedidos",
                                    modifier = Modifier.padding(start = 16.dp)
                                )
                            }
                        },
                        actions = {
                            if (
                                currentRoute == Routes.Orders ||
                                currentRoute == Routes.Assignments ||
                                currentRoute == Routes.Flavors
                            ) {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Menu")
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    if (isAdmin) {
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(Icons.Filled.People, contentDescription = null)
                                            },
                                            text = { Text("Usuarios") },
                                            onClick = {
                                                menuExpanded = false
                                                navController.navigate(Routes.Users)
                                            }
                                        )
                                    }
                                    if (isManager) {
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(Icons.Filled.AttachMoney, contentDescription = null)
                                            },
                                            text = { Text("Precios") },
                                            onClick = {
                                                menuExpanded = false
                                                navController.navigate(Routes.Pricing)
                                            }
                                        )
                                    }
                                    if (isManager) {
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(Icons.Filled.BarChart, contentDescription = null)
                                            },
                                            text = { Text("Ventas por dia") },
                                            onClick = {
                                                menuExpanded = false
                                                navController.navigate(Routes.SalesSummary)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Filled.Info, contentDescription = null)
                                        },
                                        text = { Text("Acerca de") },
                                        onClick = {
                                            menuExpanded = false
                                            navController.navigate(Routes.About)
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Filled.Logout, contentDescription = null)
                                        },
                                        text = { Text("Cerrar sesion") },
                                        onClick = {
                                            menuExpanded = false
                                            sessionViewModel.logout()
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (
                    currentRoute == Routes.Orders ||
                    currentRoute == Routes.Assignments ||
                    currentRoute == Routes.Flavors
                ) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == Routes.Orders,
                            onClick = { navController.navigate(Routes.Orders) },
                            label = { Text("Pedidos") },
                            icon = {
                                Icon(Icons.Filled.Inventory2, contentDescription = "Pedidos")
                            }
                        )
                        if (isManager) {
                            NavigationBarItem(
                                selected = currentRoute == Routes.Assignments,
                                onClick = { navController.navigate(Routes.Assignments) },
                                label = { Text("Asignar") },
                                icon = {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = "Asignar")
                                }
                            )
                        }
                        NavigationBarItem(
                            selected = currentRoute == Routes.Flavors,
                            onClick = { navController.navigate(Routes.Flavors) },
                            label = { Text("Sabores") },
                            icon = {
                                Icon(Icons.Filled.WaterDrop, contentDescription = "Sabores")
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.Splash,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Routes.Splash) {
                    SplashScreen()
                    LaunchedEffect(isAuthenticated) {
                        navController.navigate(if (isAuthenticated) Routes.Orders else Routes.Login) {
                            popUpTo(Routes.Splash) { inclusive = true }
                        }
                    }
                }
                composable(Routes.Login) {
                    val viewModel: LoginViewModel = hiltViewModel()
                    LoginScreen(
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        onEmailChange = viewModel::onEmailChange,
                        onPasswordChange = viewModel::onPasswordChange,
                        onLoginClick = viewModel::login
                    )
                }
                composable(Routes.Orders) {
                    val viewModel: OrdersViewModel = hiltViewModel()
                    OrdersScreen(
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        currentUserRole = currentUserRole,
                        currentUserEmail = currentUserEmail,
                        canManageAssignments = isManager,
                        assignmentOnlyMode = false,
                        onRefresh = viewModel::refresh,
                        onSelectTab = viewModel::selectTab,
                        onSelectOrder = { navController.navigate("order-detail/$it") },
                        onUpdateFlavorPreparationAssignment = viewModel::updateFlavorPreparationAssignment,
                        onOpenSuggestedRoute = viewModel::loadSuggestedRoute,
                        onDismissSuggestedRoute = viewModel::dismissRoutePreview
                    )
                }
                composable(Routes.Assignments) {
                    val viewModel: OrdersViewModel = hiltViewModel()
                    LaunchedEffect(isManager) {
                        if (!isManager) {
                            navController.navigate(Routes.Orders) {
                                popUpTo(Routes.Assignments) { inclusive = true }
                            }
                        }
                    }
                    OrdersScreen(
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        currentUserRole = currentUserRole,
                        currentUserEmail = currentUserEmail,
                        canManageAssignments = isManager,
                        assignmentOnlyMode = true,
                        onRefresh = viewModel::refresh,
                        onSelectTab = viewModel::selectTab,
                        onSelectOrder = { navController.navigate("order-detail/$it") },
                        onUpdateFlavorPreparationAssignment = viewModel::updateFlavorPreparationAssignment,
                        onOpenSuggestedRoute = viewModel::loadSuggestedRoute,
                        onDismissSuggestedRoute = viewModel::dismissRoutePreview
                    )
                }
                composable(
                    route = Routes.OrderDetail,
                    arguments = listOf(navArgument("orderId") { type = NavType.IntType })
                ) {
                    val orderId = it.arguments?.getInt("orderId") ?: 0
                    val viewModel: OrderDetailViewModel = hiltViewModel()
                    LaunchedEffect(orderId) { viewModel.load(orderId) }
                    OrderDetailScreen(
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        canManageCustomerPricing = isManager,
                        onMarkDelivered = viewModel::markDelivered,
                        onUpdateCustomerPreference = viewModel::updateCustomerPreference,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.Flavors) {
                    val viewModel: FlavorsViewModel = hiltViewModel()
                    FlavorsScreen(
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        canManageFlavors = isManager,
                        onRefresh = viewModel::refresh,
                        onAddFlavor = { navController.navigate("flavor-form/0") },
                        onEditFlavor = { navController.navigate("flavor-form/$it") },
                        onToggleFlavor = viewModel::toggleStatus,
                        onDeleteFlavor = viewModel::deleteFlavor
                    )
                }
                composable(
                    route = Routes.FlavorForm,
                    arguments = listOf(navArgument("flavorId") { type = NavType.IntType })
                ) {
                    val flavorId = it.arguments?.getInt("flavorId") ?: 0
                    val viewModel: FlavorsViewModel = hiltViewModel()
                    LaunchedEffect(isManager) {
                        if (!isManager) {
                            navController.popBackStack()
                        }
                    }
                    FlavorFormScreen(
                        flavorId = flavorId,
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        onSave = { id, name, price, colorHex, seasonal ->
                            viewModel.saveFlavor(id, name, price, colorHex, seasonal)
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.About) {
                    AboutScreen()
                }
                composable(Routes.Pricing) {
                    val viewModel: PricingSettingsViewModel = hiltViewModel()
                    LaunchedEffect(isManager) {
                        if (!isManager) {
                            navController.popBackStack()
                        } else {
                            viewModel.load()
                        }
                    }
                    PricingSettingsScreen(
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        onSave = viewModel::save,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.SalesSummary) {
                    val viewModel: SalesSummaryViewModel = hiltViewModel()
                    LaunchedEffect(isManager) {
                        if (!isManager) {
                            navController.popBackStack()
                        }
                    }
                    SalesSummaryScreen(
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        onRefresh = viewModel::refresh
                    )
                }
                composable(Routes.Users) {
                    val viewModel: UsersViewModel = hiltViewModel()
                    LaunchedEffect(isAdmin) {
                        if (!isAdmin) {
                            navController.popBackStack()
                        }
                    }
                    UsersScreen(
                        state = viewModel.state.collectAsStateWithLifecycle().value,
                        isAdmin = isAdmin,
                        currentUserEmail = currentUserEmail,
                        onRefresh = viewModel::refresh,
                        onCreateUser = viewModel::createUser,
                        onUpdateUser = viewModel::updateUser,
                        onResetPassword = viewModel::resetPassword,
                        onDeleteUser = viewModel::deleteUser
                    )
                }
            }
        }
    }
}
