package com.roaa.expensetracker.activity

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.roaa.expensetracker.composable.glass.GlassScene
import com.roaa.expensetracker.composable.glass.GlassSurface
import com.roaa.expensetracker.composable.glass.LocalGlassBackdrop
import com.roaa.expensetracker.composable.glass.liquidGlass
import com.roaa.expensetracker.composable.glass.rememberGlassBackdrop
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.roaa.expensetracker.R
import com.roaa.expensetracker.composable.navigation.AppNavGraph
import com.roaa.expensetracker.composable.navigation.Destinations
import com.roaa.expensetracker.composable.navigation.NavigationManager
import com.roaa.expensetracker.composable.navigation.RootNavGraph
import com.roaa.expensetracker.composable.navigation.navigateToWithSingleTop
import com.roaa.expensetracker.composable.screens.MonthChip
import com.roaa.expensetracker.hilt.AllViewModel
import com.roaa.expensetracker.redesign.AppModel
import com.roaa.expensetracker.redesign.RedesignApp
import com.roaa.expensetracker.redesign.system.Notifier
import com.roaa.expensetracker.redesign.system.scheduleBackgroundWork
import com.roaa.expensetracker.redesign.ui.RedesignTheme
import com.roaa.expensetracker.utilities.convertToWholeMonthName
import com.roaa.expensetracker.utilities.currentDay
import com.roaa.expensetracker.utilities.currentMonth
import com.roaa.expensetracker.utilities.currentYear
import com.roaa.expensetracker.utilities.getPreviousAndNext500Months
import com.roaa.expensetracker.utilities.lockScreenOrientation
import com.roaa.expensetracker.utilities.section1Items
import com.roaa.expensetracker.utilities.section2Items
import com.roaa.expensetracker.utilities.utilityModalClass.defaultCurrency
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.LocalDate

val LocalWindowSize = compositionLocalOf { WindowWidthSizeClass.Compact }
val LocalWindowInsets = compositionLocalOf { PaddingValues(0.dp) }
val LocalErrorMessage = compositionLocalOf { mutableStateOf<String>("") }
val LocalCurrency = compositionLocalOf { defaultCurrency }

@AndroidEntryPoint
class ComposeMainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { model.isOnboarded.value == null }
        if (savedInstanceState == null) openFrom(intent)
        scheduleBackgroundWork(this)

        setContent {
            if (calculateWindowSizeClass(this).widthSizeClass == WindowWidthSizeClass.Compact) {
                lockScreenOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
            }
            RedesignTheme { RedesignApp(model) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFrom(intent)
    }

    override fun onStart() {
        super.onStart()
        model.lock.onForeground()
    }

    override fun onStop() {
        super.onStop()
        model.lock.onBackground()
    }

    /** Remembers what the widget or a notification asked for. */
    private fun openFrom(intent: Intent?) {
        val screen = if (intent?.getBooleanExtra("SHOW_ADD_TRANSACTION", false) == true) AppModel.OPEN_ADD
        else intent?.getStringExtra(Notifier.EXTRA_SCREEN)
        if (screen != null) model.openNext.value = screen
    }
}


