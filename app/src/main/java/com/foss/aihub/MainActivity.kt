package com.foss.aihub

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.foss.aihub.models.AiService
import com.foss.aihub.models.loadServices
import com.foss.aihub.ui.components.AiHubTheme
import com.foss.aihub.ui.screens.AiHubApp
import com.foss.aihub.ui.screens.DataLoadError
import com.foss.aihub.ui.screens.OnboardingScreen
import com.foss.aihub.ui.webview.WebViewSecurity
import com.foss.aihub.utils.AI_SERVICES_FILE
import com.foss.aihub.utils.CloudDataHandler
import com.foss.aihub.utils.DOMAINS_FILE
import com.foss.aihub.utils.SettingsManager
import java.io.File

class MainActivity : ComponentActivity() {
    var filePathCallback: ValueCallback<Array<Uri>>? = null
    private lateinit var fileChooserLauncher: ActivityResultLauncher<Intent>
    lateinit var settingsManager: SettingsManager
    private var pendingWebViewPermissionRequest: PermissionRequest? = null

    private var isDataReady by mutableStateOf(false)
    private var onboardingComplete by mutableStateOf(false)
    private var aiServices by mutableStateOf<List<AiService>?>(null)
    private var domains: HashSet<String>? = null
    private var loadFailed by mutableStateOf(false)
    private var loadAttempt by mutableStateOf(0)
    var pendingSharedText by mutableStateOf<String?>(null)

