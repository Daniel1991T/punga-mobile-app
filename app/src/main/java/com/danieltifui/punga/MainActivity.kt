package com.danieltifui.punga

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.data.settings.SettingsStore
import com.danieltifui.punga.data.settings.ThemeMode          // verifică pachetul exact
import com.danieltifui.punga.ui.comparison.ComparisonScreen
import com.danieltifui.punga.ui.home.HomeScreen
import com.danieltifui.punga.ui.importing.ImportScreen
import com.danieltifui.punga.ui.importing.ImportViewModel
import com.danieltifui.punga.ui.lock.LockScreen
import com.danieltifui.punga.ui.navigation.Destination
import com.danieltifui.punga.ui.navigation.PungaNavigationBar
import com.danieltifui.punga.ui.rules.RulesScreen
import com.danieltifui.punga.ui.salary.SalaryScreen
import com.danieltifui.punga.ui.settings.SettingsScreen
import com.danieltifui.punga.ui.tags.TagsScreen
import com.danieltifui.punga.ui.subscriptions.SubscriptionsScreen
import com.danieltifui.punga.ui.theme.PungaTheme
import com.danieltifui.punga.ui.transactions.TransactionsScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var settings: SettingsStore

    // PDF-urile primite prin „Trimite” sau „Deschide cu”, până le preia importul
    private val sharedPdfs = mutableStateOf<List<Uri>>(emptyList())

    // Blocarea cu amprentă: ecranul de blocare se vede cât timp locked = true
    private val locked = mutableStateOf(false)
    private var backgroundSince: Long? = null      // când a trecut aplicația în fundal

    override fun onCreate(savedInstanceState: Bundle?) {
        setUpSplash(installSplashScreen())
        super.onCreate(savedInstanceState)
        // La pornire: blocată dacă blocarea e activă; la rotire păstrăm starea de dinainte
        locked.value = savedInstanceState?.getBoolean(KEY_LOCKED) ?: settings.lockEnabled.value
        hideFromRecents(settings.lockEnabled.value)
        // La rotirea ecranului intentul e același: nu importăm a doua oară
        if (savedInstanceState == null) sharedPdfs.value = pdfsFrom(intent)
        enableEdgeToEdge()
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            val dark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Iconițele din bara de stare urmează tema aleasă, nu pe cea a sistemului
            SideEffect {
                val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            PungaTheme(dark = dark) {
                val isLocked by locked
                // Păstrează tabul și ecranele deschise cât timp aplicația e blocată
                val appState = rememberSaveableStateHolder()
                if (isLocked) {
                    LockScreen(onUnlock = { authenticate { locked.value = false } })
                } else appState.SaveableStateProvider("app") {
                    var index by rememberSaveable { mutableIntStateOf(0) }
                    var rulesOpen by rememberSaveable { mutableStateOf(false) }
                    var importOpen by rememberSaveable { mutableStateOf(false) }
                    var subscriptionsOpen by rememberSaveable { mutableStateOf(false) }
                    var tagsOpen by rememberSaveable { mutableStateOf(false) }

                    // PDF-uri trimise către Pungă: deschidem importul și pornim direct
                    val importViewModel: ImportViewModel = hiltViewModel()
                    val shared by sharedPdfs
                    LaunchedEffect(shared) {
                        if (shared.isEmpty()) return@LaunchedEffect
                        rulesOpen = false
                        subscriptionsOpen = false
                        tagsOpen = false
                        importOpen = true
                        importViewModel.importPdfs(shared)
                        sharedPdfs.value = emptyList()
                    }

                    // Categoria aleasă în Acasă cu „Vezi toate”, până o preia ecranul Tranzacții
                    var pendingCategory by rememberSaveable { mutableStateOf<String?>(null) }
                    // „Verifică tranzacțiile” după import: deschide Tranzacții pe „De verificat”
                    var pendingReview by rememberSaveable { mutableStateOf(false) }
                    val destination = Destination.entries[index]

                    Scaffold(
                        bottomBar = {
                            // Ecranul de import e pe tot ecranul, ca în design
                            if (!importOpen && !subscriptionsOpen) {
                                PungaNavigationBar(destination) {
                                    index = it.ordinal
                                    rulesOpen = false          // ieșim din Reguli când schimbi tabul
                                    tagsOpen = false
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(Modifier.padding(innerPadding).fillMaxSize()) {
                            if (importOpen) {
                                ImportScreen(
                                    onClose = { importOpen = false },
                                    onShowMonth = {
                                        importOpen = false
                                        rulesOpen = false
                                        index = Destination.Home.ordinal
                                    },
                                    onReview = {
                                        importOpen = false
                                        rulesOpen = false
                                        pendingReview = true
                                        index = Destination.Transactions.ordinal
                                    }
                                )
                            } else if (subscriptionsOpen) {
                                SubscriptionsScreen(onBack = { subscriptionsOpen = false })
                            } else if (rulesOpen) {
                                RulesScreen(onBack = { rulesOpen = false })
                            } else if (tagsOpen) {
                                TagsScreen(onBack = { tagsOpen = false })
                            } else when (destination) {
                                Destination.Home -> HomeScreen(
                                    onOpenImport = { importOpen = true },
                                    onOpenSubscriptions = { subscriptionsOpen = true },
                                    onOpenTransactions = { category ->
                                        pendingCategory = category
                                        index = Destination.Transactions.ordinal
                                    },
                                    onOpenRules = { rulesOpen = true }
                                )
                                Destination.Transactions -> TransactionsScreen(
                                    initialCategory = pendingCategory,
                                    onInitialCategoryConsumed = { pendingCategory = null },
                                    initialReviewOnly = pendingReview,
                                    onInitialReviewConsumed = { pendingReview = false }
                                )
                                Destination.Comparison -> ComparisonScreen()
                                Destination.Salary -> SalaryScreen()
                                Destination.Settings -> SettingsScreen(
                                    onOpenRules = { rulesOpen = true },
                                    onOpenTags = { tagsOpen = true },
                                    lockAvailable = canAuthenticate(),
                                    onEnableLock = {
                                        // Pornim blocarea doar după o deblocare reușită: așa știm că merge
                                        authenticate {
                                            settings.setLockEnabled(true)
                                            hideFromRecents(true)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Splash-ul animat: rămâne cât rulează animația pungii, apoi iconița crește ușor și dispare
    private fun setUpSplash(splash: SplashScreen) {
        // Animația există doar pe Android 12+; pe versiunile vechi nu întârziem pornirea
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val start = SystemClock.uptimeMillis()
            splash.setKeepOnScreenCondition { SystemClock.uptimeMillis() - start < SPLASH_ANIMATION_MS }
        }
        splash.setOnExitAnimationListener { provider ->
            provider.iconView.animate()
                .scaleX(1.15f).scaleY(1.15f)
                .setDuration(SPLASH_EXIT_MS)
                .start()
            provider.view.animate()
                .alpha(0f)
                .setDuration(SPLASH_EXIT_MS)
                .withEndAction { provider.remove() }
                .start()
        }
    }

    override fun onStart() {
        super.onStart()
        // Revenire după mai mult de un minut în fundal: blocăm din nou
        val since = backgroundSince
        if (settings.lockEnabled.value && since != null && SystemClock.elapsedRealtime() - since > RELOCK_AFTER_MS) {
            locked.value = true
        }
        backgroundSince = null
        hideFromRecents(settings.lockEnabled.value)
    }

    override fun onStop() {
        super.onStop()
        backgroundSince = SystemClock.elapsedRealtime()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LOCKED, locked.value)
    }

    // Amprentă, față sau PIN-ul telefonului
    private fun canAuthenticate(): Boolean =
        BiometricManager.from(this).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

    private fun authenticate(onSuccess: () -> Unit) {
        // Dacă între timp ai scos amprenta și PIN-ul din telefon, nu te lăsăm blocat pe dinafară
        if (!canAuthenticate()) {
            settings.setLockEnabled(false)
            hideFromRecents(false)
            locked.value = false
            return
        }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            }
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Deblochează Pungă")
                .setSubtitle("Cu amprenta, fața sau PIN-ul telefonului")
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build()
        )
    }

    // Cu blocarea pornită, lista de aplicații recente nu arată sumele (Android 13+).
    // Capturile de ecran rămân permise.
    private fun hideFromRecents(hide: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(!hide)
    }

    private companion object {
        const val KEY_LOCKED = "locked"
        const val RELOCK_AFTER_MS = 60_000L
        const val SPLASH_ANIMATION_MS = 900L      // la fel ca windowSplashScreenAnimationDuration
        const val SPLASH_EXIT_MS = 250L
        const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }

    // Aplicația era deja deschisă (launchMode singleTask): intentul nou ajunge aici
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pdfsFrom(intent).takeIf { it.isNotEmpty() }?.let { sharedPdfs.value = it }
    }

    // PDF-urile din „Trimite” (EXTRA_STREAM: unul sau o listă) sau din „Deschide cu” (data)
    private fun pdfsFrom(intent: Intent?): List<Uri> = when (intent?.action) {
        Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        Intent.ACTION_SEND_MULTIPLE ->
            IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        Intent.ACTION_VIEW -> listOfNotNull(intent.data)
        else -> emptyList()
    }
}