/** Navigation drawer around the app's screens, with a month selector on the screens that need one. */
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationDrawer(
    rootNavController: NavHostController,
    navigationManager: NavigationManager,
    allViewModels: AllViewModel,
    startDestination: Destinations
) {

    val section1 = section1Items
    val section2 = section2Items

    val currentBackStackEntry by rootNavController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route?.substringBefore("/")

    //Remember Clicked index state
    var selectedItemIndex by rememberSaveable {
        mutableIntStateOf(0)
    }
    selectedItemIndex = when (currentRoute) {
        Destinations.ListScreen.javaClass.canonicalName -> 0
        Destinations.MonthScreen.javaClass.canonicalName -> 1
        Destinations.DayScreen::class.java.canonicalName -> 2
        else -> 0
    }
    val showAppBar = if (currentRoute in listOf(
            Destinations.ListScreen.javaClass.canonicalName,
            Destinations.MonthScreen.javaClass.canonicalName,
            Destinations.DayScreen::class.java.canonicalName
        )
    ) true else false

    val showMonthFilter = if (currentRoute in listOf(
            Destinations.ListScreen.javaClass.canonicalName,
            Destinations.MonthScreen.javaClass.canonicalName,
        )
    ) true else false


    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val showMonthFilterChips by allViewModels.uiViewModel.showMonthFilterChips.collectAsState()

    // Everything below the chrome is recorded here so the top bar and drawer can refract it
    val sceneBackdrop = rememberLayerBackdrop()
    val drawerShape = RoundedCornerShape(32.dp)
    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        unselectedContainerColor = Color.Transparent,
    )

    CompositionLocalProvider(LocalGlassBackdrop provides rememberGlassBackdrop(sceneBackdrop)) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.2f),
        drawerContent = {
            CompositionLocalProvider(
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable { scope.launch { drawerState.close() } }) {
                    ModalDrawerSheet(
                        Modifier
                            .windowInsetsPadding(WindowInsets.systemBars)
                            .padding(12.dp)
                            .width(304.dp)
                            .liquidGlass(drawerShape, refraction = 24.dp)
                            .clickable(enabled = drawerState.isOpen) { // Close on outside tap
                                scope.launch { drawerState.close() }
                            },
                        drawerShape = drawerShape,
                        drawerContainerColor = Color.Transparent,
                        drawerTonalElevation = 0.dp,
                        windowInsets = WindowInsets(0),
                    ) {
                        Spacer(modifier = Modifier.height(16.dp)) //space (margin) from top
                        Row(
                            modifier = Modifier.padding(20.dp, 8.dp),
                            verticalAlignment = Alignment.CenterVertically

                        ) {
                            Image(
                                painter = painterResource(R.drawable.app_icon),
                                contentDescription = "App icon",
                                modifier = Modifier.size(24.dp),
                            )

                            Text(
                                text = "Expense Tracker",
                                modifier = Modifier.padding(12.dp, 0.dp),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }

                        Spacer(Modifier.height(24.dp))
                        section1.forEachIndexed { index, item ->
                            NavigationDrawerItem(
                                label = {
                                Text(
                                    text = item.title,
                                    modifier = Modifier.padding(12.dp, 0.dp),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                                selected = index == selectedItemIndex,
                                onClick = {
                                    selectedItemIndex = index
                                    scope.launch {
                                        drawerState.close()
                                    }
                                    rootNavController.navigateToWithSingleTop(item.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (index == selectedItemIndex) {
                                            ImageVector.vectorResource(item.selectedIcon)
                                        } else ImageVector.vectorResource(item.unselectedIcon),
                                        contentDescription = item.title,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                badge = {  // Show Badge
                                    item.badgeCount?.let {
                                        Text(
                                            text = item.badgeCount.toString(),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding) //padding between items
                            )
                        }

                        HorizontalDivider(
                            Modifier.padding(5.dp),
                            color = (MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 1f))
                        )

                        section2.forEachIndexed { index, item ->
                            NavigationDrawerItem(
                                label = {
                                Text(
                                    text = item.title,
                                    modifier = Modifier.padding(12.dp, 0.dp),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                                selected = false,
                                onClick = {
                                    scope.launch {
                                        drawerState.close()
                                    }
                                    rootNavController.navigateToWithSingleTop(item.route)

                                },
                                icon = {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(item.unselectedIcon),
                                        contentDescription = item.title,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                badge = {  // Show Badge
                                    item.badgeCount?.let {
                                        Text(
                                            text = item.badgeCount.toString(),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding) //padding between items
                            )
                        }

                    }
                }
            }
        },

        gesturesEnabled = false
    ) {
        val currentYear = currentYear
        val lazyMonthListState = rememberLazyListState()
        val monthList = getPreviousAndNext500Months(LocalDate.now())
        val selectedMonth by allViewModels.uiViewModel.selectedMonth.collectAsState()
        LaunchedEffect(true) {
            lazyMonthListState.scrollToItem(250)
        }
        val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
        CompositionLocalProvider() {
            if (!showAppBar) {
                GlassScene(sceneBackdrop) {
                    AppNavGraph(rootNavController, navigationManager, allViewModels, startDestination)
                }
            } else {
                Scaffold(
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                    containerColor = Color.Transparent,
                    topBar = { //TopBar to show title
                        Column {
                            CenterAlignedTopAppBar(
                                // colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Blue),
                                title = {
                                    GlassSurface(
                                        shape = CircleShape,
                                        refraction = 12.dp,
                                        onClick = {
                                            scope.launch {
                                                allViewModels.uiViewModel.showMonthFilterChips.emit(
                                                    !showMonthFilterChips
                                                )
                                            }
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = convertToWholeMonthName(selectedMonth),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Icon(
                                                Icons.Filled.ArrowDropDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                },
                                navigationIcon = {
                                    GlassSurface(
                                        modifier = Modifier
                                            .padding(start = 12.dp)
                                            .size(44.dp),
                                        shape = CircleShape,
                                        refraction = 10.dp,
                                        onClick = {
                                            scope.launch {
                                                drawerState.apply {
                                                    if (isClosed) open() else close()
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(  //Show Menu Icon on TopBar
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = "Menu",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.align(Alignment.Center),
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent,
                                    scrolledContainerColor = Color.Transparent,
                                ),

                                actions = {
                                    GlassSurface(
                                        modifier = Modifier.size(44.dp),
                                        shape = CircleShape,
                                        refraction = 10.dp,
                                        onClick = {
                                            scope.launch {
                                                lazyMonthListState.animateScrollToItem(250)
                                                allViewModels.uiViewModel.selectedMonth.emit(
                                                    currentMonth
                                                )
                                            }
                                        },
                                    ) {
                                        Text(
                                            text = currentDay,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.align(Alignment.Center),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                },
                                scrollBehavior = scrollBehavior,
                            )
                            AnimatedVisibility(
                                showMonthFilterChips && showMonthFilter,
                            ) {
                                LazyRow(
                                    state = lazyMonthListState,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                ) {
                                    items(monthList) {
                                        MonthChip(
                                            it, currentYear, selectedMonth, {
                                                scope.launch {
                                                    allViewModels.uiViewModel.selectedMonth.emit(it)
                                                }
                                            })
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    GlassScene(sceneBackdrop) {
                        Column(Modifier.padding(innerPadding)) {
                            RootNavGraph(
                                rootNavController, navigationManager, allViewModels, startDestination
                            )
                        }
                    }

                }
            }
        }
    }
    }
}