    private fun handleIntentText(intent: Intent?) {
        if (intent == null) return
        val text = when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> {
                intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            }
            Intent.ACTION_SEND -> {
                if (intent.type?.startsWith("text/") == true) {
                    intent.getStringExtra(Intent.EXTRA_TEXT)
                } else null
            }
            else -> null
        }
        if (!text.isNullOrBlank()) {
            pendingSharedText = text
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentText(intent)
    }

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grantResults: Map<String, Boolean> ->
        pendingWebViewPermissionRequest?.let { request ->
            val toGrant = mutableListOf<String>()
            if (request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) {
                val audioGranted =
                    grantResults[Manifest.permission.RECORD_AUDIO] == true || ContextCompat.checkSelfPermission(
                        this, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                if (audioGranted) toGrant.add(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
            }
            if (request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) {
                val cameraGranted =
                    grantResults[Manifest.permission.CAMERA] == true || ContextCompat.checkSelfPermission(
                        this, Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                if (cameraGranted) toGrant.add(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
            }
            if (toGrant.isNotEmpty()) {
                request.grant(toGrant.toTypedArray())
                val msg = when {
                    toGrant.size > 1 -> this.getString(R.string.msg_camera_and_microphone_enabled)
                    toGrant.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE) -> this.getString(R.string.msg_camera_enabled)
                    else -> this.getString(R.string.msg_microphone_enabled)
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            } else {
                request.deny()
                Toast.makeText(
                    this, this.getString(R.string.msg_permission_denied), Toast.LENGTH_LONG
                ).show()
            }
            pendingWebViewPermissionRequest = null
        }
    }

    fun requestWebViewPermissions(permissionRequest: PermissionRequest) {
        pendingWebViewPermissionRequest = permissionRequest
        val permissionsNeeded = mutableListOf<String>()
        if (permissionRequest.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE) && ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsNeeded.add(Manifest.permission.RECORD_AUDIO)
        }
        if (permissionRequest.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE) && ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsNeeded.add(Manifest.permission.CAMERA)
        }
        if (permissionsNeeded.isEmpty()) {
            permissionRequest.grant(permissionRequest.resources)
            pendingWebViewPermissionRequest = null
            return
        }
        requestPermissionsLauncher.launch(permissionsNeeded.toTypedArray())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        enableHighRefreshRate()
        super.onCreate(savedInstanceState)
        handleIntentText(intent)

        settingsManager = SettingsManager(this)
        onboardingComplete = settingsManager.isOnboardingCompleted()

        splashScreen.setKeepOnScreenCondition {
            onboardingComplete && !isDataReady && aiServices == null && !loadFailed
        }

        initializeFileChooserLauncher()

        setContent {
            AiHubTheme(context = this, settingsManager = settingsManager) {
                if (!onboardingComplete) {
                    OnboardingScreen(
                        context = this@MainActivity,
                        settingsManager = settingsManager,
                        onComplete = {
                            settingsManager.setOnboardingCompleted()
                            onboardingComplete = true
                        })
                } else {
                    LaunchedEffect(loadAttempt) {
                        if (aiServices == null || domains == null) {
                            loadFailed = false
                            try {
                                val (services, domainSet) = loadAllData()
                                aiServices = services
                                domains = domainSet
                                WebViewSecurity.init(this@MainActivity, domainSet)
                                isDataReady = true
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                // BUG FIX: a load error used to wipe the onboarding flag and throw the
                                // user back to onboarding. Now we show a retry screen instead.
                                loadFailed = true
                            }
                        }
                    }

                    if (isDataReady && aiServices != null) {
                        AiHubApp(
                            context = this@MainActivity,
                            aiServices = aiServices!!,
                            onServicesUpdated = { newList -> aiServices = newList },
                            initialSharedText = pendingSharedText,
                            onClearSharedText = { pendingSharedText = null }
                        )
                    } else if (loadFailed) {
                        DataLoadError(onRetry = { loadAttempt += 1 })
                    } else {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    private suspend fun loadAllData(): Pair<List<AiService>, HashSet<String>> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            CloudDataHandler.ensureFallbackData(this@MainActivity)

            val domainsFile = File(filesDir, DOMAINS_FILE)
            var domainsSet = if (domainsFile.exists()) {
                domainsFile.bufferedReader().useLines { lines ->
                    lines.map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("#") }.toHashSet()
                }
            } else {
                HashSet()
            }

            var services = loadServices(this@MainActivity)

            if (domainsSet.isEmpty() || services.size <= 12) {
                try {
                    CloudDataHandler.updateAiServices(this@MainActivity, force = true)
                    CloudDataHandler.updateDomains(this@MainActivity, force = true)
                } catch (_: Exception) {
                    // Ignore cloud update failure and rely on local built-in fallback
                }
                CloudDataHandler.ensureFallbackData(this@MainActivity)

                if (domainsFile.exists()) {
                    domainsSet = domainsFile.bufferedReader().useLines { lines ->
                        lines.map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("#") }.toHashSet()
                    }
                }
                services = loadServices(this@MainActivity)
            }

            if (services.isEmpty()) throw IllegalStateException("No AI services available")

            // BUG FIX: the old code re-enabled EVERY service on each launch whenever the user had
            // disabled one. We now remember which services we have already seen: only brand-new
            // ones are auto-enabled, anything the user switched off stays off.
            val allServiceNames = services.map { it.name }
            var known = settingsManager.loadKnownServices()
            if (known.isEmpty() && settingsManager.loadEnabledServices().isNotEmpty()) {
                // upgrade from an older build: respect the user's current selection
                known = allServiceNames.toSet()
                settingsManager.saveKnownServices(known)
            }
            val newNames = allServiceNames.filter { it !in known }
            if (newNames.isNotEmpty()) {
                settingsManager.updateSettings { current ->
                    current.enabledServices = current.enabledServices + newNames
                    current.serviceOrder = (current.serviceOrder + newNames).distinct()
                }
                settingsManager.saveKnownServices(known + newNames)
            }

            services to domainsSet
        }

    private fun initializeFileChooserLauncher() {
        fileChooserLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            handleFileChooserResult(result)
        }
    }

    fun launchFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        params: android.webkit.WebChromeClient.FileChooserParams? = null
    ) {
        // A previous chooser may still be pending - always resolve it, otherwise that <input> stays stuck
        this.filePathCallback?.onReceiveValue(null)
        this.filePathCallback = filePathCallback
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            // ".pdf"-style extensions are not MIME types, so only real MIME types are passed on
            val accept = params?.acceptTypes.orEmpty()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith(".") }
            when {
                accept.size == 1 -> type = accept[0]
                accept.size > 1 -> {
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, accept.toTypedArray())
                }
                else -> type = "*/*"
            }
            // BUG FIX: multi-file <input multiple> was ignored before
            if (params?.mode == android.webkit.WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            }
        }
        try {
            fileChooserLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            filePathCallback.onReceiveValue(null)
            this.filePathCallback = null
            Toast.makeText(
                this, this.getString(R.string.msg_no_suitable_app_found), Toast.LENGTH_SHORT
            ).show()
        } catch (_: Exception) {
            filePathCallback.onReceiveValue(null)
            this.filePathCallback = null
            Toast.makeText(this, this.getString(R.string.error_generic_title), Toast.LENGTH_SHORT)
                .show()
        }
    }

    private fun handleFileChooserResult(result: ActivityResult) {
        val callback = this.filePathCallback ?: return
        // parseResult understands both data and clipData (single + multiple) and returns null on cancel
        val uris = android.webkit.WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        callback.onReceiveValue(uris)
        this.filePathCallback = null
    }

    private fun enableHighRefreshRate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    display
                } else {
                    @Suppress("DEPRECATION")
                    windowManager.defaultDisplay
                }
                val modes = currentDisplay?.supportedModes ?: return
                val highestRefreshRateMode = modes.maxByOrNull { it.refreshRate }
                if (highestRefreshRateMode != null && highestRefreshRateMode.refreshRate >= 80f) {
                    val lp = window.attributes
                    lp.preferredDisplayModeId = highestRefreshRateMode.modeId
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        lp.preferredRefreshRate = highestRefreshRateMode.refreshRate
                    }
                    window.attributes = lp
                }
            } catch (_: Exception) {
                // Ignore if display modes unsupported
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW || level == TRIM_MEMORY_UI_HIDDEN) {
            try {
                android.webkit.CookieManager.getInstance().flush()
            } catch (_: Exception) {}
        }
    }
}