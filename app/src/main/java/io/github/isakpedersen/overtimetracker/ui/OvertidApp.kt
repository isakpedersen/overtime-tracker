package io.github.isakpedersen.overtimetracker.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.ui.theme.Accent
import io.github.isakpedersen.overtimetracker.ui.theme.AccentContainer
import io.github.isakpedersen.overtimetracker.ui.theme.Background
import io.github.isakpedersen.overtimetracker.ui.theme.Muted
import io.github.isakpedersen.overtimetracker.ui.theme.NavBackground
import io.github.isakpedersen.overtimetracker.ui.theme.OnBackground
import io.github.isakpedersen.overtimetracker.ui.theme.Outline
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidText

private enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    Timer(R.string.tab_timer, R.drawable.ic_stopwatch),
    Log(R.string.tab_log, R.drawable.ic_calendar),
    Bank(R.string.tab_bank, R.drawable.ic_bank),
}

@Composable
fun OvertidApp() {
    var selectedTab by rememberSaveable { mutableStateOf(Tab.Timer) }

    Scaffold(
        containerColor = Background,
        contentColor = OnBackground,
        contentWindowInsets = WindowInsets(),
        bottomBar = {
            Column {
                HorizontalDivider(thickness = 1.dp, color = Outline)
                NavigationBar(containerColor = NavBackground) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == selectedTab,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    painter = painterResource(tab.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                            label = {
                                Text(stringResource(tab.label), style = OvertidText.TabLabel)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent,
                                selectedTextColor = Accent,
                                indicatorColor = AccentContainer,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                Tab.Timer -> TimerScreen()
                Tab.Log -> LogScreen()
                Tab.Bank -> BankScreen()
            }
        }
    }
}

/** The header's top padding from the design, made larger if the status bar would reach into it. */
@Composable
internal fun headerTopPadding(design: Dp): Dp =
    max(design, WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp)
