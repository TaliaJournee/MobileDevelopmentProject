package edu.ap.dakaniktochniwegsmijten.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import edu.ap.dakaniktochniwegsmijten.R
import edu.ap.dakaniktochniwegsmijten.data.user.UserRole
import edu.ap.dakaniktochniwegsmijten.ui.auth.LoginScreen
import edu.ap.dakaniktochniwegsmijten.ui.auth.SessionStatusScreen
import edu.ap.dakaniktochniwegsmijten.ui.auth.SessionViewModel
import edu.ap.dakaniktochniwegsmijten.ui.map.MapScreen
import edu.ap.dakaniktochniwegsmijten.ui.auth.RegisterScreen
import edu.ap.dakaniktochniwegsmijten.ui.store.StoreScreen
import edu.ap.dakaniktochniwegsmijten.ui.bag.CreateBagScreen
import edu.ap.dakaniktochniwegsmijten.ui.bag.MerchantBagsScreen
import edu.ap.dakaniktochniwegsmijten.ui.bag.MerchantBagsViewModel
import androidx.compose.runtime.remember
import edu.ap.dakaniktochniwegsmijten.ui.map.MapViewModel
import edu.ap.dakaniktochniwegsmijten.ui.discover.DiscoverScreen
import edu.ap.dakaniktochniwegsmijten.ui.discover.DiscoverViewModel
import edu.ap.dakaniktochniwegsmijten.ui.map.storeMarkersFor
import android.text.format.DateFormat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import edu.ap.dakaniktochniwegsmijten.ui.discover.BagThumbnail
import androidx.compose.runtime.key
import org.osmdroid.util.GeoPoint
import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.Button
import edu.ap.dakaniktochniwegsmijten.ui.discover.ReservationUiState
import edu.ap.dakaniktochniwegsmijten.ui.orders.OrdersScreen
import edu.ap.dakaniktochniwegsmijten.ui.orders.OrdersViewModel
import edu.ap.dakaniktochniwegsmijten.ui.favorites.FavoritesScreen
import edu.ap.dakaniktochniwegsmijten.ui.favorites.FavoritesViewModel
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.IconToggleButton
import androidx.navigation.NavType
import androidx.navigation.navArgument
import edu.ap.dakaniktochniwegsmijten.ui.bag.MerchantPickupScreen
import edu.ap.dakaniktochniwegsmijten.ui.bag.MerchantPickupViewModel

private const val SESSION_ROUTE = "session"
private const val LOGIN_ROUTE = "login"
private const val REGISTER_ROUTE = "register"
private const val MERCHANT_ROUTE = "merchant"
private const val CREATE_BAG_ROUTE = "merchant/create-bag"
private const val MERCHANT_BAGS_ROUTE = "merchant/bags"
private const val MERCHANT_PICKUP_ROUTE = "merchant/pickup"
private const val BAG_DETAILS_ROUTE = "bag-details"
private const val DISCOVER_STORE_FILTER = "discover_store_filter"

