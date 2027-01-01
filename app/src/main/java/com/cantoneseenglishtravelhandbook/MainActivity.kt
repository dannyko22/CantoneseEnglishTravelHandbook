package com.cantoneseenglishtravelhandbook

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cantoneseenglishtravelhandbook.ads.BannerAdView
import com.cantoneseenglishtravelhandbook.ads.InterstitialAdManager
import com.cantoneseenglishtravelhandbook.ui.HandbookViewModel
import com.cantoneseenglishtravelhandbook.ui.screens.AboutScreen
import com.cantoneseenglishtravelhandbook.ui.screens.CategoriesScreen
import com.cantoneseenglishtravelhandbook.ui.screens.FavoritesScreen
import com.cantoneseenglishtravelhandbook.ui.screens.NoteEditorScreen
import com.cantoneseenglishtravelhandbook.ui.screens.NotepadListScreen
import com.cantoneseenglishtravelhandbook.ui.screens.PhrasesScreen
import com.cantoneseenglishtravelhandbook.ui.theme.CantoneseSpeakTheme
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.launch

object Routes {
    const val CATEGORIES = "categories"
    const val FAVORITES = "favorites"
    const val PHRASES = "phrases/{category}"
    const val NOTEPAD = "notepad"
    const val NOTE_EDITOR = "note_editor?noteId={noteId}"
    const val ABOUT = "about"

    fun phrases(category: String): String = "phrases/${Uri.encode(category)}"
    fun noteEditor(noteId: Int? = null): String =
        if (noteId != null) "note_editor?noteId=$noteId" else "note_editor"
}

class MainActivity : ComponentActivity() {

    private val viewModel: HandbookViewModel by viewModels {
        val app = application as CantoneseSpeakApp
        HandbookViewModel.Factory(app.repository, app.ttsManager)
    }

    private lateinit var interstitialAdManager: InterstitialAdManager
    private var categoryOpensCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        interstitialAdManager = InterstitialAdManager(
            context = applicationContext,
            adUnitId = getString(R.string.admob_interstitial_id),
        ).apply { preload() }

