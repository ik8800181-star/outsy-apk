package pk.outsy.app.navigation

import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pk.outsy.app.ui.screens.ActivityDetailScreen
import pk.outsy.app.ui.screens.AuthScreen
import pk.outsy.app.ui.screens.CreateActivityScreen
import pk.outsy.app.ui.screens.DiscoverScreen
import pk.outsy.app.ui.screens.DayQuestScreen
import pk.outsy.app.ui.screens.HomeScreen
import pk.outsy.app.ui.screens.HostProfileScreen
import pk.outsy.app.ui.screens.ImFreeScreen
import pk.outsy.app.ui.screens.ManageActivityScreen
import pk.outsy.app.ui.screens.NotificationsScreen
import pk.outsy.app.ui.screens.ProfileScreen
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.theme.OutsyNavyDeep
import pk.outsy.app.ui.viewmodel.OutsyUiState
import pk.outsy.app.ui.viewmodel.OutsyViewModel

object OutsyRoutes {
    const val FRIENDS = "friends"
    const val HOME = "home"
    const val DISCOVER = "discover"
    const val IM_FREE = "im_free"
    const val PLAY = "play"
    const val CREATE = "create"
    const val PROFILE = "profile"
    const val ACTIVITY_DETAIL = "activity_detail/{activityId}"
    const val MANAGE_ACTIVITY = "manage_activity/{activityId}"
    const val EDIT_ACTIVITY = "edit_activity/{activityId}"
    const val HOST_PROFILE = "host_profile/{userId}"
    const val NOTIFICATIONS = "notifications"
    const val DAY_QUEST = "day_quest"

    fun activityDetail(id: String) = "activity_detail/$id"
    fun manageActivity(id: String) = "manage_activity/$id"
    fun editActivity(id: String) = "edit_activity/$id"
    fun hostProfile(id: String) = "host_profile/$id"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTab(OutsyRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "tab_home"),
    BottomTab(OutsyRoutes.DISCOVER, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore, "tab_discover"),
    BottomTab(OutsyRoutes.IM_FREE, "I'm Free", Icons.Rounded.AutoAwesome, Icons.Rounded.AutoAwesome, "tab_im_free"),
    BottomTab(OutsyRoutes.PLAY, "Play", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "tab_play"),
    BottomTab(OutsyRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "tab_profile"),
)

