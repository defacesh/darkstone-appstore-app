package com.darkstone.appstore

import android.Manifest
import android.os.Bundle
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import com.darkstone.appstore.data.download.ApkDownloader
import com.darkstone.appstore.data.download.DownloadState
import com.darkstone.appstore.data.local.AppSettings
import com.darkstone.appstore.data.local.AppSettingsStore
import com.darkstone.appstore.data.local.IgnoredUpdatesStore
import com.darkstone.appstore.data.local.InstalledAppsProvider
import com.darkstone.appstore.data.local.SelfUpdateChecker
import com.darkstone.appstore.data.local.getInstallSource
import com.darkstone.appstore.data.local.isReleaseNewer
import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.data.model.InstallState
import com.darkstone.appstore.data.readme.ReadmeRepository
import com.darkstone.appstore.data.repository.CatalogRepository
import com.darkstone.appstore.installer.InstallManager
import com.darkstone.appstore.notifications.StoreNotifier
import com.darkstone.appstore.ui.screens.AboutScreen
import com.darkstone.appstore.ui.screens.AppDetailScreen
import com.darkstone.appstore.ui.screens.DiscoverScreen
import com.darkstone.appstore.ui.screens.DownloadsScreen
import com.darkstone.appstore.ui.screens.DarkstoneNavBar
import com.darkstone.appstore.ui.screens.LibraryScreen
import com.darkstone.appstore.ui.screens.SettingsScreen
import com.darkstone.appstore.ui.screens.SetupScreen
import com.darkstone.appstore.ui.screens.StoreTab
import com.darkstone.appstore.ui.components.BrandMark
import com.darkstone.appstore.ui.theme.DarkstoneTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val CATALOG_URL = "https://darkstone-catalog-proxy.darkstone-store.workers.dev/catalog"

private val syncFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM HH:mm", Locale("tr", "TR"))

private fun formatUpdatedAt(raw: String): String {
    if (raw.isBlank()) return "Henüz senkronlanmadı"
    return runCatching {
        Instant.parse(raw)
            .atZone(ZoneId.systemDefault())
            .format(syncFormatter)
    }.getOrDefault(raw)
}

private fun directorySize(dir: File): Long =
    if (!dir.exists()) {
        0L
    } else {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    val pattern = if (index == 0) "%.0f %s" else "%.1f %s"
    return String.format(Locale.getDefault(), pattern, value, units[index])
}

