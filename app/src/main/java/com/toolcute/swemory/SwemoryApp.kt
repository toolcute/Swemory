package com.toolcute.swemory

import android.app.Application
import android.content.Context
import com.toolcute.swemory.data.AppDatabase
import com.toolcute.swemory.data.MemoryRepository
import com.toolcute.swemory.data.Prefs
import com.toolcute.swemory.data.social.SocialRepository
import com.toolcute.swemory.util.LocationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase = AppDatabase.get(appContext)
    val prefs = Prefs(appContext)
    val repository = MemoryRepository(appContext, database.memoryDao(), prefs)
    val location = LocationHelper(appContext)
    val social = SocialRepository(prefs)
    val filesDir = appContext.filesDir

    init {
        if (!prefs.isSpaceMigrated()) {
            // Never block the first frame on a database update. Room invalidates
            // the account-scoped flow as soon as the rows are reassigned.
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { database.memoryDao().reassignOwner("cute", prefs.firstSpaceKey()) }
                prefs.markSpaceMigrated()
            }
        }
    }
}

class SwemoryApp : Application() {
    lateinit var container: AppContainer
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
