package com.danieltifui.punga

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.data.settings.SettingsStore
import com.danieltifui.punga.data.settings.ThemeMode          // verifică pachetul exact
import com.danieltifui.punga.ui.comparison.ComparisonScreen
import com.danieltifui.punga.ui.home.HomeScreen
import com.danieltifui.punga.ui.importing.ImportScreen
import com.danieltifui.punga.ui.importing.ImportViewModel
import com.danieltifui.punga.ui.navigation.Destination
import com.danieltifui.punga.ui.navigation.PungaNavigationBar
import com.danieltifui.punga.ui.rules.RulesScreen
import com.danieltifui.punga.ui.settings.SettingsScreen
import com.danieltifui.punga.ui.tags.TagsScreen
import com.danieltifui.punga.ui.subscriptions.SubscriptionsScreen
import com.danieltifui.punga.ui.theme.PungaTheme
import com.danieltifui.punga.ui.transactions.TransactionsScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settings: SettingsStore

    // PDF primit prin „Trimite” sau „Deschide cu”, până îl preia importul
    private val sharedPdf = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // La rotirea ecranului intentul e același: nu importăm a doua oară
        if (savedInstanceState == null) sharedPdf.value = pdfFrom(intent)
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
                var index by rememberSaveable { mutableIntStateOf(0) }
                var rulesOpen by rememberSaveable { mutableStateOf(false) }
                var importOpen by rememberSaveable { mutableStateOf(false) }
                var subscriptionsOpen by rememberSaveable { mutableStateOf(false) }
                var tagsOpen by rememberSaveable { mutableStateOf(false) }

                // Un PDF trimis către Pungă: deschidem importul și pornim direct
                val importViewModel: ImportViewModel = hiltViewModel()
                val shared by sharedPdf
                LaunchedEffect(shared) {
                    val uri = shared ?: return@LaunchedEffect
                    rulesOpen = false
                    subscriptionsOpen = false
                    tagsOpen = false
                    importOpen = true
                    importViewModel.importPdf(uri)
                    sharedPdf.value = null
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
                            Destination.Settings -> SettingsScreen(
                                onOpenRules = { rulesOpen = true },
                                onOpenTags = { tagsOpen = true }
                            )
                        }
                    }
                }
            }
        }
    }

    // Aplicația era deja deschisă (launchMode singleTask): intentul nou ajunge aici
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pdfFrom(intent)?.let { sharedPdf.value = it }
    }

    // PDF-ul din „Trimite” (EXTRA_STREAM) sau din „Deschide cu” (data)
    private fun pdfFrom(intent: Intent?): Uri? = when (intent?.action) {
        Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        Intent.ACTION_VIEW -> intent.data
        else -> null
    }
}