class MainActivity : ComponentActivity() {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
    private val catalogRepo by lazy {
        CatalogRepository(
            client = client,
            cacheDir = File(cacheDir, "catalog"),
            catalogUrl = CATALOG_URL
        )
    }
    private val installedProvider by lazy { InstalledAppsProvider(this) }
    private val selfUpdateChecker by lazy { SelfUpdateChecker(installedProvider) }
    private val downloader by lazy { ApkDownloader(client, File(cacheDir, "apks")) }
    private val installManager by lazy { InstallManager(this) }
    private val readyApkFiles = mutableMapOf<String, File>()
    private val downloadJobs = mutableMapOf<String, Job>()
    private val ignoredUpdatesStore by lazy { IgnoredUpdatesStore(this) }
    private val settingsStore by lazy { AppSettingsStore(this) }
    private val notifier by lazy { StoreNotifier(this) }
    private val notificationGrantedState = mutableStateOf(false)
    private val canInstallPackagesState = mutableStateOf(false)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGrantedState.value = granted
        if (!granted) {
            Toast.makeText(
                this,
                "Bildirimler için izin verilmedi",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    private fun requestNotificationPermissionIfNeeded() {
        if (!hasNotificationPermission()) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    private val readmeRepository by lazy {
        ReadmeRepository(client, File(cacheDir, "readmes"))
    }

    private fun isOnWifiOrEthernet(): Boolean {
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        return hasInternet && (
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        notifier.ensureChannels()
        notificationGrantedState.value = hasNotificationPermission()
        canInstallPackagesState.value = installManager.canInstallApks()

        setContent {
            DarkstoneTheme {
                val appsState = remember { mutableStateOf<List<AppItem>>(emptyList()) }
                val selfUpdateState = remember { mutableStateOf<AppItem?>(null) }
                val selectedAppIdState = remember { mutableStateOf<String?>(null) }
                val queryState = rememberSaveable { mutableStateOf("") }
                val selectedCategoryState = rememberSaveable { mutableStateOf("Tümü") }
                val currentTabState = rememberSaveable { mutableStateOf(StoreTab.DISCOVER) }
                val discoverListState = rememberLazyListState()
                val libraryListState = rememberLazyListState()
                val aboutOpenState = remember { mutableStateOf(false) }
                val downloadsOpenState = rememberSaveable { mutableStateOf(false) }
                val installStateMap = remember { mutableStateMapOf<String, InstallState>() }
                val pendingDownloads = remember { mutableStateMapOf<String, Boolean>() }
                val isRefreshingState = remember { mutableStateOf(false) }
                val errorMessageState = remember { mutableStateOf<String?>(null) }
                val updatedAtState = remember { mutableStateOf("Henüz senkronlanmadı") }
                val ignoredUpdatesState = remember { mutableStateOf(ignoredUpdatesStore.load()) }
                val settingsState = remember { mutableStateOf(settingsStore.load()) }
                val cacheSizeState = remember {
                    mutableStateOf(
                        directorySize(File(cacheDir, "apks")) +
                            directorySize(File(cacheDir, "catalog")) +
                            directorySize(File(cacheDir, "readmes"))
                    )
                }

                fun updateSettings(updated: AppSettings) {
                    settingsState.value = updated
                    settingsStore.save(updated)
                }

                fun ignoredKey(app: AppItem): String =
                    IgnoredUpdatesStore.keyFor(app.id, app.latestRelease.versionCode)

                fun effectiveState(app: AppItem): InstallState {
                    val raw = installStateMap[app.id] ?: InstallState.NotInstalled
                    return if (
                        raw == InstallState.UpdateAvailable &&
                        ignoredUpdatesState.value.contains(ignoredKey(app))
                    ) {
                        InstallState.Installed
                    } else {
                        raw
                    }
                }

                fun setUpdateIgnored(app: AppItem, ignored: Boolean) {
                    val key = ignoredKey(app)
                    val updated = if (ignored) {
                        ignoredUpdatesState.value + key
                    } else {
                        ignoredUpdatesState.value - key
                    }
                    ignoredUpdatesState.value = updated
                    ignoredUpdatesStore.save(updated)
                    notifier.notifyUpdatesAvailable(
                        appsState.value.filter {
                            effectiveState(it) == InstallState.UpdateAvailable
                        }
                    )
                }

                fun resetInstallState(app: AppItem) {
                    val installed = installedProvider.getInstalledInfo(app.packageName)
                    installStateMap[app.id] = when {
                        installed == null -> InstallState.NotInstalled
                        isReleaseNewer(
                            installed.versionName,
                            installed.versionCode,
                            app.latestRelease
                        ) -> InstallState.UpdateAvailable
                        else -> InstallState.Installed
                    }
                }

                fun cancelAction(app: AppItem) {
                    pendingDownloads.remove(app.id)
                    downloadJobs.remove(app.id)?.cancel()
                    resetInstallState(app)
                }

                fun pauseForWifi(app: AppItem) {
                    downloadJobs.remove(app.id)?.cancel()
                    pendingDownloads[app.id] = false
                    installStateMap[app.id] = InstallState.WaitingForWifi
                }

                fun startAction(app: AppItem, forceRedownload: Boolean = false) {
                    val state = if (forceRedownload) {
                        InstallState.NotInstalled
                    } else {
                        effectiveState(app)
                    }
                    when (state) {
                        InstallState.Installed -> {
                            installedProvider.launchIntent(app.packageName)?.let { startActivity(it) }
                        }
                        is InstallState.ReadyToInstall -> {
                            // Süreç yeniden başladıysa harita boş olabilir; dosyayı
                            // önbellek dizininden yeniden türet.
                            val cachedFile = readyApkFiles[app.id]
                                ?: File(
                                    File(cacheDir, "apks"),
                                    "${app.id}_${app.latestRelease.versionCode}.apk"
                                ).takeIf { it.exists() }
                            if (cachedFile == null) {
                                resetInstallState(app)
                                Toast.makeText(
                                    this@MainActivity,
                                    "APK bulunamadı; yeniden indirin",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return
                            }
                            readyApkFiles[app.id] = cachedFile
                            if (!installManager.canInstallApks()) {
                                startActivity(installManager.unknownSourcesSettingsIntent())
                            } else {
                                runCatching {
                                    installManager.installApk(cachedFile, isUpdate = state.isUpdate)
                                }
                                    .onFailure { err ->
                                        Toast.makeText(
                                            this@MainActivity,
                                            err.message ?: "Kurulum başlatılamadı",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                            }
                        }
                        else -> {
                            if (!app.latestRelease.isAvailable) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Bu uygulama henüz yayınlanmadı",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return
                            }
                            if (settingsState.value.wifiOnlyDownloads && !isOnWifiOrEthernet()) {
                                pendingDownloads[app.id] = forceRedownload
                                installStateMap[app.id] = InstallState.WaitingForWifi
                                return
                            }
                            pendingDownloads.remove(app.id)
                            notifier.cancelDownloadReady(app.id)
                            downloadJobs.remove(app.id)?.cancel()
                            val connectivity =
                                getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                            val wifiGuard = if (settingsState.value.wifiOnlyDownloads) {
                                object : ConnectivityManager.NetworkCallback() {
                                    private fun verifyConnection() {
                                        lifecycleScope.launch {
                                            delay(1500)
                                            val current = installStateMap[app.id]
                                            val isRunning =
                                                downloadJobs[app.id]?.isActive == true &&
                                                    current !is InstallState.ReadyToInstall
                                            if (isRunning &&
                                                settingsState.value.wifiOnlyDownloads &&
                                                !isOnWifiOrEthernet()
                                            ) {
                                                pauseForWifi(app)
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Wi-Fi bekleniyor; bağlantı gelince devam edecek",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }

                                    override fun onCapabilitiesChanged(
                                        network: Network,
                                        networkCapabilities: NetworkCapabilities
                                    ) = verifyConnection()

                                    override fun onLost(network: Network) = verifyConnection()
                                }.also { connectivity.registerDefaultNetworkCallback(it) }
                            } else {
                                null
                            }
                            val job = lifecycleScope.launch {
                                try {
                                    downloader.downloadAndVerify(
                                        appId = app.id,
                                        versionCode = app.latestRelease.versionCode,
                                        url = app.latestRelease.apkUrl,
                                        expectedSha256 = app.latestRelease.sha256,
                                        forceRedownload = forceRedownload
                                    ).collect { dl ->
                                        when (dl) {
                                            is DownloadState.Progress -> {
                                                val pct = dl.totalBytes?.let { ((dl.bytesRead * 100) / it).toInt() } ?: 0
                                                installStateMap[app.id] = InstallState.Downloading(pct)
                                            }
                                            DownloadState.Verifying -> installStateMap[app.id] = InstallState.Verifying
                                            is DownloadState.Completed -> {
                                                readyApkFiles[app.id] = dl.apkFile
                                                installStateMap[app.id] = InstallState.ReadyToInstall(
                                                    isUpdate = installedProvider
                                                        .getInstalledVersionCode(app.packageName) != null
                                                )
                                                notifier.notifyDownloadReady(app)
                                            }
                                            is DownloadState.Failed -> {
                                                Toast.makeText(this@MainActivity, dl.reason, Toast.LENGTH_LONG).show()
                                                resetInstallState(app)
                                                notifier.notifyError("İndirme başarısız", dl.reason)
                                            }
                                            else -> Unit
                                        }
                                    }
                                } finally {
                                    wifiGuard?.let {
                                        runCatching { connectivity.unregisterNetworkCallback(it) }
                                    }
                                    // Yeni bir indirme başladıysa onun kaydını silme.
                                    if (downloadJobs[app.id] === coroutineContext[Job]) {
                                        downloadJobs.remove(app.id)
                                    }
                                }
                            }
                            downloadJobs[app.id] = job
                        }
                    }
                }

                fun redownloadAction(app: AppItem) {
                    downloadJobs.remove(app.id)?.cancel()
                    readyApkFiles.remove(app.id)
                    startAction(app, forceRedownload = true)
                }

                fun refreshInstalledStates() {
                    appsState.value.forEach { app ->
                        val current = installStateMap[app.id]
                        // Sürmekte olan indirme/doğrulama durumunu ezme.
                        if (current is InstallState.Downloading ||
                            current == InstallState.Verifying ||
                            current == InstallState.WaitingForWifi
                        ) {
                            return@forEach
                        }
                        val installed = installedProvider.getInstalledInfo(app.packageName)
                        val installedCode = installed?.versionCode
                        val installedName = installed?.versionName
                        val computed = when {
                            installedCode == null -> InstallState.NotInstalled
                            isReleaseNewer(installedName, installedCode, app.latestRelease) ->
                                InstallState.UpdateAvailable
                            else -> InstallState.Installed
                        }
                        // İndirilmiş APK hazır: kurulu bir sürüm varsa "Yükle" yerine
                        // "Güncelle" göster; hedef sürüm kurulduysa doğrudan "Aç".
                        if (current is InstallState.ReadyToInstall) {
                            when {
                                computed == InstallState.Installed -> {
                                    readyApkFiles.remove(app.id)?.delete()
                                    File(
                                        File(cacheDir, "apks"),
                                        "${app.id}_${app.latestRelease.versionCode}.apk"
                                    ).takeIf { it.exists() }?.delete()
                                    installStateMap[app.id] = InstallState.Installed
                                }
                                installed != null -> {
                                    installStateMap[app.id] =
                                        InstallState.ReadyToInstall(isUpdate = true)
                                }
                                // Henüz kurulu değil: "Yükle" durumunu koru.
                            }
                            return@forEach
                        }
                        if (computed == InstallState.Installed) {
                            readyApkFiles.remove(app.id)?.delete()
                            File(
                                File(cacheDir, "apks"),
                                "${app.id}_${app.latestRelease.versionCode}.apk"
                            ).takeIf { it.exists() }?.delete()
                        }
                        installStateMap[app.id] = computed
                    }
                }

                /**
                 * Kurulum tamamlandığında PackageManager birkaç yüz ms gecikmeyle
                 * güncellenebiliyor. Paket olayında kısa aralıklarla birkaç kez
                 * kontrol ederek "Yükle" butonunun takılı kalmasını önler.
                 */
                fun refreshInstalledStatesWithRetry() {
                    lifecycleScope.launch {
                        repeat(6) { attempt ->
                            refreshInstalledStates()
                            val hasReady = installStateMap.values
                                .any { it is InstallState.ReadyToInstall }
                            if (!hasReady) return@launch
                            delay(if (attempt == 0) 250L else 700L)
                        }
                    }
                }

                fun refreshCatalog(force: Boolean = false) {
                    lifecycleScope.launch {
                        isRefreshingState.value = true
                        errorMessageState.value = null
                        catalogRepo.loadCatalog(forceRefresh = force)
                            .onSuccess { load ->
                                val catalog = load.catalog
                                appsState.value = catalog.apps
                                updatedAtState.value = formatUpdatedAt(catalog.updatedAt)
                                selfUpdateState.value = selfUpdateChecker.findStoreUpdate(catalog)
                                if (load.fromCache) {
                                    errorMessageState.value =
                                        "Güncel katalog alınamadı; son kayıtlı veriler gösteriliyor."
                                }

                                // Devam eden indirme/kurulum durumlarını koru.
                                val inFlight = installStateMap.filterValues {
                                    it is InstallState.Downloading ||
                                        it == InstallState.Verifying ||
                                        it == InstallState.WaitingForWifi ||
                                        it is InstallState.ReadyToInstall
                                }
                                installStateMap.clear()
                                installStateMap.putAll(inFlight)

                                refreshInstalledStates()
                                notifier.notifyUpdatesAvailable(
                                    appsState.value.filter {
                                        effectiveState(it) == InstallState.UpdateAvailable
                                    }
                                )
                                selfUpdateState.value?.let { notifier.notifyStoreUpdate(it) }
                            }
                            .onFailure { err ->
                                Log.w("Catalog", "Katalog yenilenemedi", err)
                                errorMessageState.value = err.message ?: "Katalog yüklenemedi"
                            }
                        isRefreshingState.value = false
                    }
                }

                LaunchedEffect(Unit) {
                    refreshCatalog()
                }

                // Uygulamaya geri dönüldüğünde yüklü paket durumunu tazele.
                DisposableEffect(Unit) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            refreshInstalledStatesWithRetry()
                            notificationGrantedState.value = hasNotificationPermission()
                            canInstallPackagesState.value = installManager.canInstallApks()
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose { lifecycle.removeObserver(observer) }
                }

                // Kurulum/güncelleme/kaldırma anında listedeki durumu güncelle.
                DisposableEffect(Unit) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(context: Context?, intent: Intent?) {
                            refreshInstalledStatesWithRetry()
                        }
                    }
                    val filter = IntentFilter().apply {
                        addAction(Intent.ACTION_PACKAGE_ADDED)
                        addAction(Intent.ACTION_PACKAGE_REPLACED)
                        addAction(Intent.ACTION_PACKAGE_REMOVED)
                        addDataScheme("package")
                    }
                    ContextCompat.registerReceiver(
                        this@MainActivity,
                        receiver,
                        filter,
                        ContextCompat.RECEIVER_NOT_EXPORTED
                    )
                    onDispose { this@MainActivity.unregisterReceiver(receiver) }
                }

                // Wi-Fi bağlantısı gelince bekleyen indirmeleri otomatik başlat.
                DisposableEffect(pendingDownloads.isNotEmpty()) {
                    if (pendingDownloads.isEmpty()) {
                        return@DisposableEffect onDispose {}
                    }
                    val manager =
                        getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                    val callback = object : ConnectivityManager.NetworkCallback() {
                        private fun resumeIfPossible() {
                            lifecycleScope.launch {
                                delay(600)
                                if (!isOnWifiOrEthernet()) return@launch
                                val pending = pendingDownloads.toMap()
                                pendingDownloads.clear()
                                pending.forEach { (id, force) ->
                                    appsState.value.firstOrNull { it.id == id }?.let { app ->
                                        startAction(app, forceRedownload = force)
                                    }
                                }
                            }
                        }

                        override fun onAvailable(network: Network) = resumeIfPossible()

                        override fun onCapabilitiesChanged(
                            network: Network,
                            networkCapabilities: NetworkCapabilities
                        ) = resumeIfPossible()
                    }
                    manager.registerDefaultNetworkCallback(callback)
                    onDispose { runCatching { manager.unregisterNetworkCallback(callback) } }
                }

                val apps = appsState.value
                val selectedAppId = selectedAppIdState.value
                val activeApp = apps.firstOrNull { it.id == selectedAppId }
                val snapshotStatesHolder = remember {
                    derivedStateOf {
                        appsState.value.associate { it.id to effectiveState(it) }
                    }
                }
                val snapshotStates: Map<String, InstallState> = snapshotStatesHolder.value

                if (!settingsState.value.onboardingCompleted) {
                    SetupScreen(
                        storeVersion = packageManager
                            .getPackageInfo(packageName, 0)
                            .versionName
                            .orEmpty(),
                        notificationGranted = notificationGrantedState.value,
                        canInstallPackages = canInstallPackagesState.value,
                        appCount = apps.size,
                        isLoadingCatalog = isRefreshingState.value,
                        catalogError = errorMessageState.value,
                        updatedAtLabel = updatedAtState.value,
                        onRequestNotifications = { requestNotificationPermissionIfNeeded() },
                        onOpenInstallSettings = {
                            startActivity(installManager.unknownSourcesSettingsIntent())
                        },
                        onSyncCatalog = { refreshCatalog(force = true) },
                        onFinish = {
                            updateSettings(
                                settingsState.value.copy(onboardingCompleted = true)
                            )
                        }
                    )
                } else if (activeApp != null) {
                    BackHandler {
                        selectedAppIdState.value = null
                    }
                    val installSource = remember(
                        activeApp.packageName,
                        snapshotStates[activeApp.id]
                    ) {
                        getInstallSource(this@MainActivity, activeApp.packageName)
                    }
                    AppDetailScreen(
                        app = activeApp,
                        state = snapshotStates[activeApp.id] ?: InstallState.NotInstalled,
                        onBack = { selectedAppIdState.value = null },
                        onActionClick = { startAction(activeApp) },
                        installSource = installSource,
                        onUninstallClick = {
                            startActivity(installManager.uninstallIntent(activeApp.packageName))
                        },
                        onCancelClick = { cancelAction(activeApp) },
                        onRedownloadClick = { redownloadAction(activeApp) },
                        isUpdateIgnored = ignoredUpdatesState.value.contains(ignoredKey(activeApp)),
                        onIgnoreUpdate = { setUpdateIgnored(activeApp, true) },
                        onUnignoreUpdate = { setUpdateIgnored(activeApp, false) },
                        readmeRepository = readmeRepository,
                        onShareClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "${activeApp.name}\n${activeApp.latestRelease.apkUrl}"
                                )
                            }
                            startActivity(
                                Intent.createChooser(shareIntent, "Uygulamayı paylaş")
                            )
                        }
                    )
                } else if (aboutOpenState.value) {
                    BackHandler { aboutOpenState.value = false }
                    AboutScreen(
                        storeVersion = packageManager
                            .getPackageInfo(packageName, 0)
                            .versionName
                            .orEmpty(),
                        onBack = { aboutOpenState.value = false },
                        apps = apps,
                        onOpenApp = { app ->
                            aboutOpenState.value = false
                            selectedAppIdState.value = app.id
                        }
                    )
                } else if (downloadsOpenState.value) {
                    BackHandler { downloadsOpenState.value = false }
                    DownloadsScreen(
                        apps = apps,
                        installStates = snapshotStates,
                        onBack = { downloadsOpenState.value = false },
                        onOpenDetail = { selectedAppIdState.value = it.id },
                        onActionClick = { startAction(it) },
                        onCancelClick = { cancelAction(it) }
                    )
                } else {
                    val currentTab = currentTabState.value
                    BackHandler(enabled = currentTab != StoreTab.DISCOVER) {
                        currentTabState.value = StoreTab.DISCOVER
                    }
                    val updateCountHolder = remember {
                        derivedStateOf {
                            appsState.value.count {
                                effectiveState(it) == InstallState.UpdateAvailable
                            }
                        }
                    }
                    val updateCount = if (settingsState.value.showUpdateBadge) {
                        updateCountHolder.value
                    } else {
                        0
                    }

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            DarkstoneNavBar(
                                currentTab = currentTab,
                                updateCount = updateCount,
                                onSelectTab = { currentTabState.value = it }
                            )
                        }
                    ) { innerPadding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (currentTab == StoreTab.DISCOVER) {
                                selfUpdateState.value?.let { storeApp ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                        ) {
                                            BrandMark(size = 40)
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "Yeni mağaza sürümü",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "v${storeApp.latestRelease.versionName} yüklemeye hazır",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Button(
                                                onClick = { startAction(storeApp) },
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                )
                                            ) {
                                                Text("Güncelle")
                                            }
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                Crossfade(
                                    targetState = currentTab,
                                    label = "tab-content"
                                ) { tab ->
                                    when (tab) {
                                    StoreTab.DISCOVER -> DiscoverScreen(
                                        apps = apps,
                                        installStates = snapshotStates,
                                        query = queryState.value,
                                        onQueryChange = { queryState.value = it },
                                        selectedCategory = selectedCategoryState.value,
                                        onCategorySelect = { selectedCategoryState.value = it },
                                        onOpenDetail = { selectedAppIdState.value = it.id },
                                        onActionClick = { startAction(it) },
                                        onCancelClick = { cancelAction(it) },
                                        onRefresh = { refreshCatalog(force = true) },
                                        isRefreshing = isRefreshingState.value,
                                        updatedAtLabel = updatedAtState.value,
                                        errorMessage = errorMessageState.value,
                                        listState = discoverListState
                                    )

                                    StoreTab.LIBRARY -> LibraryScreen(
                                        apps = apps,
                                        installStates = snapshotStates,
                                        onUpdateAll = {
                                            apps.filter {
                                                effectiveState(it) == InstallState.UpdateAvailable
                                            }.forEach { startAction(it) }
                                        },
                                        onOpenDetail = { selectedAppIdState.value = it.id },
                                        onActionClick = { startAction(it) },
                                        onCancelClick = { cancelAction(it) },
                                        onOpenDownloads = { downloadsOpenState.value = true },
                                        listState = libraryListState
                                    )

                                    StoreTab.SETTINGS -> SettingsScreen(
                                        settings = settingsState.value,
                                        cacheSizeLabel = formatBytes(cacheSizeState.value),
                                        onWifiOnlyChange = { enabled ->
                                            updateSettings(
                                                settingsState.value.copy(wifiOnlyDownloads = enabled)
                                            )
                                            if (enabled && !isOnWifiOrEthernet()) {
                                                val activeIds = downloadJobs.keys.toList()
                                                activeIds.forEach { id ->
                                                    appsState.value
                                                        .firstOrNull { it.id == id }
                                                        ?.let { pauseForWifi(it) }
                                                }
                                                if (activeIds.isNotEmpty()) {
                                                    Toast.makeText(
                                                        this@MainActivity,
                                                        "Wi-Fi bekleniyor; bağlantı gelince devam edecek",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            } else if (!enabled) {
                                                val pending = pendingDownloads.toMap()
                                                pendingDownloads.clear()
                                                pending.forEach { (id, force) ->
                                                    appsState.value
                                                        .firstOrNull { it.id == id }
                                                        ?.let { startAction(it, forceRedownload = force) }
                                                }
                                            }
                                        },
                                        onShowUpdateBadgeChange = { enabled ->
                                            updateSettings(
                                                settingsState.value.copy(showUpdateBadge = enabled)
                                            )
                                        },
                                        onNotificationsChange = { enabled ->
                                            updateSettings(
                                                settingsState.value.copy(notificationsEnabled = enabled)
                                            )
                                            if (enabled) {
                                                requestNotificationPermissionIfNeeded()
                                            } else {
                                                notifier.cancelAll()
                                            }
                                        },
                                        onUpdateNotificationsChange = { enabled ->
                                            updateSettings(
                                                settingsState.value.copy(updateNotifications = enabled)
                                            )
                                            if (!enabled) notifier.cancelUpdateNotifications()
                                        },
                                        onDownloadNotificationsChange = { enabled ->
                                            updateSettings(
                                                settingsState.value.copy(downloadNotifications = enabled)
                                            )
                                        },
                                        onAlertNotificationsChange = { enabled ->
                                            updateSettings(
                                                settingsState.value.copy(alertNotifications = enabled)
                                            )
                                        },
                                        onClearCache = {
                                            downloadJobs.values.forEach { it.cancel() }
                                            downloadJobs.clear()
                                            pendingDownloads.clear()
                                            installStateMap.clear()
                                            refreshInstalledStates()
                                            File(cacheDir, "catalog").deleteRecursively()
                                            File(cacheDir, "apks").deleteRecursively()
                                            readmeRepository.clearCache()
                                            readyApkFiles.clear()
                                            cacheSizeState.value = 0L
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Önbellek temizlendi",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onCheckSelfUpdate = {
                                            val update = selfUpdateState.value
                                            if (update != null) {
                                                startAction(update)
                                            } else {
                                                refreshCatalog(force = true)
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Katalog kontrol edildi",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        onResetStoreData = {
                                            downloadJobs.values.forEach { it.cancel() }
                                            downloadJobs.clear()
                                            pendingDownloads.clear()
                                            readyApkFiles.clear()
                                            File(cacheDir, "catalog").deleteRecursively()
                                            File(cacheDir, "apks").deleteRecursively()
                                            readmeRepository.clearCache()
                                            ignoredUpdatesStore.save(emptySet())
                                            ignoredUpdatesState.value = emptySet()
                                            installStateMap.clear()
                                            appsState.value = emptyList()
                                            selfUpdateState.value = null
                                            errorMessageState.value = null
                                            updatedAtState.value = "Henüz senkronlanmadı"
                                            cacheSizeState.value = 0L
                                            val defaults = AppSettings()
                                            settingsState.value = defaults
                                            settingsStore.save(defaults)
                                            notifier.cancelAll()
                                            refreshCatalog(force = true)
                                        },
                                        proxyUrl = CATALOG_URL,
                                        notificationGranted = notificationGrantedState.value,
                                        canInstallPackages = canInstallPackagesState.value,
                                        onRequestNotifications = {
                                            requestNotificationPermissionIfNeeded()
                                        },
                                        onOpenInstallSettings = {
                                            startActivity(
                                                installManager.unknownSourcesSettingsIntent()
                                            )
                                        },
                                        storeVersion = packageManager
                                            .getPackageInfo(packageName, 0)
                                            .versionName
                                            .orEmpty(),
                                        onOpenAbout = { aboutOpenState.value = true }
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
