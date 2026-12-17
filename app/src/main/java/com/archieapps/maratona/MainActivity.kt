package com.archieapps.maratona

import com.archieapps.maratona.ui.design.HeaderBar
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.archieapps.maratona.core.session.Session
import com.archieapps.maratona.ui.component.LocalMaratonaSnackbar
import com.archieapps.maratona.ui.container
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.design.MaratonaTheme
import com.archieapps.maratona.ui.feature.login.LoginScreen
import com.archieapps.maratona.ui.navigation.MaratonaNavHost
import com.archieapps.maratona.ui.navigation.Route
import com.archieapps.maratona.ui.navigation.TopLevel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaratonaTheme {
                MaratonaRoot()
            }
        }
    }
}

@Composable
private fun MaratonaRoot() {
    val app = container()
    val session by app.session.session.collectAsStateWithLifecycle(initialValue = null as Session?)
    val current = session

    when {
        current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        !current.signedIn -> LoginScreen()
        else -> MaratonaApp()
    }
}

@Composable
private fun MaratonaApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val snackbar = remember { SnackbarHostState() }
    val palette = LocalMaratonaPalette.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val barColors = NavigationBarItemDefaults.colors()
    val railColors = NavigationRailItemDefaults.colors()
    val itemColors = TopLevel.entries.associateWith { destination ->
        val accent = MaterialTheme.colorScheme.onSurface
        NavigationSuiteDefaults.itemColors(
            navigationBarItemColors = barColors.copy(
                selectedIconColor = accent,
                selectedTextColor = accent,
                selectedIndicatorColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = muted,
                unselectedTextColor = muted,
            ),
            navigationRailItemColors = railColors.copy(
                selectedIconColor = accent,
                selectedTextColor = accent,
                selectedIndicatorColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = muted,
                unselectedTextColor = muted,
            ),
        )
    }

    CompositionLocalProvider(LocalMaratonaSnackbar provides snackbar) {
        NavigationSuiteScaffold(
            containerColor = MaterialTheme.colorScheme.background,
            navigationSuiteColors = NavigationSuiteDefaults.colors(
                navigationBarContainerColor = HeaderBar,
                navigationRailContainerColor = HeaderBar,
            ),
            navigationSuiteItems = {
                TopLevel.entries.forEach { destination ->
                    item(
                        colors = itemColors.getValue(destination),
                        icon = { Icon(painterResource(destination.icon), contentDescription = destination.label) },
                        label = { Text(destination.label, maxLines = 1, softWrap = false) },
                        selected = backStackEntry?.destination?.hasRoute(destination.route::class) == true,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(Route.Home) { inclusive = destination.route == Route.Home }
                                launchSingleTop = true
                            }
                        },
                    )
                }
            },
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(snackbar) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = MaterialTheme.shapes.medium,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            actionColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            ) { innerPadding ->
                MaratonaNavHost(
                    navController = navController,
                    modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
                )
            }
        }
    }
}
