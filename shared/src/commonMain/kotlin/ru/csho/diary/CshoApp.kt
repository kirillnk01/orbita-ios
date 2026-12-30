package ru.csho.diary

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ru.csho.diary.core.Notifications
import ru.csho.diary.data.demo.DemoManager
import ru.csho.diary.data.local.AccountStore
import ru.csho.diary.data.local.CshoDatabase
import ru.csho.diary.data.local.DatabaseFactory
import ru.csho.diary.data.remote.AccountHolder
import ru.csho.diary.data.remote.NetworkFactory
import ru.csho.diary.data.repo.AnnouncementsRepository
import ru.csho.diary.data.repo.AuthRepository
import ru.csho.diary.data.repo.BackupRepository
import ru.csho.diary.data.repo.DiaryRepository
import ru.csho.diary.data.repo.NetworkMonitor
import ru.csho.diary.data.repo.NotesRepository
import ru.csho.diary.data.settings.SettingsRepository
import ru.csho.diary.work.WorkScheduler

object AppGraph {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var db: CshoDatabase
        private set
    lateinit var accountStore: AccountStore
        private set
    lateinit var network: NetworkMonitor
        private set
    lateinit var networkFactory: NetworkFactory
        private set
    lateinit var settings: SettingsRepository
        private set
    lateinit var auth: AuthRepository
        private set
    lateinit var diary: DiaryRepository
        private set
    lateinit var notes: NotesRepository
        private set
    lateinit var backup: BackupRepository
        private set
    lateinit var demo: DemoManager
        private set
    lateinit var announcements: AnnouncementsRepository
        private set

    private var initialized = false

    fun init() {
        if (initialized) return
        initialized = true
        db = DatabaseFactory.build()
        accountStore = AccountStore(db)
        network = NetworkMonitor()
        networkFactory = NetworkFactory()
        settings = SettingsRepository()
        auth = AuthRepository(accountStore, networkFactory.api, networkFactory)
        diary = DiaryRepository(db, networkFactory.api, auth, network)
        notes = NotesRepository(db, auth)
        backup = BackupRepository(db, auth, settings)
        demo = DemoManager(db, accountStore, auth, settings)
        announcements = AnnouncementsRepository()
        Notifications.createChannels()
        runCatching { ru.csho.diary.data.remote.DebugLogManager.cleanupOldLogs() }

        scope.launch {
            runCatching { auth.bootstrap() }
            runCatching { settings.clearLegacyDemoTokens() }
            runCatching { demo.restoreOnStart() }
            runCatching { diary.loadSyncState() }
        }
        scope.launch {
            auth.activeAccount.collect { account ->
                if (account != null) AccountHolder.account = account
            }
        }
        WorkScheduler.scheduleAll()
    }

    fun launch(block: suspend CoroutineScope.() -> Unit) {
        scope.launch(block = block)
    }

    fun isInitialized(): Boolean = initialized
}
