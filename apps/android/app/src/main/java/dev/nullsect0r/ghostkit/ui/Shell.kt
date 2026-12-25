package dev.nullsect0r.ghostkit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.ui.theme.StateView
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import dev.nullsect0r.ghostkit.ui.theme.Type

enum class Tab(val label: Int, val icon: ImageVector) {
    DETECTOR(R.string.tab_detector, Icons.Outlined.Radar),
    MAP(R.string.tab_map, Icons.Outlined.Map),
    GUIDES(R.string.tab_guides, Icons.AutoMirrored.Outlined.MenuBook),
    SETTINGS(R.string.tab_settings, Icons.Outlined.Settings),
}

/** The four tabs. Pass [tabState] to choose a tab from inside one (the Detector's score opens Guides). */
@Composable
fun Shell(
    detector: @Composable (Modifier) -> Unit, map: @Composable (Modifier) -> Unit, guides: @Composable (Modifier) -> Unit, settings: @Composable (Modifier) -> Unit,
    tabState: MutableState<Tab> = rememberSaveable { mutableStateOf(Tab.DETECTOR) },
) {
    var tab by tabState
    Scaffold(
        containerColor = Tokens.ink,
        bottomBar = {
            NavigationBar(containerColor = Tokens.ink2, tonalElevation = androidx.compose.ui.unit.Dp(0f)) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t, onClick = { tab = t },
                        icon = { Icon(t.icon, null) }, label = { Text(stringResource(t.label), style = Type.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Tokens.ink, selectedTextColor = Tokens.accentBright, indicatorColor = Tokens.accent,
                            unselectedIconColor = Tokens.paper, unselectedTextColor = Tokens.paper,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        val m = Modifier.padding(pad)
        when (tab) {
            Tab.DETECTOR -> detector(m)
            Tab.MAP -> map(m)
            Tab.GUIDES -> guides(m)
            Tab.SETTINGS -> settings(m)
        }
    }
}

@Composable
fun ComingSoon(title: Int, body: Int, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Tokens.ink).verticalScroll(rememberScrollState())) {
        StateView(Icons.Outlined.Map, stringResource(title), stringResource(body))
    }
}
