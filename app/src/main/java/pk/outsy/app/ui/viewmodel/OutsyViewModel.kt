package pk.outsy.app.ui.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.location.Geocoder
import pk.outsy.app.domain.search.PlaceSearch
import pk.outsy.app.domain.recommendation.FreeTimePlans
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import pk.outsy.app.data.local.BlockedUserEntity
import pk.outsy.app.data.local.DemoSeedData
import pk.outsy.app.data.local.UserSessionPrefs
import pk.outsy.app.data.repository.AuthResult
import pk.outsy.app.data.repository.OutsyRepository
import pk.outsy.app.domain.model.ActivityCategory
import pk.outsy.app.domain.model.ActivityGroup
import pk.outsy.app.domain.model.ActivityMember
import pk.outsy.app.domain.model.ActivityRecommendation
import pk.outsy.app.domain.model.DiscoverFilter
import pk.outsy.app.domain.model.EnergyLevel
import pk.outsy.app.domain.model.EnvironmentType
import pk.outsy.app.domain.model.ImFreeQuery
import pk.outsy.app.domain.model.JoinRequest
import pk.outsy.app.domain.model.JoinRequestStatus
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.domain.model.OutsyNotification
import pk.outsy.app.domain.model.SkillLevel
import pk.outsy.app.domain.model.SocialPreference
import pk.outsy.app.domain.model.UserProfile
import pk.outsy.app.domain.recommendation.RecommendationProvider
import pk.outsy.app.domain.quest.AdaptiveQuestEngine
import pk.outsy.app.domain.quest.DayQuestCatalog
import pk.outsy.app.domain.quest.DayQuestUserState
import pk.outsy.app.domain.quest.QuestSubmission
import pk.outsy.app.domain.quest.RuleBasedQuestEvaluator
import pk.outsy.app.domain.quest.SkillAssessmentEngine
import pk.outsy.app.domain.quest.UserSkillProgress
import pk.outsy.app.domain.quest.QuestRecommendation
import pk.outsy.app.domain.recommendation.RuleBasedRecommendationEngine
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

data class OutsyUiState(
    val isLoading: Boolean = false,
    val session: UserSessionPrefs = UserSessionPrefs(),
    val isAppwriteConfigured: Boolean = false,
    val currentUser: UserProfile = DemoSeedData.demoCurrentUser,
    val allProfiles: List<UserProfile> = emptyList(),
    val activities: List<OutsyActivity> = emptyList(),
    val savedActivityIds: Set<String> = emptySet(),
    val members: List<ActivityMember> = emptyList(),
    val joinRequests: List<JoinRequest> = emptyList(),
    val notifications: List<OutsyNotification> = emptyList(),
    val blockedUsers: List<BlockedUserEntity> = emptyList(),
    val discoverFilter: DiscoverFilter = DiscoverFilter(),
    val imFreeQuery: ImFreeQuery = ImFreeQuery.eventSearchDefaults(),
    val recommendations: List<ActivityRecommendation> = emptyList(),
    val activeRecommendationIndex: Int = 0,
    val authError: String? = null,
    val statusMessage: String? = null,
    val dayQuestState: DayQuestUserState = DayQuestUserState(),
    val dayQuestRecommendations: List<QuestRecommendation> = emptyList()
) {
    val unreadNotificationCount: Int
        get() = notifications.count { !it.isRead }

    val blockedUserIds: Set<String>
        get() = blockedUsers.map { it.userId }.toSet()

    val visibleActivities: List<OutsyActivity>
        get() = activities.filter { it.hostId !in blockedUserIds && it.isDemo == session.isDemoSession }

    val joinedActivityIds: Set<String>
        get() = members.filter { it.userId == currentUser.id }.map { it.activityId }.toSet()

    val hostedActivities: List<OutsyActivity>
        get() = visibleActivities.filter { it.hostId == currentUser.id }

    val joinedActivities: List<OutsyActivity>
        get() = visibleActivities.filter { it.id in joinedActivityIds && it.hostId != currentUser.id }

    val savedActivities: List<OutsyActivity>
        get() = visibleActivities.filter { it.id in savedActivityIds }

    val filteredDiscoverActivities: List<OutsyActivity>
        get() = visibleActivities.filter { act ->
            val q = discoverFilter.query.trim()
            val matchesQuery = pk.outsy.app.domain.search.ActivitySearch.matches(act, q)

            val matchesCat = discoverFilter.category == null || act.category == discoverFilter.category
            val matchesGroup = discoverFilter.group == null || act.category.group == discoverFilter.group
            val matchesCity = PlaceSearch.matches(act.city, act.venue, discoverFilter.city)
            val matchesDate = FreeTimePlans.matchesDate(act, discoverFilter.dateFilter)
            val matchesBudget = discoverFilter.maxBudgetPkr == null ||
                act.estimatedCostPkr <= discoverFilter.maxBudgetPkr
            val matchesSkill = discoverFilter.skillLevel == null ||
                discoverFilter.skillLevel == SkillLevel.ALL_LEVELS ||
                act.skillLevel == discoverFilter.skillLevel ||
                act.skillLevel == SkillLevel.ALL_LEVELS
            val matchesEnv = when (discoverFilter.environmentType) {
                EnvironmentType.INDOOR -> !act.isOutdoor
                EnvironmentType.OUTDOOR -> act.isOutdoor
                EnvironmentType.EITHER -> true
            }

            !act.isCancelled && !FreeTimePlans.past(act) &&
                matchesQuery && matchesCat && matchesGroup && matchesCity &&
                matchesDate && matchesBudget && matchesSkill && matchesEnv
        }
}

class OutsyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OutsyRepository(application.applicationContext)
    private val recommendationProvider = RuleBasedRecommendationEngine()
    val demoRequested = mutableStateOf(false)

    private val _localState = MutableStateFlow(LocalUiHolders())
    private val _dayQuestState = MutableStateFlow(DayQuestUserState())

    private data class LocalUiHolders(
        val isLoading: Boolean = false,
        val discoverFilter: DiscoverFilter = DiscoverFilter(),
        val imFreeQuery: ImFreeQuery = ImFreeQuery.eventSearchDefaults(),
        val recommendations: List<ActivityRecommendation> = emptyList(),
        val activeRecommendationIndex: Int = 0,
        val authError: String? = null,
        val statusMessage: String? = null,
        val sessionOverride: UserSessionPrefs? = null
    )

    // Emit an initial snapshot immediately. Without this, combine waits for every
    // repository/DataStore/Room flow before publishing local auth transitions such
    // as Continue in Demo Mode. That can leave the auth screen stuck indefinitely
    // when one upstream flow is delayed (notably in cold start and Robolectric).
    private val coreDataFlow = combine(
        repository.sessionPrefs,
        repository.activities,
        repository.profiles,
        repository.savedActivityIds,
        repository.members
    ) { session, activities, profiles, savedIds, members ->
        CoreDataBundle(session, activities, profiles, savedIds, members)
    }.onStart {
        emit(CoreDataBundle(UserSessionPrefs(), emptyList(), emptyList(), emptySet(), emptyList()))
    }

    private val socialDataFlow = combine(
        repository.joinRequests,
        repository.notifications,
        repository.blockedUsers
    ) { requests, notifications, blocked ->
        SocialDataBundle(requests, notifications, blocked)
    }.onStart {
        emit(SocialDataBundle(emptyList(), emptyList(), emptyList()))
    }

    private data class CoreDataBundle(
        val session: UserSessionPrefs,
        val activities: List<OutsyActivity>,
        val profiles: List<UserProfile>,
        val savedIds: Set<String>,
        val members: List<ActivityMember>
    )

    private data class SocialDataBundle(
        val requests: List<JoinRequest>,
        val notifications: List<OutsyNotification>,
        val blocked: List<BlockedUserEntity>
    )

    val uiState: StateFlow<OutsyUiState> = combine(
        coreDataFlow,
        socialDataFlow,
        _localState,
        _dayQuestState
    ) { core, social, local, questState ->
        // Publish successful auth transitions immediately; DataStore remains the source of truth
        // on the next cold start, while its Flow emission may arrive on a later dispatcher turn.
        val effectiveSession = local.sessionOverride ?: core.session
        val currentUser = core.profiles.firstOrNull { it.id == effectiveSession.currentUserId }
            ?: if (effectiveSession.isDemoSession) DemoSeedData.demoCurrentUser.copy(city = effectiveSession.selectedCity)
            else UserProfile(id = effectiveSession.currentUserId, name = "", username = "", city = effectiveSession.selectedCity, bio = "")

        OutsyUiState(
            isLoading = local.isLoading,
            session = effectiveSession,
            isAppwriteConfigured = repository.isAppwriteConfigured,
            currentUser = currentUser,
            allProfiles = core.profiles,
            activities = core.activities,
            savedActivityIds = core.savedIds,
            members = core.members,
            joinRequests = social.requests,
            notifications = social.notifications,
            blockedUsers = social.blocked,
            discoverFilter = local.discoverFilter,
            imFreeQuery = local.imFreeQuery,
            recommendations = local.recommendations,
            activeRecommendationIndex = local.activeRecommendationIndex,
            authError = local.authError,
            statusMessage = local.statusMessage,
            dayQuestState = questState,
            dayQuestRecommendations = AdaptiveQuestEngine().recommendNext(
                quests = DayQuestCatalog.starterQuests,
                progress = questState.skillLevels.map { (skillId, level) ->
                    val relatedQuests = DayQuestCatalog.starterQuests.filter { skillId in it.skillIds }
                    val recentScores = relatedQuests.mapNotNull { questState.questScores[it.id] }
                    UserSkillProgress(
                        userId = core.session.currentUserId,
                        skillId = skillId,
                        level = level,
                        completedQuestCount = relatedQuests.count { it.id in questState.completedQuestIds },
                        averageEvaluationScore = if (recentScores.isEmpty()) 0 else recentScores.average().toInt()
                    )
                },
                completedQuestIds = questState.completedQuestIds,
                availableMinutes = local.imFreeQuery.availableMinutes
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = OutsyUiState()
    )

    init {
        viewModelScope.launch {
            if (repository.sessionPrefs.first().isDemoSession) repository.ensureDemoDataSeeded()
            if (repository.sessionPrefs.first().isLoggedIn) {
                repository.syncFromAppwrite()

                _dayQuestState.value = repository.loadDayQuestState()
            }
            generateRecommendations()
        }
    }

    private fun refreshDayQuestState() {
        viewModelScope.launch { _dayQuestState.value = repository.loadDayQuestState() }
    }

    fun submitDayQuestAssessment(answers: Map<String, Int>) {
        viewModelScope.launch {
            val results = SkillAssessmentEngine().evaluate(DayQuestCatalog.assessmentQuestions, answers)
            val updated = _dayQuestState.value.copy(
                skillLevels = _dayQuestState.value.skillLevels + results.associate { it.skillId to it.estimatedLevel },
                assessmentCompleted = true
            )
            try {
                repository.saveDayQuestState(updated)
                _dayQuestState.value = updated
                _localState.update { it.copy(statusMessage = "Skill assessment saved. Your quests have been adjusted.") }
            } catch (_: Exception) {
                _localState.update { it.copy(statusMessage = "Assessment could not be saved. Please try again.") }
            }
        }
    }

    fun submitDayQuestTeamContribution(roleId: String, contribution: String) {
        if (contribution.isBlank()) {
            _localState.update { it.copy(statusMessage = "Add a short description of your contribution first.") }
            return
        }
        viewModelScope.launch {
            try {
                repository.submitDayQuestTeamContribution(roleId, contribution)
                _localState.update { it.copy(statusMessage = "Team mission contribution submitted.") }
            } catch (_: Exception) {
                _localState.update { it.copy(statusMessage = "Could not submit your contribution. Please try again.") }
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun submitDayQuestQuest(questId: String, checkedCriteria: Set<String>, responseText: String) {
        viewModelScope.launch {
            if (DayQuestCatalog.starterQuests.none { it.id == questId }) return@launch
            if (responseText.isBlank()) {
                _localState.update { it.copy(statusMessage = "Add a short reflection before submitting.") }
                return@launch
            }
            // Checklist selections are self-reported, not verified evidence.
            // Save the response, but do not award a pass, XP or skill progression
            // until an actual quiz evaluator or reviewer verifies the submission.
            val previous = _dayQuestState.value
            val updated = previous.copy(
                questResponses = previous.questResponses + (questId to responseText.trim())
            )
            try {
                repository.saveDayQuestState(updated)
                _dayQuestState.value = updated
                _localState.update {
                    it.copy(statusMessage = "Submission saved. Skill progress and XP are pending verification.")
                }
            } catch (_: Exception) {
                _localState.update {
                    it.copy(statusMessage = "Submission could not be saved. Please try again.")
                }
            }
        }
    }

    /** Immediate, explicitly labelled demo shell while Room/DataStore finish initializing. */
    fun displayState(state: OutsyUiState): OutsyUiState {
        if (!demoRequested.value || state.session.isDemoSession && state.activities.any { it.isDemo }) return state
        val query = state.imFreeQuery
        return state.copy(
            session = state.session.copy(isLoggedIn = true, isDemoSession = true, currentUserId = DemoSeedData.demoCurrentUser.id, accessToken = ""),
            currentUser = DemoSeedData.demoCurrentUser,
            allProfiles = DemoSeedData.demoProfiles,
            activities = DemoSeedData.demoActivities,
            members = DemoSeedData.demoMembers,
            joinRequests = DemoSeedData.demoJoinRequests,
            notifications = DemoSeedData.demoNotifications,
            savedActivityIds = emptySet(),
            blockedUsers = emptyList(),
            recommendations = recommendationProvider.rank(query, DemoSeedData.demoActivities),
            activeRecommendationIndex = 0
        )
    }

    fun clearAuthError() {
        _localState.update { it.copy(authError = null) }
    }

    fun clearStatusMessage() {
        _localState.update { it.copy(statusMessage = null) }
    }

    fun enterDemoMode() {
        demoRequested.value = true
        // Switch the UI immediately. Room/DataStore seeding runs on IO and must
        // not block the auth screen from transitioning to the app shell.
        val previous = uiState.value.session
        val demoUserId = DemoSeedData.demoCurrentUser.id
        _localState.update {
            it.copy(
                isLoading = true,
                authError = null,
                sessionOverride = previous.copy(
                    isLoggedIn = true,
                    isDemoSession = true,
                    currentUserId = demoUserId,
                    accessToken = ""
                ),
            )
        }

        viewModelScope.launch {
            try {
                val demoRecommendations = recommendationProvider.recommend(
                    _localState.value.imFreeQuery,
                    DemoSeedData.demoActivities
                )
                _localState.update {
                    it.copy(recommendations = demoRecommendations, activeRecommendationIndex = 0)
                }
                when (val result = repository.enterDemoMode()) {
                    is AuthResult.Success -> _localState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "Entered Demo Mode with sample activities"
                        )
                    }
                    is AuthResult.Error -> _localState.update {
                        // Demo mode is intentionally usable with bundled sample data.
                        // A local persistence failure must not bounce the user back to
                        // the auth screen after the session override has opened the app.
                        it.copy(
                            isLoading = false,
                            statusMessage = "Demo Mode is open for this session, but its login could not be saved. Your sample session may not persist after closing the app."
                        )
                    }
                }
            } catch (error: Exception) {
                // Keep the in-memory demo session active even if DataStore/Room setup
                // fails. The bundled sample content remains available for this run.
                _localState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Demo Mode is open for this session. Local setup did not finish, so your session may not persist after closing the app."
                    )
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _localState.update { it.copy(authError = "Enter a valid email and password (6+ chars).") }
            return
        }
        viewModelScope.launch {
            _localState.update { it.copy(isLoading = true, authError = null) }
            when (val res = repository.signIn(email.trim(), password)) {
                is AuthResult.Success -> {
                    repository.syncFromAppwrite()

                    refreshDayQuestState()
                    generateRecommendations()
                    _localState.update {
                    it.copy(sessionOverride = null, isLoading = false, statusMessage = "Welcome back to Outsy!")
                    }
                }
                is AuthResult.Error -> _localState.update {
                    it.copy(isLoading = false, authError = res.message)
                }
            }
        }
    }

    fun register(name: String, username: String, city: String, email: String, password: String) {
        if (name.isBlank() || username.isBlank() || city.isBlank() || email.isBlank() || password.length < 8) {
            _localState.update {
                it.copy(authError = "Enter your name, username, city and email. Use at least 8 characters for the password.")
            }
            return
        }
        viewModelScope.launch {
            _localState.update { it.copy(isLoading = true, authError = null) }
            when (val res = repository.register(name, username, PlaceSearch.clean(city), email.trim(), password)) {
                is AuthResult.Success -> {
                    repository.syncFromAppwrite()

                    refreshDayQuestState()
                    generateRecommendations()
                    _localState.update {
                        it.copy(
                            sessionOverride = null,
                            isLoading = false,
                            statusMessage = if (res.mode.name.contains("DEMO")) {
                                "Profile created in local Demo Mode!"
                            } else {
                                "Account created! Welcome to Outsy."
                            }
                        )
                    }
                }
                is AuthResult.Error -> _localState.update {
                    it.copy(isLoading = false, authError = res.message)
                }
            }
        }
    }

    fun logout() {
        demoRequested.value = false
        viewModelScope.launch {
            repository.logout()
            _dayQuestState.value = DayQuestUserState()
            _localState.update { LocalUiHolders(statusMessage = "Signed out") }
        }
    }

    fun updateDiscoverFilter(transform: (DiscoverFilter) -> DiscoverFilter) {
        _localState.update { it.copy(discoverFilter = transform(it.discoverFilter)) }
    }

    fun selectDiscoverCategory(category: ActivityCategory?) {
        _localState.update {
            it.copy(discoverFilter = it.discoverFilter.copy(category = category, group = if (category == null) it.discoverFilter.group else category.group))
        }
    }

    fun selectDiscoverGroup(group: ActivityGroup?) {
        _localState.update {
            it.copy(discoverFilter = it.discoverFilter.copy(group = group, category = null))
        }
    }

    fun refreshInForeground() {
        if (uiState.value.session.isDemoSession || !uiState.value.session.isLoggedIn || _localState.value.isLoading) return
        viewModelScope.launch { repository.syncFromAppwrite() }
    }

    fun refreshListings() {
        if (_localState.value.isLoading || uiState.value.session.isDemoSession) return
        viewModelScope.launch {
            _localState.update { it.copy(isLoading = true) }
            try {
                repository.refreshListings()
                _localState.update { it.copy(statusMessage = "Listings refreshed") }
            } catch (_: Exception) {
                _localState.update { it.copy(statusMessage = "Could not refresh. Showing saved results.") }
            } finally {
                _localState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun resetDiscoverFilter() {
        _localState.update { it.copy(discoverFilter = DiscoverFilter()) }
    }

    fun updateImFreeQuery(transform: (ImFreeQuery) -> ImFreeQuery) {
        _localState.update { it.copy(imFreeQuery = transform(it.imFreeQuery), recommendations = emptyList(), activeRecommendationIndex = 0) }
    }

    fun generateRecommendations() {
        viewModelScope.launch {
            val query = _localState.value.imFreeQuery
            val snapshot = uiState.value
            val recs = recommendationProvider.rankForWindow(query, snapshot.visibleActivities)
            _localState.update {
                if (it.imFreeQuery == query) it.copy(recommendations = recs, activeRecommendationIndex = 0) else it
            }
        }
    }

    fun nextRecommendation() {
        _localState.update { state ->
            if (state.recommendations.isEmpty()) state
            else state.copy(
                activeRecommendationIndex = if (state.recommendations.size == 1) 0 else
                    (state.activeRecommendationIndex + 1) % state.recommendations.size
            )
        }
    }

    fun toggleSaveActivity(activityId: String) {
        viewModelScope.launch {
            val isSaved = activityId in uiState.value.savedActivityIds
            try {
                repository.toggleSaveActivity(activityId, isSaved)
                _localState.update {
                    it.copy(statusMessage = if (isSaved) "Removed from saved" else "Saved to your list")
                }
            } catch (_: Exception) {
                _localState.update { it.copy(statusMessage = "Could not update saved activities. Please try again.") }
            }
        }
    }

    private val pendingActions = mutableSetOf<String>()

    fun joinActivityInstant(activity: OutsyActivity) {
        if (!pendingActions.add(activity.id)) return
        viewModelScope.launch {
            try {
                repository.joinActivityInstant(activity, uiState.value.currentUser)
                _localState.update { it.copy(statusMessage = "You joined ${activity.title}!") }
            } catch (error: Exception) {
                _localState.update { it.copy(statusMessage = error.localizedMessage ?: "Could not join this activity.") }
            } finally {
                pendingActions.remove(activity.id)
            }
        }
    }

    fun requestToJoin(activity: OutsyActivity, note: String) {
        if (!pendingActions.add(activity.id)) return
        viewModelScope.launch {
            try {
                repository.requestToJoin(activity, uiState.value.currentUser, note)
                _localState.update { it.copy(statusMessage = if (activity.spotsLeft == 0) "Waitlist request sent to ${activity.hostName}" else "Join request sent to ${activity.hostName}") }
            } catch (error: Exception) {
                _localState.update { it.copy(statusMessage = error.localizedMessage ?: "Could not send your join request.") }
            } finally {
                pendingActions.remove(activity.id)
            }
        }
    }

    fun withdraw(request: JoinRequest) {
        viewModelScope.launch {
            val message = try { repository.withdraw(request); "Request withdrawn" }
                catch (_: Exception) { "Could not withdraw. Refresh and check the request." }
            _localState.update { it.copy(statusMessage = message) }
        }
    }

    fun leaveActivity(activity: OutsyActivity) {
        viewModelScope.launch {
            try {
                repository.leaveActivity(activity, uiState.value.currentUser.id)
                _localState.update { it.copy(statusMessage = "You left ${activity.title}") }
            } catch (error: Exception) {
                _localState.update { it.copy(statusMessage = error.localizedMessage ?: "Could not leave this activity.") }
            }
        }
    }

    fun publishActivity(
        existingId: String? = null,
        title: String,
        category: ActivityCategory,
        description: String,
        date: String,
        time: String,
        city: String,
        venue: String,
        maxParticipants: Int,
        skillLevel: SkillLevel,
        estimatedCostPkr: Int,
        durationMinutes: Int,
        energyLevel: EnergyLevel,
        isOutdoor: Boolean,
        soloFriendly: Boolean,
        imageUri: Uri?,
        onSaved: (String) -> Unit = {}
    ) {
        if (_localState.value.isLoading) return
        viewModelScope.launch {
            _localState.update { it.copy(isLoading = true) }
            val user = uiState.value.currentUser
            val existing = existingId?.let { id -> uiState.value.activities.firstOrNull { it.id == id } }
            if (existingId != null && (existing == null || existing.hostId != user.id)) {
                _localState.update { it.copy(isLoading = false, statusMessage = "This activity cannot be edited.") }
                return@launch
            }
            val uploadedImage = try {
                if (imageUri != null) repository.uploadImageIfRemote("activity-images", imageUri, user.id)
                else existing?.imageUrl
            } catch (_: Exception) {
                _localState.update { it.copy(isLoading = false, statusMessage = "Image upload failed. Please try again before publishing.") }
                return@launch
            }

            val activity = OutsyActivity(
                id = existing?.id ?: "act_${UUID.randomUUID().toString().take(8)}",
                title = title.trim(),
                category = category,
                description = description.trim(),
                date = date.trim(),
                time = time.trim(),
                venue = venue.trim(),
                city = PlaceSearch.clean(city),
                hostId = existing?.hostId ?: user.id,
                hostName = existing?.hostName ?: user.name,
                hostUsername = existing?.hostUsername ?: user.username,
                hostAvatarUrl = existing?.hostAvatarUrl ?: user.avatarUrl,
                maxParticipants = maxParticipants.coerceAtLeast(2),
                currentParticipants = existing?.currentParticipants ?: 1,
                skillLevel = skillLevel,
                estimatedCostPkr = estimatedCostPkr.coerceAtLeast(0),
                durationMinutes = durationMinutes.coerceAtLeast(15),
                energyLevel = energyLevel,
                isOutdoor = isOutdoor,
                isSoloFriendly = soloFriendly,
                imageUrl = uploadedImage,
                isDemo = uiState.value.session.isDemoSession,
                createdAtEpochMs = existing?.createdAtEpochMs ?: System.currentTimeMillis(),
                isCancelled = existing?.isCancelled ?: false
            )
            val result = repository.saveOrUpdateActivity(activity, isEdit = existing != null)
            _localState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (result.isSuccess) {
                        if (existing != null) "Activity updated!" else "Activity published to Discover!"
                    } else {
                        "Could not sync activity. Please check your connection and try again."
                    }
                )
            }
            if (result.isSuccess) onSaved(activity.id)
        }
    }

    fun cancelActivity(activity: OutsyActivity) {
        viewModelScope.launch {
            try {
                repository.cancelActivity(activity)
                _localState.update { it.copy(statusMessage = "${activity.title} cancelled") }
            } catch (error: Exception) {
                _localState.update { it.copy(statusMessage = error.localizedMessage ?: "Could not cancel this activity.") }
            }
        }
    }

    fun resolveJoinRequest(request: JoinRequest, activity: OutsyActivity, accept: Boolean) {
        viewModelScope.launch {
            try {
                repository.resolveJoinRequest(request, activity, accept)
                _localState.update {
                    it.copy(statusMessage = if (accept) "${request.requesterName} accepted" else "Request declined")
                }
            } catch (error: Exception) {
                _localState.update { it.copy(statusMessage = error.localizedMessage ?: "Could not update this join request.") }
            }
        }
    }

    fun removeParticipant(activity: OutsyActivity, userId: String) {
        viewModelScope.launch {
            try {
                repository.removeParticipant(activity, userId)
                _localState.update { it.copy(statusMessage = "Participant removed") }
            } catch (error: Exception) {
                _localState.update { it.copy(statusMessage = error.localizedMessage ?: "Could not remove this participant.") }
            }
        }
    }

    fun updateProfile(
        name: String,
        username: String,
        city: String,
        bio: String,
        interests: List<String>,
        profilePublic: Boolean,
        shareLocation: Boolean,
        newAvatarUri: Uri? = null
    ) {
        viewModelScope.launch {
            val current = uiState.value.currentUser
            val avatarUrl = try {
                if (newAvatarUri != null) repository.uploadImageIfRemote("avatars", newAvatarUri, current.id)
                else current.avatarUrl
            } catch (_: Exception) {
                _localState.update { it.copy(statusMessage = "Profile image could not be uploaded. Try again.") }
                return@launch
            }
            val updated = current.copy(
                name = name.trim().ifBlank { current.name },
                username = username.trim().lowercase().replace(" ", "_").ifBlank { current.username },
                city = PlaceSearch.clean(city).ifBlank { current.city },
                bio = bio.trim(),
                interests = interests,
                profilePublic = profilePublic,
                shareLocation = shareLocation,
                avatarUrl = avatarUrl
            )
            try {
                repository.updateProfile(updated)

                _localState.update { it.copy(statusMessage = "Profile saved") }
            } catch (_: Exception) {
                _localState.update { it.copy(statusMessage = "Could not sync your profile. Check your connection and retry.") }
            }
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(enabled) }
    }

    fun toggleShareLocation(enabled: Boolean) {
        viewModelScope.launch {
            try {
                repository.updateProfile(uiState.value.currentUser.copy(shareLocation = enabled))
            } catch (_: Exception) {
                _localState.update { it.copy(statusMessage = "Could not sync the location setting. Please retry.") }
            }
        }
    }

    private fun performAction(
        failure: String,
        success: String? = null,
        operation: suspend () -> Unit
    ) {
        viewModelScope.launch {
            try {
                operation()
                if (success != null) _localState.update { it.copy(statusMessage = success) }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _localState.update { it.copy(statusMessage = failure) }
            }
        }
    }

    fun markNotificationRead(id: String) =
        performAction("Read status could not sync.") { repository.markNotificationRead(id) }

    fun markAllNotificationsRead() =
        performAction("Some read receipts could not sync.") { repository.markAllNotificationsRead() }

    fun blockUser(userId: String, userName: String) =
        performAction("Could not sync this block. Check your connection.", "Blocked $userName") {
            repository.blockUser(userId, userName)
        }

    fun unblockUser(userId: String) =
        performAction("Could not unblock this user. Please retry.", "User unblocked") {
            repository.unblockUser(userId)
        }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) =
        performAction("Could not send this report. Please retry.",
            if (uiState.value.session.isDemoSession) "Sample report saved on this phone." else "Report sent for review.") {
            repository.submitReport(uiState.value.currentUser.id, targetType, targetId, reason, details)
        }

    fun submitFeedback(rating: Int, message: String) =
        performAction("Could not send feedback. Please retry.",
            if (uiState.value.session.isDemoSession) "Demo feedback saved on this phone." else "Thanks for your feedback!") {
            repository.submitFeedback(uiState.value.currentUser.id, rating, message)
        }

    @SuppressLint("MissingPermission")
    fun detectCityFromLocation(planner: Boolean) {
        val context = getApplication<Application>().applicationContext
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location == null) {
                    _localState.update {
                        it.copy(statusMessage = "Location unavailable right now — select your city manually.")
                    }
                    return@addOnSuccessListener
                }
                viewModelScope.launch {
                    val cityName = resolveCityName(context, location.latitude, location.longitude)
                    if (!cityName.isNullOrBlank()) {
                        if (planner) updateImFreeQuery { it.copy(city = cityName) }
                        else updateDiscoverFilter { it.copy(city = cityName) }
                    } else {
                        _localState.update {
                            it.copy(statusMessage = "City unavailable. Enter your city manually.")
                        }
                    }
                }
            }
            .addOnFailureListener {
                _localState.update {
                    it.copy(statusMessage = "Could not fetch location — select city manually.")
                }
            }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveCityName(
        context: android.content.Context,
        lat: Double,
        lon: Double
    ): String? = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var result: String? = null
                val latch = java.util.concurrent.CountDownLatch(1)
                geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    result = addresses.firstOrNull()?.locality
                    latch.countDown()
                }
                latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
                result
            } else {
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                addresses?.firstOrNull()?.locality
            }
        } catch (_: Exception) {
            null
        }
    }
}
