package com.codexseraphim.oracle

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var webContainer: FrameLayout
    private lateinit var bottomDivider: View
    private lateinit var bottomBar: LinearLayout

    private lateinit var oracleTabView: TabItemViews
    private lateinit var catalystTabView: TabItemViews
    private lateinit var seksstjerneTabView: TabItemViews

    private lateinit var oracleWebView: WebView
    private var catalystWebView: WebView? = null
    private var seksstjerneWebView: WebView? = null

    private lateinit var stateStore: OracleStateStore
    private lateinit var translator: CodexTranslator
    private lateinit var assetLoader: WebViewAssetLoader

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()

    @Volatile
    private var isAppReady = false
    @Volatile
    private var isDestroyedFlag = false

    private lateinit var backPressedCallback: OnBackPressedCallback
    private var isParchmentTheme = false
    private var activeTab = TAB_ORACLE
    private var isOraclePageReady = false
    private var isCatalystReady = false
    private var isSeksstjerneReady = false
    private var pendingOracleShortcutAction: String? = null
    private var pendingCatalystPhaseHint: String? = null
    private var pendingSeksstjernePhaseHint: String? = null
    private var pendingExportContent: String? = null
    private var pendingBackupJsonContent: String? = null

    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var isNoisyReceiverRegistered = false

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
            -> {
                hasAudioFocus = false
                mainHandler.post { pauseAllWebAudio() }
            }
        }
    }

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                pauseAllWebAudio()
            }
        }
    }

    private data class TabItemViews(
        val container: LinearLayout,
        val indicator: View,
        val icon: ImageView,
        val label: TextView,
    )

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri: Uri? ->
        val content = consumePendingExport(isJson = false)
        if (uri == null) {
            Toast.makeText(this, R.string.export_cancelled, Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        if (content != null) {
            writeExportToUri(uri, content)
        } else {
            Toast.makeText(this, R.string.export_error, Toast.LENGTH_SHORT).show()
        }
    }

    private val createJsonDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        val content = consumePendingExport(isJson = true)
        if (uri == null) {
            Toast.makeText(this, R.string.export_cancelled, Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        if (content != null) {
            writeExportToUri(uri, content)
        } else {
            Toast.makeText(this, R.string.export_error, Toast.LENGTH_SHORT).show()
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) {
            Toast.makeText(this, R.string.import_cancelled, Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        readBackupFromUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !isAppReady }

        super.onCreate(savedInstanceState)

        volumeControlStream = AudioManager.STREAM_MUSIC
        audioManager = getSystemService(AudioManager::class.java)

        stateStore = OracleStateStore(this)
        translator = CodexTranslator(this)
        assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        isParchmentTheme = stateStore.loadThemeMode() == "parchment"
        applySystemBarStyle(isParchment = isParchmentTheme)

        // Enforce strict zero-cookie privacy policy across all WebViews
        CookieManager.getInstance().apply {
            setAcceptCookie(false)
            removeAllCookies(null)
        }

        // Guarantee splash screen dismisses even if WebView initialization is delayed
        mainHandler.postDelayed({ isAppReady = true }, SPLASH_TIMEOUT_MS)

        buildLayoutShell()
        localizeBottomTabs()

        oracleWebView = createConfiguredWebView(
            namespace = OracleStateStore.NAMESPACE_ORACLE,
            initialBackgroundColor = currentBackgroundColor(),
        )
        webContainer.addView(
            oracleWebView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        setContentView(rootLayout)
        applyNativeThemeColors()

        // Dynamic Predictive Back: enabled only when WebView can go back or on secondary tabs
        backPressedCallback = object : OnBackPressedCallback(enabled = false) {
            override fun handleOnBackPressed() {
                val currentWeb = activeWebView()
                if ((currentWeb != null) && currentWeb.canGoBack()) {
                    currentWeb.goBack()
                    updateBackCallbackEnabled()
                } else if (activeTab != TAB_ORACLE) {
                    selectTab(TAB_ORACLE)
                } else {
                    updateBackCallbackEnabled()
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, backPressedCallback)

        if (savedInstanceState != null) {
            val savedTab = savedInstanceState.getString(KEY_ACTIVE_TAB, TAB_ORACLE)
            val oracleBundle = savedInstanceState.getBundle(KEY_ORACLE_WEB_STATE)
            if (oracleBundle != null) {
                oracleWebView.restoreState(oracleBundle)
            } else {
                oracleWebView.loadUrl(ORACLE_ENTRY_URL)
            }
            if (savedTab == TAB_CATALYST) {
                selectTab(TAB_CATALYST)
                savedInstanceState.getBundle(KEY_CATALYST_WEB_STATE)?.let { catBundle ->
                    catalystWebView?.restoreState(catBundle)
                }
            } else if (savedTab == TAB_SEKSSTJERNE) {
                selectTab(TAB_SEKSSTJERNE)
                savedInstanceState.getBundle(KEY_SEKSSTJERNE_WEB_STATE)?.let { sexBundle ->
                    seksstjerneWebView?.restoreState(sexBundle)
                }
            }
        } else {
            oracleWebView.loadUrl(ORACLE_ENTRY_URL)
            applyShortcutIntent(intent)
        }
        updateBackCallbackEnabled()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyShortcutIntent(intent)
    }

    private fun applyShortcutIntent(incoming: Intent?) {
        val startTab = incoming?.getStringExtra(EXTRA_START_TAB) ?: return
        val action = incoming.getStringExtra(EXTRA_SHORTCUT_ACTION)
        when (startTab) {
            TAB_CATALYST -> selectTab(TAB_CATALYST)
            TAB_SEKSSTJERNE -> selectTab(TAB_SEKSSTJERNE)
            TAB_ORACLE -> {
                if (activeTab != TAB_ORACLE) {
                    selectTab(TAB_ORACLE)
                }
                if (action == SHORTCUT_ACTION_DRAW_SINGLE) {
                    if (isOraclePageReady) {
                        oracleWebView.evaluateJavascript("window.drawSingleOracle && window.drawSingleOracle();", null)
                    } else {
                        pendingOracleShortcutAction = action
                    }
                }
            }
        }
    }

    private fun updateBackCallbackEnabled() {
        if (!::backPressedCallback.isInitialized) return
        val canGoBack = activeWebView()?.canGoBack() == true
        backPressedCallback.isEnabled = (activeTab != TAB_ORACLE) || canGoBack
    }

    private fun buildLayoutShell() {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        webContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
        }

        bottomDivider = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1),
            )
        }

        bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        oracleTabView = createTabItem(
            iconRes = R.drawable.ic_tab_oracle,
            labelRes = R.string.tab_oracle,
        ) {
            selectTab(TAB_ORACLE)
        }

        catalystTabView = createTabItem(
            iconRes = R.drawable.ic_tab_catalyst,
            labelRes = R.string.tab_catalyst,
        ) {
            selectTab(TAB_CATALYST)
        }

        seksstjerneTabView = createTabItem(
            iconRes = R.drawable.ic_tab_seksstjerne,
            labelRes = R.string.tab_seksstjerne,
        ) {
            selectTab(TAB_SEKSSTJERNE)
        }

        bottomBar.addView(oracleTabView.container)
        bottomBar.addView(catalystTabView.container)
        bottomBar.addView(seksstjerneTabView.container)

        rootLayout.addView(webContainer)
        rootLayout.addView(bottomDivider)
        rootLayout.addView(bottomBar)

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { _, insets ->
            val sysBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val imeOpen = ime.bottom > sysBars.bottom

            rootLayout.setPadding(sysBars.left, sysBars.top, sysBars.right, 0)
            if (imeOpen) {
                bottomBar.visibility = View.GONE
                bottomDivider.visibility = View.GONE
                webContainer.setPadding(0, 0, 0, ime.bottom)
            } else {
                bottomBar.visibility = View.VISIBLE
                bottomDivider.visibility = View.VISIBLE
                webContainer.setPadding(0, 0, 0, 0)
                bottomBar.setPadding(0, 0, 0, sysBars.bottom)
            }
            insets
        }
    }

    private fun createTabItem(
        iconRes: Int,
        labelRes: Int,
        onClick: () -> Unit,
    ): TabItemViews {
        val rippleBg = TypedValue().also {
            theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, it, true)
        }
        val tabContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            isClickable = true
            isFocusable = true
            minimumHeight = dp(58)
            if (rippleBg.resourceId != 0) {
                setBackgroundResource(rippleBg.resourceId)
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                performNativeHaptic("tick")
                onClick()
            }
        }

        val indicator = View(this).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(2)).apply {
                bottomMargin = dp(7)
            }
        }

        val icon = ImageView(this).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                bottomMargin = dp(3)
            }
        }

        val label = TextView(this).apply {
            setText(labelRes)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            isAllCaps = true
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }

        tabContainer.addView(indicator)
        tabContainer.addView(icon)
        tabContainer.addView(label)

        return TabItemViews(tabContainer, indicator, icon, label)
    }

    private fun selectTab(tab: String, phaseHint: String? = null) {
        val targetTab = when (tab) {
            TAB_CATALYST -> TAB_CATALYST
            TAB_SEKSSTJERNE -> TAB_SEKSSTJERNE
            else -> TAB_ORACLE
        }

        if ((targetTab == activeTab) && phaseHint.isNullOrBlank()) {
            activeWebView()?.evaluateJavascript(
                "window.scrollTo({ top: 0, behavior: 'smooth' });",
                null,
            )
            return
        }

        when (targetTab) {
            TAB_CATALYST -> {
                if (!phaseHint.isNullOrBlank()) {
                    pendingCatalystPhaseHint = phaseHint
                }
                ensureCatalystWebViewCreated()
                // Mute 666 Hz Hexic Harmony audio and pause hidden tabs to save battery/CPU
                syncHostStateToWebView(seksstjerneWebView, phaseHint = null, pauseAudio = true)
                abandonAudioFocus()

                oracleWebView.visibility = View.GONE
                oracleWebView.onPause()
                seksstjerneWebView?.visibility = View.GONE
                seksstjerneWebView?.onPause()
                catalystWebView?.visibility = View.VISIBLE
                catalystWebView?.onResume()

                if (isCatalystReady) {
                    syncHostStateToWebView(
                        target = catalystWebView,
                        phaseHint = pendingCatalystPhaseHint,
                        pauseAudio = false,
                    )
                    pendingCatalystPhaseHint = null
                }
            }

            TAB_SEKSSTJERNE -> {
                if (!phaseHint.isNullOrBlank()) {
                    pendingSeksstjernePhaseHint = phaseHint
                }
                ensureSeksstjerneWebViewCreated()
                // Mute 386 Hz Cymatics audio and pause hidden tabs to save battery/CPU
                syncHostStateToWebView(catalystWebView, phaseHint = null, pauseAudio = true)
                abandonAudioFocus()

                oracleWebView.visibility = View.GONE
                oracleWebView.onPause()
                catalystWebView?.visibility = View.GONE
                catalystWebView?.onPause()
                seksstjerneWebView?.visibility = View.VISIBLE
                seksstjerneWebView?.onResume()

                if (isSeksstjerneReady) {
                    syncHostStateToWebView(
                        target = seksstjerneWebView,
                        phaseHint = pendingSeksstjernePhaseHint,
                        pauseAudio = false,
                    )
                    pendingSeksstjernePhaseHint = null
                }
            }

            else -> {
                // Mute both audio engines and pause hidden tabs when returning to Orakel
                pauseAllWebAudio()
                abandonAudioFocus()

                catalystWebView?.visibility = View.GONE
                catalystWebView?.onPause()
                seksstjerneWebView?.visibility = View.GONE
                seksstjerneWebView?.onPause()
                oracleWebView.visibility = View.VISIBLE
                oracleWebView.onResume()
            }
        }

        activeTab = targetTab
        updateTabVisualStates()
        updateBackCallbackEnabled()
    }

    private fun pauseAllWebAudio() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        syncHostStateToWebView(catalystWebView, phaseHint = null, pauseAudio = true)
        syncHostStateToWebView(seksstjerneWebView, phaseHint = null, pauseAudio = true)
    }

    @Suppress("DEPRECATION")
    private fun requestAudioFocusIfNeeded() {
        val manager = audioManager ?: return
        if (hasAudioFocus) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            return
        }
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setOnAudioFocusChangeListener(audioFocusChangeListener, mainHandler)
                .build()
                .also { audioFocusRequest = it }
            manager.requestAudioFocus(req)
        } else {
            manager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }
        hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (hasAudioFocus) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val manager = audioManager ?: return
        if (!hasAudioFocus) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { manager.abandonAudioFocusRequest(it) }
        } else {
            manager.abandonAudioFocus(audioFocusChangeListener)
        }
        hasAudioFocus = false
    }

    private fun performNativeHaptic(type: String) {
        if (isDestroyedFlag || !::rootLayout.isInitialized) return
        val constant = when (type) {
            "confirm" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            "heavy" -> HapticFeedbackConstants.LONG_PRESS
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        rootLayout.performHapticFeedback(constant)
    }

    private fun ensureCatalystWebViewCreated() {
        if (catalystWebView != null) return
        val wv = createConfiguredWebView(
            namespace = OracleStateStore.NAMESPACE_CATALYST,
            initialBackgroundColor = currentBackgroundColor(),
        )
        wv.visibility = View.GONE
        catalystWebView = wv
        webContainer.addView(
            wv,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        wv.loadUrl(CATALYST_ENTRY_URL)
    }

    private fun ensureSeksstjerneWebViewCreated() {
        if (seksstjerneWebView != null) return
        val wv = createConfiguredWebView(
            namespace = OracleStateStore.NAMESPACE_SEKSSTJERNE,
            initialBackgroundColor = currentBackgroundColor(),
        )
        wv.visibility = View.GONE
        seksstjerneWebView = wv
        webContainer.addView(
            wv,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        wv.loadUrl(SEKSSTJERNE_ENTRY_URL)
    }

    private fun activeWebView(): WebView? {
        return when (activeTab) {
            TAB_CATALYST -> catalystWebView
            TAB_SEKSSTJERNE -> seksstjerneWebView
            else -> oracleWebView
        }
    }

    private fun currentBackgroundColor(): Int {
        return if (isParchmentTheme) PARCHMENT_BACKGROUND else NOCTURNE_BACKGROUND
    }

    private fun applySystemBarStyle(isParchment: Boolean) {
        if (isParchment) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            )
        }
    }

    private fun applyNativeThemeColors() {
        val bg = currentBackgroundColor()
        val barBg = if (isParchmentTheme) PARCHMENT_BAR_BG else NOCTURNE_BAR_BG
        val dividerColor = if (isParchmentTheme) PARCHMENT_DIVIDER else NOCTURNE_DIVIDER

        rootLayout.setBackgroundColor(bg)
        webContainer.setBackgroundColor(bg)
        bottomDivider.setBackgroundColor(dividerColor)
        bottomBar.setBackgroundColor(barBg)

        if (::oracleWebView.isInitialized) {
            oracleWebView.setBackgroundColor(bg)
        }
        catalystWebView?.setBackgroundColor(bg)
        seksstjerneWebView?.setBackgroundColor(bg)
        updateTabVisualStates()
    }

    private fun updateTabVisualStates() {
        val activeColor = if (isParchmentTheme) PARCHMENT_ACCENT else NOCTURNE_ACCENT
        val inactiveColor = if (isParchmentTheme) PARCHMENT_INACTIVE else NOCTURNE_INACTIVE

        applySingleTabVisual(oracleTabView, activeTab == TAB_ORACLE, activeColor, inactiveColor)
        applySingleTabVisual(catalystTabView, activeTab == TAB_CATALYST, activeColor, inactiveColor)
        applySingleTabVisual(seksstjerneTabView, activeTab == TAB_SEKSSTJERNE, activeColor, inactiveColor)
    }

    private fun applySingleTabVisual(
        views: TabItemViews,
        isSelected: Boolean,
        activeColor: Int,
        inactiveColor: Int,
    ) {
        val color = if (isSelected) activeColor else inactiveColor
        views.indicator.setBackgroundColor(if (isSelected) activeColor else Color.TRANSPARENT)
        views.icon.imageTintList = ColorStateList.valueOf(color)
        views.label.setTextColor(color)
        views.label.typeface = if (isSelected) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
        views.container.isSelected = isSelected
    }

    private fun updateThemeAppearance(sourceNamespace: String, themeMode: String) {
        val parchment = themeMode == "parchment"
        if (parchment != isParchmentTheme) {
            isParchmentTheme = parchment
            applySystemBarStyle(isParchment = parchment)
            applyNativeThemeColors()
        }
        if ((sourceNamespace != OracleStateStore.NAMESPACE_ORACLE) && ::oracleWebView.isInitialized) {
            syncHostStateToWebView(oracleWebView, phaseHint = null, pauseAudio = false)
        }
        if (sourceNamespace != OracleStateStore.NAMESPACE_CATALYST) {
            syncHostStateToWebView(catalystWebView, phaseHint = null, pauseAudio = false)
        }
        if (sourceNamespace != OracleStateStore.NAMESPACE_SEKSSTJERNE) {
            syncHostStateToWebView(seksstjerneWebView, phaseHint = null, pauseAudio = false)
        }
    }

    private fun updateLanguageAppearance(sourceNamespace: String) {
        localizeBottomTabs()
        if ((sourceNamespace != OracleStateStore.NAMESPACE_ORACLE) && ::oracleWebView.isInitialized) {
            syncHostStateToWebView(oracleWebView, phaseHint = null, pauseAudio = false)
        }
        if (sourceNamespace != OracleStateStore.NAMESPACE_CATALYST) {
            syncHostStateToWebView(catalystWebView, phaseHint = null, pauseAudio = false)
        }
        if (sourceNamespace != OracleStateStore.NAMESPACE_SEKSSTJERNE) {
            syncHostStateToWebView(seksstjerneWebView, phaseHint = null, pauseAudio = false)
        }
    }

    private fun resolveEffectiveLanguage(): String {
        val mode = stateStore.loadLanguageMode()
        if (mode.isBlank() || (mode == "auto")) {
            val locale = Locale.getDefault()
            val tag = locale.toLanguageTag()
            return CodexTranslator.normalizeLangCode(tag.ifEmpty { locale.language }).ifEmpty { "da" }
        }
        return CodexTranslator.normalizeLangCode(mode).ifEmpty { "da" }
    }

    private fun localizeBottomTabs() {
        val lang = resolveEffectiveLanguage()
        val preset = resolvePresetTabLabels(lang)
        if (preset != null) {
            applyTabLabels(preset.first, preset.second, preset.third)
            return
        }
        // Fallback: start with English labels immediately, then auto-translate for any other foreign language
        val (fallbackOracle, fallbackCatalyst, fallbackSeksstjerne) = resolvePresetTabLabels("en")!!
        applyTabLabels(fallbackOracle, fallbackCatalyst, fallbackSeksstjerne)
        translator.translateBatchAsync(lang, listOf("Orakel", "Katalysator", "Seksstjerne")) { map, _ ->
            if (isDestroyedFlag || map.isEmpty()) return@translateBatchAsync
            val t1 = map["Orakel"]?.take(14)?.takeIf { it.isNotBlank() } ?: fallbackOracle
            val t2 = map["Katalysator"]?.take(14)?.takeIf { it.isNotBlank() } ?: fallbackCatalyst
            val t3 = map["Seksstjerne"]?.take(14)?.takeIf { it.isNotBlank() } ?: fallbackSeksstjerne
            mainHandler.post {
                if (!isDestroyedFlag && (resolveEffectiveLanguage() == lang)) {
                    applyTabLabels(t1, t2, t3)
                }
            }
        }
    }

    private fun applyTabLabels(oracleLabel: String, catalystLabel: String, seksstjerneLabel: String) {
        oracleTabView.label.text = oracleLabel
        oracleTabView.container.contentDescription = oracleLabel
        catalystTabView.label.text = catalystLabel
        catalystTabView.container.contentDescription = catalystLabel
        seksstjerneTabView.label.text = seksstjerneLabel
        seksstjerneTabView.container.contentDescription = seksstjerneLabel
    }

    private fun syncHostStateToWebView(
        target: WebView?,
        phaseHint: String?,
        pauseAudio: Boolean,
    ) {
        if ((target == null) || isDestroyedFlag) return
        val payload = JSONObject().apply {
            put("themeMode", stateStore.loadThemeMode())
            put("languageMode", stateStore.loadLanguageMode())
            if (!phaseHint.isNullOrBlank()) {
                put("phaseHint", phaseHint)
            }
            if (pauseAudio) {
                put("pauseAudio", true)
            }
        }.toString()
        val js = "window.__codexSyncFromHost && window.__codexSyncFromHost(${quoteForJs(payload)});"
        target.evaluateJavascript(js, null)
    }

    private fun handleTranslateBatch(
        namespace: String,
        requestId: Int,
        targetLang: String,
        textsJson: String,
    ) {
        val items = try {
            val arr = JSONArray(textsJson)
            val limit = minOf(arr.length(), MAX_TRANSLATE_BATCH_ITEMS)
            val deduped = LinkedHashSet<String>(limit)
            for (idx in 0 until limit) {
                val str = arr.optString(idx, "")
                if (str.isNotBlank()) {
                    deduped.add(str)
                }
            }
            deduped.toList()
        } catch (_: Exception) {
            emptyList()
        }

        translator.translateBatchAsync(targetLang, items) { translations, hadNetworkError ->
            val payload = JSONObject().apply {
                put("translations", JSONObject(translations))
                // Signal offline whenever any network chunk failed, even if cached/seed entries returned
                put("offline", hadNetworkError)
            }.toString()

            mainHandler.post {
                if (isDestroyedFlag) return@post
                val targetWeb = when (namespace) {
                    OracleStateStore.NAMESPACE_CATALYST -> catalystWebView
                    OracleStateStore.NAMESPACE_SEKSSTJERNE -> seksstjerneWebView
                    else -> if (::oracleWebView.isInitialized) oracleWebView else null
                }
                if (targetWeb != null) {
                    val jsCall =
                        "window.__onCodexTranslationBatch && window.__onCodexTranslationBatch($requestId, ${quoteForJs(payload)});"
                    targetWeb.evaluateJavascript(jsCall, null)
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(
        namespace: String,
        initialBackgroundColor: Int,
    ): WebView {
        val bridge = CodexBridge(
            namespace = namespace,
            stateStore = stateStore,
            onExportLogbook = { filename, content ->
                mainHandler.post { launchExportFlow(filename, content, isJson = false) }
            },
            onExportBackupJson = { filename, content ->
                mainHandler.post { launchExportFlow(filename, content, isJson = true) }
            },
            onImportBackupJson = {
                mainHandler.post { launchImportFlow() }
            },
            onThemeModeChanged = { themeMode ->
                mainHandler.post { updateThemeAppearance(namespace, themeMode) }
            },
            onLanguageModeChanged = { _ ->
                mainHandler.post { updateLanguageAppearance(namespace) }
            },
            onOpenTab = { tabName, phaseHint ->
                mainHandler.post { selectTab(tabName, phaseHint.ifBlank { null }) }
            },
            onTranslateBatch = { requestId, targetLang, textsJson ->
                handleTranslateBatch(namespace, requestId, targetLang, textsJson)
            },
            onRequestAudioFocus = {
                mainHandler.post { requestAudioFocusIfNeeded() }
            },
            onAbandonAudioFocus = {
                mainHandler.post { abandonAudioFocus() }
            },
            onPerformHaptic = { type ->
                mainHandler.post { performNativeHaptic(type) }
            },
        ) {
            if (namespace == OracleStateStore.NAMESPACE_ORACLE) {
                isAppReady = true
            }
        }

        return WebView(this).apply {
            setBackgroundColor(initialBackgroundColor)
            overScrollMode = WebView.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false

            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                setGeolocationEnabled(false)
                allowFileAccess = false
                allowContentAccess = false
                builtInZoomControls = false
                displayZoomControls = false
                setSupportZoom(false)
                useWideViewPort = true
                loadWithOverviewMode = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }

            addJavascriptInterface(bridge, CodexBridge.JS_INTERFACE_NAME)

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? {
                    // Hard privacy firewall: WebViews may ONLY load bundled local app assets.
                    // All external network requests from WebView (fonts, beacons, scripts, etc.) are blocked.
                    if ((request.url.scheme == "https") && (request.url.host == ASSET_HOST)) {
                        return assetLoader.shouldInterceptRequest(request.url)
                    }
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        403,
                        "Blocked by Codex Privacy Firewall",
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    val uri = request.url
                    if ((uri.host == ASSET_HOST) && (uri.scheme == "https")) {
                        return false
                    }
                    if (uri.scheme == "https") {
                        openExternally(uri)
                    }
                    return true
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    super.onPageFinished(view, url)
                    when (namespace) {
                        OracleStateStore.NAMESPACE_ORACLE -> {
                            isAppReady = true
                            isOraclePageReady = true
                            val shortcutAction = pendingOracleShortcutAction
                            pendingOracleShortcutAction = null
                            if (shortcutAction == SHORTCUT_ACTION_DRAW_SINGLE) {
                                view.evaluateJavascript("window.drawSingleOracle && window.drawSingleOracle();", null)
                            }
                        }
                        OracleStateStore.NAMESPACE_CATALYST -> {
                            isCatalystReady = true
                            syncHostStateToWebView(
                                target = view,
                                phaseHint = pendingCatalystPhaseHint,
                                pauseAudio = false,
                            )
                            pendingCatalystPhaseHint = null
                        }
                        OracleStateStore.NAMESPACE_SEKSSTJERNE -> {
                            isSeksstjerneReady = true
                            syncHostStateToWebView(
                                target = view,
                                phaseHint = pendingSeksstjernePhaseHint,
                                pauseAudio = false,
                            )
                            pendingSeksstjernePhaseHint = null
                        }
                    }
                    updateBackCallbackEnabled()
                }

                override fun onRenderProcessGone(
                    view: WebView,
                    detail: RenderProcessGoneDetail,
                ): Boolean {
                    val isOracle = ::oracleWebView.isInitialized && (view === oracleWebView)
                    val isCatalyst = (catalystWebView != null) && (view === catalystWebView)
                    val isSeksstjerne = (seksstjerneWebView != null) && (view === seksstjerneWebView)
                    if (!isOracle && !isCatalyst && !isSeksstjerne) return false

                    webContainer.removeView(view)
                    view.removeJavascriptInterface(CodexBridge.JS_INTERFACE_NAME)
                    view.destroy()

                    val replacement = createConfiguredWebView(
                        namespace = namespace,
                        initialBackgroundColor = currentBackgroundColor(),
                    )
                    when {
                        isOracle -> {
                            oracleWebView = replacement
                            replacement.visibility = if (activeTab == TAB_ORACLE) View.VISIBLE else View.GONE
                            webContainer.addView(
                                replacement,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                ),
                            )
                            replacement.loadUrl(ORACLE_ENTRY_URL)
                        }
                        isCatalyst -> {
                            isCatalystReady = false
                            catalystWebView = replacement
                            replacement.visibility = if (activeTab == TAB_CATALYST) View.VISIBLE else View.GONE
                            webContainer.addView(
                                replacement,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                ),
                            )
                            replacement.loadUrl(CATALYST_ENTRY_URL)
                        }
                        else -> {
                            isSeksstjerneReady = false
                            seksstjerneWebView = replacement
                            replacement.visibility = if (activeTab == TAB_SEKSSTJERNE) View.VISIBLE else View.GONE
                            webContainer.addView(
                                replacement,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                ),
                            )
                            replacement.loadUrl(SEKSSTJERNE_ENTRY_URL)
                        }
                    }
                    return true
                }
            }
        }
    }

    private fun pendingExportFile(isJson: Boolean): File {
        return File(cacheDir, if (isJson) "pending_export.json" else "pending_export.txt")
    }

    private fun launchExportFlow(filename: String, content: String, isJson: Boolean) {
        if (isJson) {
            pendingBackupJsonContent = content
        } else {
            pendingExportContent = content
        }
        // Persist a temporary copy in internal cache so export survives process recreation under SAF
        ioExecutor.execute {
            try {
                pendingExportFile(isJson).writeText(content, Charsets.UTF_8)
            } catch (_: IOException) {
                // In-memory fallback still holds content
            }
        }
        try {
            if (isJson) {
                createJsonDocumentLauncher.launch(filename)
            } else {
                createDocumentLauncher.launch(filename)
            }
        } catch (_: ActivityNotFoundException) {
            consumePendingExport(isJson)
            shareLogbookText(content)
        }
    }

    private fun consumePendingExport(isJson: Boolean): String? {
        val inMemory = if (isJson) {
            pendingBackupJsonContent.also { pendingBackupJsonContent = null }
        } else {
            pendingExportContent.also { pendingExportContent = null }
        }
        val file = pendingExportFile(isJson)
        val result = inMemory ?: try {
            if (file.isFile) file.readText(Charsets.UTF_8) else null
        } catch (_: IOException) {
            null
        }
        file.delete()
        return result
    }

    private fun launchImportFlow() {
        try {
            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.import_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun readBackupFromUri(uri: Uri) {
        ioExecutor.execute {
            val rawJson = try {
                contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArray(8192)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0
                    var oversized = false
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_IMPORT_BYTES) {
                            oversized = true
                            break
                        }
                        out.write(buffer, 0, read)
                    }
                    if (oversized) {
                        null
                    } else {
                        val text = out.toString(Charsets.UTF_8.name())
                        // Validate JSON object syntax before crossing into WebView
                        JSONObject(text)
                        text
                    }
                }
            } catch (_: Exception) {
                null
            }

            mainHandler.post {
                if (isDestroyedFlag) return@post
                if (rawJson == null || !::oracleWebView.isInitialized) {
                    Toast.makeText(this, R.string.import_error, Toast.LENGTH_SHORT).show()
                    return@post
                }
                val jsCall =
                    "window.__onCodexBackupImported && window.__onCodexBackupImported(${quoteForJs(rawJson)});"
                oracleWebView.evaluateJavascript(jsCall, null)
                Toast.makeText(this, R.string.import_success, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun writeExportToUri(uri: Uri, content: String) {
        ioExecutor.execute {
            val succeeded = try {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } != null
            } catch (_: IOException) {
                false
            } catch (_: SecurityException) {
                false
            }

            mainHandler.post {
                val messageRes = if (succeeded) R.string.export_success else R.string.export_error
                Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun shareLogbookText(content: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_full_name))
            putExtra(Intent.EXTRA_TEXT, content)
        }
        try {
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_logbook_title)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.export_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openExternally(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            // Ignore if no browser is installed
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_ACTIVE_TAB, activeTab)
        if (::oracleWebView.isInitialized) {
            val oracleBundle = Bundle()
            oracleWebView.saveState(oracleBundle)
            outState.putBundle(KEY_ORACLE_WEB_STATE, oracleBundle)
        }
        catalystWebView?.let { wv ->
            val catBundle = Bundle()
            wv.saveState(catBundle)
            outState.putBundle(KEY_CATALYST_WEB_STATE, catBundle)
        }
        seksstjerneWebView?.let { wv ->
            val sexBundle = Bundle()
            wv.saveState(sexBundle)
            outState.putBundle(KEY_SEKSSTJERNE_WEB_STATE, sexBundle)
        }
    }

    override fun onStart() {
        super.onStart()
        if (!isNoisyReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            isNoisyReceiverRegistered = true
        }
    }

    override fun onResume() {
        super.onResume()
        // Resume ONLY the currently visible tab to prevent background animation/CPU drain
        activeWebView()?.onResume()
    }

    override fun onPause() {
        pauseAllWebAudio()
        abandonAudioFocus()
        catalystWebView?.onPause()
        seksstjerneWebView?.onPause()
        if (::oracleWebView.isInitialized) oracleWebView.onPause()
        super.onPause()
    }

    override fun onStop() {
        pauseAllWebAudio()
        if (isNoisyReceiverRegistered) {
            try {
                unregisterReceiver(becomingNoisyReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
            isNoisyReceiverRegistered = false
        }
        super.onStop()
    }

    override fun onDestroy() {
        isDestroyedFlag = true
        abandonAudioFocus()
        mainHandler.removeCallbacksAndMessages(null)
        if (::oracleWebView.isInitialized) {
            webContainer.removeView(oracleWebView)
            oracleWebView.removeJavascriptInterface(CodexBridge.JS_INTERFACE_NAME)
            oracleWebView.destroy()
        }
        catalystWebView?.let { wv ->
            webContainer.removeView(wv)
            wv.removeJavascriptInterface(CodexBridge.JS_INTERFACE_NAME)
            wv.destroy()
        }
        catalystWebView = null
        seksstjerneWebView?.let { wv ->
            webContainer.removeView(wv)
            wv.removeJavascriptInterface(CodexBridge.JS_INTERFACE_NAME)
            wv.destroy()
        }
        seksstjerneWebView = null
        if (::translator.isInitialized) {
            translator.shutdown()
        }
        ioExecutor.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val ASSET_HOST = "appassets.androidplatform.net"
        private const val ORACLE_ENTRY_URL = "https://$ASSET_HOST/assets/www/index.html"
        private const val CATALYST_ENTRY_URL = "https://$ASSET_HOST/assets/www/katalysator.html"
        private const val SEKSSTJERNE_ENTRY_URL = "https://$ASSET_HOST/assets/www/seksstjerne.html"

        private const val TAB_ORACLE = "oracle"
        private const val TAB_CATALYST = "katalysator"
        private const val TAB_SEKSSTJERNE = "seksstjerne"
        private const val KEY_ACTIVE_TAB = "active_tab"
        private const val KEY_ORACLE_WEB_STATE = "oracle_web_state"
        private const val KEY_CATALYST_WEB_STATE = "catalyst_web_state"
        private const val KEY_SEKSSTJERNE_WEB_STATE = "seksstjerne_web_state"

        private const val NOCTURNE_BACKGROUND = 0xFF0A101D.toInt()
        private const val NOCTURNE_BAR_BG = 0xFF0E1626.toInt()
        private const val NOCTURNE_DIVIDER = 0xFF21304D.toInt()
        private const val NOCTURNE_ACCENT = 0xFFDFAA5B.toInt()
        private const val NOCTURNE_INACTIVE = 0xFF9BA8BF.toInt()

        private const val PARCHMENT_BACKGROUND = 0xFFF5EFE4.toInt()
        private const val PARCHMENT_BAR_BG = 0xFFEFE7D8.toInt()
        private const val PARCHMENT_DIVIDER = 0xFFD9CCB4.toInt()
        private const val PARCHMENT_ACCENT = 0xFF9E7328.toInt()
        private const val PARCHMENT_INACTIVE = 0xFF595044.toInt()

        private const val SPLASH_TIMEOUT_MS = 1_500L
        private const val MAX_TRANSLATE_BATCH_ITEMS = 120
        private const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
        private const val EXTRA_START_TAB = "start_tab"
        private const val EXTRA_SHORTCUT_ACTION = "shortcut_action"
        private const val SHORTCUT_ACTION_DRAW_SINGLE = "draw_single"

        internal fun quoteForJs(raw: String): String {
            return JSONObject.quote(raw)
                .replace("\u2028", "\\u2028")
                .replace("\u2029", "\\u2029")
        }

        internal fun resolvePresetTabLabels(lang: String): Triple<String, String, String>? {
            return when (lang) {
                "da" -> Triple("Orakel", "Katalysator", "Seksstjerne")
                "en" -> Triple("Oracle", "Catalyst", "Hexic 666")
                "de" -> Triple("Orakel", "Katalysator", "Hexagramm")
                "sv" -> Triple("Orakel", "Katalysator", "Sexstjärna")
                "no" -> Triple("Orakel", "Katalysator", "Seksstjerne")
                "fi" -> Triple("Oraakkeli", "Katalyytti", "Kuusitähti")
                "es" -> Triple("Oráculo", "Catalizador", "Estrella 666")
                "fr" -> Triple("Oracle", "Catalyseur", "Étoile 666")
                "it" -> Triple("Oracolo", "Catalizzatore", "Stella 666")
                "nl" -> Triple("Orakel", "Katalysator", "Zesster")
                "pt" -> Triple("Oráculo", "Catalisador", "Estrela 666")
                "pl" -> Triple("Wyrocznia", "Katalizator", "Gwiazda 666")
                "uk" -> Triple("Оракул", "Каталізатор", "Зірка 666")
                "tr" -> Triple("Kahin", "Katalizör", "Altıgen 666")
                "ja" -> Triple("オラクル", "触媒", "六芒星")
                "ko" -> Triple("오라클", "촉매", "육각별")
                "zh-CN" -> Triple("神谕", "催化剂", "六芒星")
                "zh-TW" -> Triple("神諭", "催化劑", "六芒星")
                "ar" -> Triple("أوراكل", "محفّز", "نجمة 666")
                else -> null
            }
        }
    }
}