@Composable
fun OutsyApp(
    state: OutsyUiState,
    viewModel: OutsyViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (!state.session.isLoggedIn) {
        Box(modifier = Modifier.fillMaxSize()) {
            AuthScreen(
                isLoading = state.isLoading,
                isAppwriteConfigured = state.isAppwriteConfigured,
                authError = state.authError,
                onSignIn = viewModel::signIn,
                onRegister = viewModel::register,
                onContinueDemo = viewModel::enterDemoMode,
                onClearError = viewModel::clearAuthError
            )
            SnackbarHost(hostState = snackbarHostState)
        }
        return
    }

    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(owner, state.session.currentUserId, state.session.isDemoSession) {
        if (!state.session.isDemoSession) {
            owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    kotlinx.coroutines.delay(90_000)
                    viewModel.refreshInForeground()
                }
            }
        }
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    // Show the planner during navigation restoration.
    val currentRoute = backStackEntry?.destination?.route ?: OutsyRoutes.IM_FREE
    val showBottomBar = currentRoute == OutsyRoutes.CREATE || currentRoute == OutsyRoutes.DAY_QUEST || currentRoute in bottomTabs.map { it.route }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route || (currentRoute == OutsyRoutes.DAY_QUEST && tab.route == OutsyRoutes.IM_FREE)
                        NavigationBarItem(
                            selected = selected,
                            alwaysShowLabel = true,
                            onClick = {
                                if (currentRoute == OutsyRoutes.DAY_QUEST && tab.route == OutsyRoutes.IM_FREE) {
                                    if (!navController.popBackStack(OutsyRoutes.IM_FREE, false)) navigateTab(navController, OutsyRoutes.IM_FREE)
                                } else navigateTab(navController, tab.route)
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OutsyNavyDeep,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = OutsyLime
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = OutsyRoutes.IM_FREE,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(OutsyRoutes.HOME) {
                HomeScreen(
                    state = state,
                    onCity = { city ->
                        viewModel.updateDiscoverFilter { pk.outsy.app.domain.model.DiscoverFilter(city = city.ifBlank { "All Cities" }) }
                        navigateTab(navController, OutsyRoutes.DISCOVER)
                    },
                    onOpenImFree = { navigateTab(navController, OutsyRoutes.IM_FREE) },
                    onOpenDiscover = { viewModel.resetDiscoverFilter(); navigateTab(navController, OutsyRoutes.DISCOVER) },
                    onSelectGroup = { group ->
                        viewModel.resetDiscoverFilter()
                        viewModel.selectDiscoverGroup(group)
                        navigateTab(navController, OutsyRoutes.DISCOVER)
                    },
                    onOpenActivity = { id -> navController.navigate(OutsyRoutes.activityDetail(id)) },
                    onToggleSave = viewModel::toggleSaveActivity,
                    onOpenNotifications = { navController.navigate(OutsyRoutes.NOTIFICATIONS) },
                    onOpenFriends = { navController.navigate(OutsyRoutes.FRIENDS) },
                    onOpenProfile = { navigateTab(navController, OutsyRoutes.PROFILE) }
                )
            }

            composable(OutsyRoutes.DISCOVER) {
                DiscoverScreen(
                    state = state,
                    onUpdateFilter = viewModel::updateDiscoverFilter,
                    onSelectCategory = viewModel::selectDiscoverCategory,
                    onSelectGroup = viewModel::selectDiscoverGroup,
                    onResetFilter = viewModel::resetDiscoverFilter,
                    onRefresh = viewModel::refreshListings,
                    onDetectLocation = { viewModel.detectCityFromLocation(false) },
                    onOpenActivity = { id -> navController.navigate(OutsyRoutes.activityDetail(id)) },
                    onToggleSave = viewModel::toggleSaveActivity,
                    onOpenCreate = { navigateTab(navController, OutsyRoutes.CREATE) }
                )
            }

            composable(OutsyRoutes.IM_FREE) {
                ImFreeScreen(
                    state = state,
                    onUpdateQuery = viewModel::updateImFreeQuery,
                    onGenerateRecommendations = viewModel::generateRecommendations,
                    onRefreshListings = viewModel::refreshListings,
                    onNextRecommendation = viewModel::nextRecommendation,
                    onTryActivity = { id ->
                        val existing = state.visibleActivities.firstOrNull { it.id == id }
                        if (existing != null) {
                            navController.navigate(OutsyRoutes.activityDetail(id))
                        } else {
                            navigateTab(navController, OutsyRoutes.CREATE)
                        }
                    },
                    onSaveActivity = viewModel::toggleSaveActivity,
                    onFindPeople = { category ->
                        viewModel.updateDiscoverFilter { pk.outsy.app.domain.model.DiscoverFilter(group = category.group, city = state.imFreeQuery.city.ifBlank { "All Cities" }) }
                        navigateTab(navController, OutsyRoutes.DISCOVER)
                    },
                    onExploreSimilar = { category ->
                        viewModel.updateDiscoverFilter { pk.outsy.app.domain.model.DiscoverFilter(category = category, city = state.imFreeQuery.city.ifBlank { "All Cities" }) }
                        navigateTab(navController, OutsyRoutes.DISCOVER)
                    },
                    onDetectLocation = { viewModel.detectCityFromLocation(true) },
                    onOpenDayQuest = { navController.navigate(OutsyRoutes.DAY_QUEST) }
                )
            }

            composable(OutsyRoutes.PLAY) {
                pk.outsy.app.ui.screens.PlayScreen(state,
                    open = { navController.navigate(OutsyRoutes.activityDetail(it)) },
                    host = { navController.navigate(OutsyRoutes.CREATE) },
                    plan = { query ->
                        viewModel.updateImFreeQuery { query }
                        navigateTab(navController, OutsyRoutes.IM_FREE)
                    })
            }

            composable(OutsyRoutes.CREATE) { createEntry ->
                CreateActivityScreen(
                    defaultCity = state.currentUser.city,
                    publishing = state.isLoading,
                    onPublish = { existingId, title, cat, desc, date, time, city, venue, maxP, skill, cost, dur, energy, outdoor, solo, imageUri ->
                        viewModel.publishActivity(
                            existingId = existingId,
                            title = title,
                            category = cat,
                            description = desc,
                            date = date,
                            time = time,
                            city = city,
                            venue = venue,
                            maxParticipants = maxP,
                            skillLevel = skill,
                            estimatedCostPkr = cost,
                            durationMinutes = dur,
                            energyLevel = energy,
                            isOutdoor = outdoor, soloFriendly = solo,
                            imageUri = imageUri,
                            onSaved = { id ->
                                if (navController.currentBackStackEntry == createEntry) {
                                    navController.navigate(OutsyRoutes.activityDetail(id)) {
                                        popUpTo(OutsyRoutes.CREATE) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }
                )
            }

            composable(OutsyRoutes.DAY_QUEST) {
                DayQuestScreen(
                    state = state,
                    onSubmitAssessment = viewModel::submitDayQuestAssessment,
                    onSubmitQuest = viewModel::submitDayQuestQuest,
                    onSubmitTeamMission = viewModel::submitDayQuestTeamContribution
                )
            }

            composable(OutsyRoutes.PROFILE) {
                ProfileScreen(
                    state = state,
                    onOpenActivity = { id -> navController.navigate(OutsyRoutes.activityDetail(id)) },
                    onManageActivity = { id -> navController.navigate(OutsyRoutes.manageActivity(id)) },
                    onToggleSave = viewModel::toggleSaveActivity,
                    onOpenNotifications = { navController.navigate(OutsyRoutes.NOTIFICATIONS) },
                    onUpdateProfile = viewModel::updateProfile,
                    onToggleDarkTheme = viewModel::toggleDarkTheme,
                    onToggleShareLocation = viewModel::toggleShareLocation,
                    onUnblockUser = viewModel::unblockUser,
                    onSubmitFeedback = viewModel::submitFeedback,
                    onFriends = { navController.navigate(OutsyRoutes.FRIENDS) },
                    onPoints = { navController.navigate(OutsyRoutes.DAY_QUEST) },
                    onLogout = viewModel::logout
                )
            }

            composable(
                route = OutsyRoutes.ACTIVITY_DETAIL,
                arguments = listOf(navArgument("activityId") { type = NavType.StringType })
            ) { entry ->
                val activityId = entry.arguments?.getString("activityId") ?: ""
                val activity = state.visibleActivities.firstOrNull { it.id == activityId }
                ActivityDetailScreen(
                    activity = activity,
                    state = state,
                    onBack = { navController.popBackStack() },
                    onToggleSave = viewModel::toggleSaveActivity,
                    onJoinInstant = viewModel::joinActivityInstant,
                    onWithdraw = viewModel::withdraw,
                    onRequestJoin = viewModel::requestToJoin,
                    onLeaveActivity = viewModel::leaveActivity,
                    onOpenManage = { id -> navController.navigate(OutsyRoutes.manageActivity(id)) },
                    onOpenProfile = { uid -> navController.navigate(OutsyRoutes.hostProfile(uid)) },
                    onReportActivity = { id, reason, details ->
                        viewModel.submitReport("activity", id, reason, details)
                    },
                    onBlockHost = { uid, name ->
                        viewModel.blockUser(uid, name)
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = OutsyRoutes.MANAGE_ACTIVITY,
                arguments = listOf(navArgument("activityId") { type = NavType.StringType })
            ) { entry ->
                val activityId = entry.arguments?.getString("activityId") ?: ""
                val activity = state.visibleActivities.firstOrNull { it.id == activityId }
                ManageActivityScreen(
                    activity = activity,
                    state = state,
                    onBack = { navController.popBackStack() },
                    onEditActivity = { id -> navController.navigate(OutsyRoutes.editActivity(id)) },
                    onCancelActivity = viewModel::cancelActivity,
                    onResolveRequest = viewModel::resolveJoinRequest,
                    onRemoveParticipant = viewModel::removeParticipant
                )
            }

            composable(
                route = OutsyRoutes.EDIT_ACTIVITY,
                arguments = listOf(navArgument("activityId") { type = NavType.StringType })
            ) { entry ->
                val activityId = entry.arguments?.getString("activityId") ?: ""
                val activity = state.visibleActivities.firstOrNull { it.id == activityId }
                if (activity == null || activity.hostId != state.currentUser.id) {
                    androidx.compose.material3.TextButton(onClick = { navController.popBackStack() }) { Text("Activity unavailable · Go back") }
                    return@composable
                }
                CreateActivityScreen(
                    defaultCity = state.currentUser.city,
                    publishing = state.isLoading,
                    editingActivity = activity,
                    onBack = { navController.popBackStack() },
                    onPublish = { existingId, title, cat, desc, date, time, city, venue, maxP, skill, cost, dur, energy, outdoor, solo, imageUri ->
                        viewModel.publishActivity(
                            existingId = existingId,
                            title = title,
                            category = cat,
                            description = desc,
                            date = date,
                            time = time,
                            city = city,
                            venue = venue,
                            maxParticipants = maxP,
                            skillLevel = skill,
                            estimatedCostPkr = cost,
                            durationMinutes = dur,
                            energyLevel = energy,
                            isOutdoor = outdoor, soloFriendly = solo,
                            imageUri = imageUri,
                            onSaved = { if (navController.currentBackStackEntry == entry) navController.popBackStack() }
                        )
                    }
                )
            }

            composable(
                route = OutsyRoutes.HOST_PROFILE,
                arguments = listOf(navArgument("userId") { type = NavType.StringType })
            ) { entry ->
                val userId = entry.arguments?.getString("userId") ?: ""
                HostProfileScreen(
                    userId = userId,
                    state = state,
                    onBack = { navController.popBackStack() },
                    onOpenActivity = { id -> navController.navigate(OutsyRoutes.activityDetail(id)) },
                    onToggleSave = viewModel::toggleSaveActivity,
                    onReportUser = { uid, reason, details ->
                        viewModel.submitReport("user", uid, reason, details)
                    },
                    onBlockUser = viewModel::blockUser
                )
            }

            composable(OutsyRoutes.FRIENDS) {
                pk.outsy.app.ui.screens.FriendsScreen(state,
                    onBack = { navController.popBackStack() },
                    openActivity = { navController.navigate(OutsyRoutes.activityDetail(it)) },
                    toggleSave = viewModel::toggleSaveActivity,
                    block = viewModel::blockUser)
            }
            composable(OutsyRoutes.NOTIFICATIONS) {
                NotificationsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onMarkRead = viewModel::markNotificationRead,
                    onMarkAllRead = viewModel::markAllNotificationsRead,
                    onOpenActivity = { id -> navController.navigate(if (state.hostedActivities.any { it.id == id }) OutsyRoutes.manageActivity(id) else OutsyRoutes.activityDetail(id)) }
                )
            }
        }
    }
}

private fun navigateTab(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
