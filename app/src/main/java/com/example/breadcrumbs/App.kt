package com.example.breadcrumbs

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.breadcrumbs.data.SupabaseFriendsRepository
import com.example.breadcrumbs.data.SupabaseUserRepository
import com.example.breadcrumbs.data.remote.SupabaseMapRepository
import com.example.breadcrumbs.domain.JourneyRepository
import com.example.breadcrumbs.domain.Model
import com.example.breadcrumbs.ui.navigation.AppPage
import com.example.breadcrumbs.ui.navigation.BottomNavBar
import com.example.breadcrumbs.ui.navigation.JourneyRoutes
import com.example.breadcrumbs.ui.screens.authentication.*
import com.example.breadcrumbs.ui.screens.friends.FriendProfileScreen
import com.example.breadcrumbs.ui.screens.journey.JourneyDetailScreen
import com.example.breadcrumbs.ui.screens.main.*
import com.example.breadcrumbs.ui.screens.settings.ChangePasswordScreen
import com.example.breadcrumbs.ui.screens.settings.ChangeProfilePhotoScreen
import com.example.breadcrumbs.ui.screens.settings.EditProfileScreen
import com.example.breadcrumbs.ui.screens.settings.Help
import com.example.breadcrumbs.ui.screens.settings.PrivacyPolicy
import com.example.breadcrumbs.ui.theme.BreadcrumbsTheme
import com.example.breadcrumbs.viewmodels.*
import kotlinx.coroutines.launch

