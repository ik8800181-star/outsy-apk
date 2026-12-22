package pk.outsy.app.data.remote

import android.content.Context
import pk.outsy.app.BuildConfig
import io.appwrite.Client
import io.appwrite.services.Account
import io.appwrite.services.TablesDB
import io.appwrite.services.Storage

/**
 * Appwrite client configuration.
 *
 * Set APPWRITE_ENDPOINT and APPWRITE_PROJECT_ID in .env (or your CI secrets).
 * Never put an Appwrite server API key in the Android app.
 */
object AppwriteConfig {
    val endpoint: String
        get() = BuildConfig.APPWRITE_ENDPOINT.trim().trimEnd('/')

    val projectId: String
        get() = BuildConfig.APPWRITE_PROJECT_ID.trim()

    val isConfigured: Boolean
        get() = endpoint.startsWith("https://") &&
            !endpoint.contains("YOUR_APPWRITE", ignoreCase = true) &&
            projectId.isNotBlank() &&
            !projectId.contains("YOUR_APPWRITE", ignoreCase = true)
}

/**
 * A single SDK client is shared so Appwrite's Android session persistence
 * remains consistent across app launches.
 */
object AppwriteClientProvider {
    @Volatile private var initialized = false

    lateinit var client: Client
        private set
    lateinit var account: Account
        private set
    lateinit var tablesDB: TablesDB
        private set
    lateinit var storage: Storage
        private set

    @Synchronized
    fun initialize(context: Context): Boolean {
        if (!AppwriteConfig.isConfigured) return false
        if (initialized) return true

        client = Client(context.applicationContext)
            .setEndpoint(AppwriteConfig.endpoint)
            .setProject(AppwriteConfig.projectId)

        account = Account(client)
        tablesDB = TablesDB(client)
        storage = Storage(client)
        initialized = true
        return true
    }

    fun isInitialized(): Boolean = initialized
}