        setContent {
            CantoneseSpeakTheme {
                CantoneseSpeakRoot(
                    viewModel = viewModel,
                    onCategorySelected = { category, navigate ->
                        categoryOpensCount++
                        if (categoryOpensCount % 5 == 0) {
                            interstitialAdManager.showIfReady(this) {
                                navigate(category)
                            }
                        } else {
                            navigate(category)
                        }
                    },
                    onOpenPlayStoreApps = {
                        openUrl("https://play.google.com/store/apps/developer?id=Danny%20Ko&hl=en")
                    },
                    onRateApp = { requestInAppReview() },
                    onInstallGoogleTts = {
                        openUrl("https://play.google.com/store/apps/details?id=com.google.android.tts")
                    },
                )
            }
        }
    }

    private fun requestInAppReview() {
        val manager = ReviewManagerFactory.create(this)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                manager.launchReviewFlow(this, task.result)
            } else {
                openPlayStoreListing()
            }
        }
    }

    private fun openPlayStoreListing() {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName"),
        )
        try {
            startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            openUrl("https://play.google.com/store/apps/details?id=$packageName")
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "No app available to open link.", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun CantoneseSpeakRoot(
    viewModel: HandbookViewModel,
    onCategorySelected: (String, (String) -> Unit) -> Unit,
    onOpenPlayStoreApps: () -> Unit,
    onRateApp: () -> Unit,
    onInstallGoogleTts: () -> Unit,
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    val isTopLevel = currentRoute in setOf(Routes.CATEGORIES, Routes.FAVORITES, Routes.NOTEPAD)

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val sharedBottomBar: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            BannerAdView()
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AppBottomNavigationBar(
                currentRoute = currentRoute,
                favoriteCount = favoriteIds.size,
                onSelectTab = { route -> switchTab(route) },
            )
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isTopLevel,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Cantonese Speak",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                )
                Text(
                    text = "Cantonese–English Travel Handbook",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))

                NavigationDrawerItem(
                    label = { Text("Phrasebook") },
                    selected = currentRoute == Routes.CATEGORIES,
                    onClick = {
                        scope.launch { drawerState.close() }
                        switchTab(Routes.CATEGORIES)
                    },
                    icon = { Icon(Icons.Outlined.Translate, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Favorites") },
                    selected = currentRoute == Routes.FAVORITES,
                    onClick = {
                        scope.launch { drawerState.close() }
                        switchTab(Routes.FAVORITES)
                    },
                    icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Notepad") },
                    selected = currentRoute == Routes.NOTEPAD,
                    onClick = {
                        scope.launch { drawerState.close() }
                        switchTab(Routes.NOTEPAD)
                    },
                    icon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                NavigationDrawerItem(
                    label = { Text("My Other Apps") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenPlayStoreApps()
                    },
                    icon = { Icon(Icons.Outlined.Apps, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Rate this App") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onRateApp()
                    },
                    icon = { Icon(Icons.Outlined.StarRate, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("About & Privacy Policy") },
                    selected = currentRoute == Routes.ABOUT,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Routes.ABOUT)
                    },
                    icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
            }
        },
    ) {
        AppNavHost(
            navController = navController,
            viewModel = viewModel,
            onOpenDrawer = { scope.launch { drawerState.open() } },
            onCategorySelected = onCategorySelected,
            onRateApp = onRateApp,
            onInstallGoogleTts = onInstallGoogleTts,
            sharedBottomBar = sharedBottomBar,
        )
    }
}

@Composable
private fun AppBottomNavigationBar(
    currentRoute: String?,
    favoriteCount: Int,
    onSelectTab: (String) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        NavigationBarItem(
            selected = currentRoute == Routes.CATEGORIES,
            onClick = { onSelectTab(Routes.CATEGORIES) },
            icon = {
                Icon(
                    imageVector = if (currentRoute == Routes.CATEGORIES) {
                        Icons.Filled.Translate
                    } else {
                        Icons.Outlined.Translate
                    },
                    contentDescription = "Phrasebook",
                )
            },
            label = { Text("Phrasebook") },
        )
        NavigationBarItem(
            selected = currentRoute == Routes.FAVORITES,
            onClick = { onSelectTab(Routes.FAVORITES) },
            icon = {
                BadgedBox(
                    badge = {
                        if (favoriteCount > 0) {
                            Badge { Text(if (favoriteCount > 99) "99+" else "$favoriteCount") }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (currentRoute == Routes.FAVORITES) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Outlined.FavoriteBorder
                        },
                        contentDescription = "Favorites",
                    )
                }
            },
            label = { Text("Favorites") },
        )
        NavigationBarItem(
            selected = currentRoute == Routes.NOTEPAD,
            onClick = { onSelectTab(Routes.NOTEPAD) },
            icon = {
                Icon(
                    imageVector = if (currentRoute == Routes.NOTEPAD) {
                        Icons.Filled.EditNote
                    } else {
                        Icons.Outlined.EditNote
                    },
                    contentDescription = "Notepad",
                )
            },
            label = { Text("Notepad") },
        )
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    viewModel: HandbookViewModel,
    onOpenDrawer: () -> Unit,
    onCategorySelected: (String, (String) -> Unit) -> Unit,
    onRateApp: () -> Unit,
    onInstallGoogleTts: () -> Unit,
    sharedBottomBar: @Composable () -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = Routes.CATEGORIES,
    ) {
        composable(Routes.CATEGORIES) {
            CategoriesScreen(
                viewModel = viewModel,
                onOpenDrawer = onOpenDrawer,
                onCategoryClick = { category ->
                    onCategorySelected(category) { target ->
                        navController.navigate(Routes.phrases(target))
                    }
                },
                onRateApp = onRateApp,
                onInstallGoogleTts = onInstallGoogleTts,
                bottomBar = sharedBottomBar,
            )
        }

        composable(Routes.FAVORITES) {
            FavoritesScreen(
                viewModel = viewModel,
                onOpenDrawer = onOpenDrawer,
                onInstallGoogleTts = onInstallGoogleTts,
                bottomBar = sharedBottomBar,
            )
        }

        composable(
            route = Routes.PHRASES,
            arguments = listOf(navArgument("category") { type = NavType.StringType }),
        ) { backStackEntry ->
            val category = Uri.decode(backStackEntry.arguments?.getString("category").orEmpty())
            PhrasesScreen(
                category = category,
                viewModel = viewModel,
                onBack = {
                    viewModel.stopSpeaking()
                    navController.popBackStack()
                },
                onInstallGoogleTts = onInstallGoogleTts,
            )
        }

        composable(Routes.NOTEPAD) {
            NotepadListScreen(
                viewModel = viewModel,
                onOpenDrawer = onOpenDrawer,
                onAddNote = { navController.navigate(Routes.noteEditor()) },
                onEditNote = { noteId -> navController.navigate(Routes.noteEditor(noteId)) },
                bottomBar = sharedBottomBar,
            )
        }

        composable(
            route = Routes.NOTE_EDITOR,
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            ),
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments?.getInt("noteId") ?: -1
            NoteEditorScreen(
                noteId = rawId.takeIf { it > 0 },
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.ABOUT) {
            AboutScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