@Composable
fun App() {
    val appState = LocalAppState.current
    val scope = rememberCoroutineScope()
    val isLoggedIn = appState.isLoggedIn
    val authRepository = remember { SupabaseUserRepository() }
    val appModel = remember { Model(authRepository = authRepository) }
    var isSigningUp by remember { mutableStateOf(false) }
    val authViewModel: AuthViewModel =
        viewModel(
            factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(appModel) as T
                }
            },
        )

    val currentUser by authViewModel.currentUser.collectAsState()
    val authError by authViewModel.authError.collectAsState()

    LaunchedEffect(currentUser) {
        if (currentUser != null && !isLoggedIn && !isSigningUp) {
            appState.logIn()
        }
    }


    BreadcrumbsTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Crossfade(
                targetState = isLoggedIn,
                animationSpec = tween(durationMillis = 500),
                label = "AuthTransition",
            ) { isLoggedIn: Boolean ->
                if (!isLoggedIn) {
                    val authNavController = rememberNavController()

                    NavHost(
                        navController = authNavController,
                        startDestination = "landing",
                    ) {
                        composable("landing") {
                            LandingScreen(
                                onCreateAccountClick = { authNavController.navigate("create_account") },
                                onLoginClick = { authNavController.navigate("login") },
                            )
                        }

                        composable("login") {
                            LoginScreen(
                                errorMessage = authError,
                                onLoginClick = { email, password ->
                                    authViewModel.login(email, password)
                                },
                                onSignUpClick = { authNavController.navigate("create_account") },
                            )
                        }

                        composable("create_account") {
                            CreateAccountScreen(
                                errorMessage = authError,
                                onSignUpClick = { email, password ->
                                    authViewModel.signUp(email, password, onSuccess = {
                                        isSigningUp = true
                                        authNavController.navigate("add_name")
                                    })
                                },
                                onLoginClick = { authNavController.navigate("login") },
                            )
                        }



                        composable("add_name") {
                            AddNameScreen(
                                onContinueClick = { name, userName ->
                                    authViewModel.saveName(name, userName, onSuccess = {
                                        authNavController.navigate("add_profile_picture")
                                    })
                                },
                            )
                        }

                        composable("verify_code/{email}") { backStackEntry ->
                            val email = backStackEntry.arguments?.getString("email") ?: ""
                            VerifyCodeScreen(
                                email = email,
                                onVerifyClick = { code ->
                                    authNavController.navigate("add_name")
                                },
                                onBackClick = { authNavController.popBackStack() },
                            )
                        }


                        composable("add_profile_picture") {
                            AddProfilePictureScreen(
                                viewModel = authViewModel,
                                onContinueClick = {
                                    isSigningUp = false
                                },
                                onSkipClick = {
                                    isSigningUp = false
                                    authViewModel.refreshUser()
                                },
                                onBackClick = { authNavController.popBackStack() }
                            )
                        }
                    }
                } else {
                    BreadcrumbsTheme {
                        val context = LocalContext.current
                        val navController = rememberNavController()
                        val journeyRepository = remember { JourneyRepository(context) }
                        val homeViewModel = remember { HomeViewModel(journeyRepository) }
                        val friendsRepository = remember {
                            SupabaseFriendsRepository(com.example.breadcrumbs.data.SupabaseModule.client)
                        }
                        val friendsViewModel: FriendsViewModel = viewModel(
                            factory = object : ViewModelProvider.Factory {
                                @Suppress("UNCHECKED_CAST")
                                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                    return FriendsViewModel(friendsRepository, appModel) as T
                                }
                            }
                        )

                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route
                        var mapFullscreenPhotoVisible by remember { mutableStateOf(false) }
                        val showBottomNav =
                            AppPage.entries.any { it.route == currentRoute } &&
                                    !(currentRoute == AppPage.Map.route && mapFullscreenPhotoVisible)

                        val supabaseUserRepository = remember { SupabaseUserRepository() }
                        val settingsViewModel: SettingsViewModel = viewModel(
                            factory = object : ViewModelProvider.Factory {
                                @Suppress("UNCHECKED_CAST")
                                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                    return SettingsViewModel(supabaseUserRepository, appModel) as T
                                }
                            }
                        )

                        Box(modifier = Modifier.fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = AppPage.Home.route,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                composable(AppPage.Home.route) {
                                    HomeScreen(
                                        navController = navController,
                                        viewModel = homeViewModel,
                                    )
                                }
                                composable(AppPage.Map.route) {
                                    MapScreen(
                                        viewModel = homeViewModel,
                                        onFullscreenPhotoVisibilityChanged = { isVisible ->
                                            mapFullscreenPhotoVisible = isVisible
                                        },
                                    )
                                }

                                composable(AppPage.Profile.route) {
                                    val liveUser by appModel.currentUser.collectAsState()
                                    ProfileScreen(
                                        currentUser = liveUser,
                                        onNavigateToEditProfile = { navController.navigate("edit_profile") },
                                        onLogoutClick = {
                                            scope.launch {
                                                supabaseUserRepository.logout()
                                                appModel.logout()
                                                appState.logOut()
                                            }
                                        },
                                        onHelpClick = { navController.navigate("help")},
                                        onNavigateToPrivacyPolicy = { navController.navigate("privacy_policy") }
                                    )
                                }

                                composable("help"){
                                    Help(onBackClick = { navController.popBackStack() })
                                }

                                composable("privacy_policy") {
                                    PrivacyPolicy(
                                        onBackClick = { navController.popBackStack() }
                                    )
                                }


                                composable("edit_profile") {
                                    val liveUser by appModel.currentUser.collectAsState()
                                    EditProfileScreen(
                                        currentUser = liveUser,
                                        viewModel = settingsViewModel,
                                        onNavigateToChangePhoto = { navController.navigate("change_photo") },
                                        onNavigateToChangePassword = { navController.navigate("change_password") },
                                        onBack = { navController.popBackStack() }

                                    )
                                }

                                composable("change_photo") {
                                    ChangeProfilePhotoScreen(
                                        currentUser = currentUser,
                                        viewModel = settingsViewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("change_password") {
                                    ChangePasswordScreen(
                                        viewModel = settingsViewModel,
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                                composable(
                                    route = JourneyRoutes.Detail,
                                    arguments =
                                        listOf(
                                            navArgument("journeyId") { type = NavType.StringType },
                                        ),
                                ) { backStackEntry ->
                                    val journeyId = backStackEntry.arguments?.getString("journeyId")
                                    if (journeyId != null) {
                                        val detailViewModel: JourneyDetailViewModel =
                                            viewModel(
                                                key = "journey-detail-$journeyId",
                                                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                                                    @Suppress("UNCHECKED_CAST")
                                                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                                        return JourneyDetailViewModel(journeyRepository, journeyId) as T
                                                    }
                                                },
                                            )
                                        JourneyDetailScreen(
                                            viewModel = detailViewModel,
                                            onBack = { navController.popBackStack() },
                                            onJourneyDeleted = {
                                                homeViewModel.refreshJourneys()
                                                navController.popBackStack()
                                            },
                                        )
                                    }
                                }
                                composable(AppPage.Friends.route) {
                                    LaunchedEffect(Unit) { friendsViewModel.loadFriendsAndRequests() }

                                    val requests by friendsViewModel.pendingRequests.collectAsState()
                                    val friendDetails by friendsViewModel.friendsDetail.collectAsState()

                                    FriendsScreen(
                                        friendDetails = friendDetails,
                                        pendingRequests = requests,
                                        onAddFriendClick = {
                                            navController.navigate("add_friends")
                                        },
                                        onAcceptRequest = { requesterId ->
                                            friendsViewModel.respondToRequest(requesterId, accept = true)
                                        },
                                        onDeclineRequest = { requesterId ->
                                            friendsViewModel.respondToRequest(requesterId, accept = false)
                                        },
                                        onFriendClick = { friendId ->
                                            friendsViewModel.loadFriendProfile(friendId)
                                            navController.navigate("friend_profile/$friendId")

                                        }
                                    )
                                }
                                composable(
                                    route = "friend_profile/{friendId}",
                                    arguments = listOf(navArgument("friendId") { type = NavType.StringType })
                                ) { backStackEntry ->
                                    val profile by friendsViewModel.selectedFriend.collectAsState()
                                    val trips by friendsViewModel.selectedFriendTrips.collectAsState()
                                    val isLoading by friendsViewModel.isLoadingProfile.collectAsState()
                                    FriendProfileScreen(
                                        profile = profile,
                                        trips = trips,
                                        isLoading = isLoading,
                                        onBackClick = { navController.popBackStack() },
                                        onTripClick = { tripId ->
                                            val name = profile?.user?.fullName ?: "Friend"
                                            navController.navigate("friend_map/$tripId/$name")
                                        }
                                    )
                                }


                                composable(
                                    route = "friend_map/{tripId}/{friendName}",
                                    arguments = listOf(
                                        navArgument("tripId") { type = NavType.StringType },
                                        navArgument("friendName") { type = NavType.StringType }
                                    )
                                ) { backStackEntry ->
                                    val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
                                    val friendName = backStackEntry.arguments?.getString("friendName") ?: "Friend"

                                    val mapViewModel = remember(tripId) {
                                        FriendMapViewModel(
                                            mapRepository = SupabaseMapRepository(),
                                            friendsRepository = friendsRepository,
                                            tripId = tripId
                                        )
                                    }

                                    FriendMapScreen(
                                        viewModel = mapViewModel,
                                        friendName = friendName,
                                        onFullscreenPhotoVisibilityChanged = { isVisible ->
                                            mapFullscreenPhotoVisible = isVisible
                                        }
                                    )
                                }

                                composable("add_friends") {
                                    val searchResults by friendsViewModel.searchResults.collectAsState()
                                    val isLoading by friendsViewModel.isLoading.collectAsState()

                                    AddFriendsScreen(
                                        searchResults = searchResults,
                                        isLoading = isLoading,
                                        onSearch = { query ->
                                            friendsViewModel.searchUsers(query)
                                        },
                                        onSendRequest = { targetUserId ->
                                            friendsViewModel.sendFriendRequest(targetUserId)
                                        },
                                        onBackClick = {
                                            navController.popBackStack()
                                        }
                                    )
                                }

                            }

                            if (showBottomNav) {
                                BottomNavBar(
                                    navController = navController,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}