private enum class CustomerDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    Discover("discover", R.string.nav_discover, Icons.Default.Search),
    Map("map", R.string.nav_map, Icons.Default.LocationOn),
    Orders("orders", R.string.nav_orders, Icons.Default.ShoppingCart),
    Favorites("favorites", R.string.nav_favorites, Icons.Default.Favorite)
}

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    sessionViewModel: SessionViewModel = viewModel()
) {
    val sessionState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    val registrationState by sessionViewModel.registrationState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var lastUserId by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var lastTargetRoute by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val targetRoute = when {
        sessionState.isLoading -> SESSION_ROUTE
        sessionState.userId == null -> LOGIN_ROUTE
        sessionState.isProfileLoading -> SESSION_ROUTE
        sessionState.profileErrorRes != null -> SESSION_ROUTE
        sessionState.profile == null -> SESSION_ROUTE
        sessionState.profile?.role == UserRole.CUSTOMER ->
            CustomerDestination.Discover.route
        else -> MERCHANT_ROUTE
    }

    LaunchedEffect(sessionState.userId, targetRoute) {
        val hasUserChanged = lastUserId != sessionState.userId
        val hasTargetChanged = lastTargetRoute != targetRoute

        if (hasUserChanged || hasTargetChanged) {
            CustomerDestination.entries.forEach { destination ->
                navController.clearBackStack(destination.route)
            }

            navController.navigate(targetRoute) {
                popUpTo(navController.graph.id) {
                    inclusive = false
                    saveState = false
                }
                launchSingleTop = true
            }

            lastUserId = sessionState.userId
            lastTargetRoute = targetRoute
        }
    }

    val isCustomerReady =
        targetRoute == CustomerDestination.Discover.route
    val isMerchantReady = targetRoute == MERCHANT_ROUTE

    val showCustomerNavigation =
        isCustomerReady &&
                CustomerDestination.entries.any { it.route == currentRoute }

    val showSignOut =
        showCustomerNavigation ||
                (isMerchantReady && currentRoute == MERCHANT_ROUTE)

    Column(modifier = modifier.fillMaxSize()) {
        if (showSignOut) {
            TextButton(
                onClick = sessionViewModel::signOut,
                enabled = !registrationState.isSubmitting,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(horizontal = 8.dp)
            ) {
                Text(stringResource(R.string.sign_out))
            }
        }

        NavHost(
            navController = navController,
            startDestination = SESSION_ROUTE,
            modifier = Modifier.weight(1f)
        ) {
            composable(SESSION_ROUTE) {
                if (targetRoute == SESSION_ROUTE) {
                    SessionStatusScreen(
                        uiState = sessionState,
                        registrationState = registrationState,
                        onRetry = sessionViewModel::retryProfile,
                        onSignOut = sessionViewModel::signOut
                    )
                }
            }

            composable(LOGIN_ROUTE) {
                if (targetRoute == LOGIN_ROUTE) {
                    LoginScreen(
                        onRegisterClick = {
                            navController.navigate(REGISTER_ROUTE) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(REGISTER_ROUTE) {
                if (targetRoute == LOGIN_ROUTE) {
                    RegisterScreen(
                        registrationState = registrationState,
                        onRegister = sessionViewModel::register
                    )
                }
            }

            composable(CustomerDestination.Discover.route) { discoverEntry ->
                if (isCustomerReady) {
                    val customerMapViewModel: MapViewModel = viewModel(
                        viewModelStoreOwner = discoverEntry
                    )
                    val discoverViewModel: DiscoverViewModel = viewModel(
                        viewModelStoreOwner = discoverEntry
                    )

                    val mapState by customerMapViewModel.uiState.collectAsStateWithLifecycle()
                    val discoverState by discoverViewModel.uiState.collectAsStateWithLifecycle()

                    LaunchedEffect(mapState.selectedLatitude, mapState.selectedLongitude) {
                        discoverViewModel.onLocationSelected(
                            latitude = mapState.selectedLatitude,
                            longitude = mapState.selectedLongitude
                        )
                    }

                    val nearbyBagsState by discoverViewModel.nearbyBagsUiState.collectAsStateWithLifecycle()

                    val storeFilter by discoverEntry.savedStateHandle
                        .getStateFlow<String?>(DISCOVER_STORE_FILTER, null)
                        .collectAsStateWithLifecycle()

                    DiscoverScreen(
                        uiState = discoverState,
                        nearbyBagsState = nearbyBagsState,
                        storeCategories = discoverViewModel.storeCategories.collectAsStateWithLifecycle().value,
                        storeFilter = storeFilter,
                        onShowAllStores = {
                            discoverEntry.savedStateHandle.set<String?>(DISCOVER_STORE_FILTER, null)
                        },
                        onBagSelected = { bagId ->
                            navController.navigate("$BAG_DETAILS_ROUTE/${Uri.encode(bagId)}") {
                                launchSingleTop = true
                            }
                        },
                        hasSelectedLocation = mapState.selectedLatitude != null &&
                                mapState.selectedLongitude != null
                    )                }
            }

            composable("$BAG_DETAILS_ROUTE/{bagId}") { detailsEntry ->
                if (isCustomerReady) {
                    val discoverEntry = remember(detailsEntry) {
                        navController.getBackStackEntry(CustomerDestination.Discover.route)
                    }
                    val discoverViewModel: DiscoverViewModel = viewModel(
                        viewModelStoreOwner = discoverEntry
                    )
                    val state by discoverViewModel.nearbyBagsUiState.collectAsStateWithLifecycle()
                    val stores by discoverViewModel.storesById.collectAsStateWithLifecycle()
                    val favoritesViewModel: FavoritesViewModel = viewModel(
                        viewModelStoreOwner = discoverEntry
                    )
                    val favorites by favoritesViewModel.favorites.collectAsStateWithLifecycle()
                    val bagId = detailsEntry.arguments?.getString("bagId")
                    val bag = state.bags.firstOrNull { it.bag.id == bagId }?.bag
                    val reservationState by discoverViewModel.reservationUiState.collectAsStateWithLifecycle()
                    var requestedHere by rememberSaveable(bagId) { mutableStateOf(false) }

                    val isSubmitting = reservationState is ReservationUiState.Submitting
                    val reservationMessage = if (requestedHere) {
                        when (val result = reservationState) {
                            is ReservationUiState.Submitting ->
                                R.string.bag_details_reserving.takeIf { result.bagId == bagId }
                            is ReservationUiState.Success ->
                                R.string.bag_details_reserved.takeIf { result.bagId == bagId }
                            is ReservationUiState.Failed ->
                                R.string.bag_details_reservation_failed.takeIf { result.bagId == bagId }
                            ReservationUiState.Idle -> null
                        }
                    } else {
                        null
                    }

                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.bag_details_title),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        reservationMessage?.let { message ->
                            Text(stringResource(message))
                            val confirmation = reservationState as? ReservationUiState.Success
                            if (confirmation != null) {
                                Text(
                                    text = stringResource(
                                        R.string.bag_details_pickup_code,
                                        confirmation.pickupCode
                                    ),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                        }
                        when {
                            state.isLoading -> Text(stringResource(R.string.discover_bags_loading))
                            state.loadFailed -> Text(stringResource(R.string.discover_bags_load_failed))
                            bag == null -> {
                                if (reservationMessage != R.string.bag_details_reserving &&
                                    reservationMessage != R.string.bag_details_reserved
                                ) {
                                    Text(stringResource(R.string.bag_details_unavailable))
                                }
                            }
                            else -> {
                                val timeFormat = DateFormat.getTimeFormat(LocalContext.current)

                                BagThumbnail(
                                    photoBase64 = bag.photoBase64,
                                    modifier = Modifier.fillMaxWidth().height(180.dp)
                                )

                                Text(bag.title, style = MaterialTheme.typography.titleLarge)
                                val addressText = stores[bag.storeId]?.address?.let { address ->
                                    val locality = listOf(address.postalCode, address.city)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" ")

                                    listOf(address.streetAndNumber, locality)
                                        .filter { it.isNotBlank() }
                                        .joinToString("\n")
                                }.orEmpty()

                                val isFavorite = favorites.any { it.storeId == bag.storeId }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bag.storeName,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    IconToggleButton(
                                        checked = isFavorite,
                                        enabled = isFavorite || addressText.isNotBlank(),
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                favoritesViewModel.addFavorite(bag.storeId, bag.storeName, addressText)
                                            } else {
                                                favoritesViewModel.removeFavorite(bag.storeId)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = stringResource(
                                                if (isFavorite) R.string.favorite_store_remove else R.string.favorite_store_add,
                                                bag.storeName
                                            )
                                        )
                                    }
                                }

                                if (addressText.isNotBlank()) {
                                    Text(addressText)
                                }

                                if (bag.description.isNotBlank()) {
                                    Text(bag.description)
                                }

                                Text(stringResource(R.string.discover_bag_price, bag.price))
                                Text(
                                    stringResource(
                                        R.string.discover_bag_pickup_window,
                                        timeFormat.format(bag.pickupStart.toDate()),
                                        timeFormat.format(bag.pickupEnd.toDate())
                                    )
                                )
                                Text(stringResource(R.string.discover_bag_quantity_left, bag.quantityLeft))
                                var requestedQuantity by rememberSaveable(bag.id) {
                                    mutableIntStateOf(1)
                                }
                                val selectedQuantity = requestedQuantity.coerceIn(1, bag.quantityLeft)

                                if (requestedQuantity != selectedQuantity) {
                                    SideEffect { requestedQuantity = selectedQuantity }
                                }

                                Text(
                                    text = stringResource(
                                        R.string.bag_details_selected_quantity,
                                        selectedQuantity
                                    ),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { requestedQuantity = selectedQuantity - 1 },
                                        enabled = selectedQuantity > 1 && !isSubmitting &&
                                                reservationMessage != R.string.bag_details_reserved
                                    ) {
                                        Text(stringResource(R.string.bag_details_decrease_quantity))
                                    }
                                    TextButton(
                                        onClick = { requestedQuantity = selectedQuantity + 1 },
                                        enabled = selectedQuantity < bag.quantityLeft && !isSubmitting &&
                                                reservationMessage != R.string.bag_details_reserved
                                    ) {
                                        Text(stringResource(R.string.bag_details_increase_quantity))
                                    }
                                }

                                Button(
                                    onClick = {
                                        requestedHere = true
                                        discoverViewModel.reserveBag(bag.id, selectedQuantity)
                                    },
                                    enabled = !isSubmitting && reservationMessage != R.string.bag_details_reserved
                                ) {
                                    Text(stringResource(R.string.bag_details_reserve))
                                }

                                key(bag.id, bag.location.latitude, bag.location.longitude) {
                                    MapScreen(
                                        modifier = Modifier.fillMaxWidth().height(180.dp),
                                        fixedPin = GeoPoint(
                                            bag.location.latitude,
                                            bag.location.longitude
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            composable(CustomerDestination.Map.route) { mapEntry ->
                if (isCustomerReady) {
                    val discoverEntry = remember(mapEntry) {
                        navController.getBackStackEntry(CustomerDestination.Discover.route)
                    }
                    val customerMapViewModel: MapViewModel = viewModel(
                        viewModelStoreOwner = discoverEntry
                    )

                    val discoverViewModel: DiscoverViewModel = viewModel(
                        viewModelStoreOwner = discoverEntry
                    )
                    val mapState by customerMapViewModel.uiState.collectAsStateWithLifecycle()
                    val nearbyBagsState by discoverViewModel.nearbyBagsUiState.collectAsStateWithLifecycle()
                    val storeCategories by discoverViewModel.storeCategories.collectAsStateWithLifecycle()

                    LaunchedEffect(mapState.selectedLatitude, mapState.selectedLongitude) {
                        discoverViewModel.onLocationSelected(
                            latitude = mapState.selectedLatitude,
                            longitude = mapState.selectedLongitude
                        )
                    }

                    val storeMarkers = remember(nearbyBagsState.bags) {
                        storeMarkersFor(nearbyBagsState.bags.map { it.bag })
                    }

                    MapScreen(
                        mapViewModel = customerMapViewModel,
                        storeMarkers = storeMarkers,
                        onViewStore = { storeId ->
                            discoverEntry.savedStateHandle[DISCOVER_STORE_FILTER] = storeId
                            navController.popBackStack(CustomerDestination.Discover.route, false)
                        }
                    )
                }
            }

            composable(CustomerDestination.Orders.route) {
                if (isCustomerReady) {
                    val ordersViewModel: OrdersViewModel = viewModel()
                    val ordersState by ordersViewModel.uiState.collectAsStateWithLifecycle()
                    OrdersScreen(uiState = ordersState)
                }
            }

            composable(CustomerDestination.Favorites.route) {
                if (isCustomerReady) {
                    val favoritesViewModel: FavoritesViewModel = viewModel()
                    val favorites by favoritesViewModel.favorites.collectAsStateWithLifecycle()
                    FavoritesScreen(favorites = favorites)
                }
            }

            composable(MERCHANT_ROUTE) {
                val ownerId = sessionState.userId

                if (isMerchantReady && ownerId != null) {
                    StoreScreen(
                        ownerId = ownerId,
                        onMyBagsClick = {
                            navController.navigate(MERCHANT_BAGS_ROUTE) {
                                launchSingleTop = true
                            }
                        },
                        onCreateBagClick = {
                            navController.navigate(CREATE_BAG_ROUTE) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(CREATE_BAG_ROUTE) {
                val ownerId = sessionState.userId

                if (isMerchantReady && ownerId != null) {
                    CreateBagScreen(
                        ownerId = ownerId,
                        viewModel = viewModel()
                    )
                }
            }

            composable(MERCHANT_BAGS_ROUTE) {
                val ownerId = sessionState.userId

                if (isMerchantReady && ownerId != null) {
                    val bagsViewModel = viewModel<MerchantBagsViewModel>(
                        key = "merchant-bags-$ownerId"
                    ) {
                        MerchantBagsViewModel(storeId = ownerId)
                    }
                    val uiState by bagsViewModel.uiState.collectAsStateWithLifecycle()

                    MerchantBagsScreen(
                        uiState = uiState,
                        onCreateBagClick = {
                            navController.navigate(CREATE_BAG_ROUTE) {
                                launchSingleTop = true
                            }
                        },
                        onReservationsClick = { bagId ->
                            navController.navigate(
                                "$MERCHANT_PICKUP_ROUTE/${Uri.encode(bagId)}"
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(
                route = "$MERCHANT_PICKUP_ROUTE/{bagId}",
                arguments = listOf(
                    navArgument("bagId") {
                        type = NavType.StringType
                    }
                )
            ) { pickupEntry ->
                val ownerId = sessionState.userId
                val bagId = pickupEntry.arguments?.getString("bagId")

                if (
                    isMerchantReady &&
                    ownerId != null &&
                    !bagId.isNullOrBlank()
                ) {
                    val pickupViewModel = viewModel<MerchantPickupViewModel>(
                        key = "merchant-pickup-$ownerId-$bagId"
                    ) {
                        MerchantPickupViewModel(
                            storeId = ownerId,
                            bagId = bagId
                        )
                    }

                    MerchantPickupScreen(
                        viewModel = pickupViewModel,
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }
            }
        }

        if (showCustomerNavigation) {
            NavigationBar(
                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                CustomerDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(CustomerDestination.Discover.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(stringResource(destination.labelRes))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(@StringRes titleRes: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineSmall
        )
    }
}