package pk.outsy.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "outsy_prefs")

data class UserSessionPrefs(
    val isLoggedIn: Boolean = false,
    val isDemoSession: Boolean = false,
    val currentUserId: String = DemoSeedData.demoCurrentUser.id,
    val accessToken: String = "",
    val selectedCity: String = "Lahore",
    val darkThemeEnabled: Boolean = false,
    val shareLocationEnabled: Boolean = false,
    val isDemoSeeded: Boolean = false
)

class UserPreferencesManager(private val context: Context) {

    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val IS_DEMO_SESSION = booleanPreferencesKey("is_demo_session")
        val CURRENT_USER_ID = stringPreferencesKey("current_user_id")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val SELECTED_CITY = stringPreferencesKey("selected_city")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SHARE_LOCATION = booleanPreferencesKey("share_location")
        val DEMO_SEEDED = booleanPreferencesKey("demo_seeded")
    }

    val sessionPrefs: Flow<UserSessionPrefs> = context.dataStore.data.map { prefs ->
        UserSessionPrefs(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            isDemoSession = prefs[Keys.IS_DEMO_SESSION] ?: false,
            currentUserId = prefs[Keys.CURRENT_USER_ID] ?: DemoSeedData.demoCurrentUser.id,
            accessToken = prefs[Keys.ACCESS_TOKEN] ?: "",
            selectedCity = prefs[Keys.SELECTED_CITY] ?: "Lahore",
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: false,
            shareLocationEnabled = prefs[Keys.SHARE_LOCATION] ?: false,
            isDemoSeeded = prefs[Keys.DEMO_SEEDED] ?: false
        )
    }

    suspend fun saveSession(
        userId: String,
        accessToken: String,
        isDemo: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.IS_DEMO_SESSION] = isDemo
            prefs[Keys.CURRENT_USER_ID] = userId
            prefs[Keys.ACCESS_TOKEN] = accessToken
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
            prefs[Keys.IS_DEMO_SESSION] = false
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.CURRENT_USER_ID)
            prefs.remove(Keys.SHARE_LOCATION)
        }
    }

    suspend fun setSelectedCity(city: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_CITY] = city
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setShareLocation(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHARE_LOCATION] = enabled
        }
    }

    suspend fun resetDemoSeeded() {
        context.dataStore.edit { it.remove(Keys.DEMO_SEEDED) }
    }

    suspend fun markDemoSeeded() {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEMO_SEEDED] = true
        }
    }
}
