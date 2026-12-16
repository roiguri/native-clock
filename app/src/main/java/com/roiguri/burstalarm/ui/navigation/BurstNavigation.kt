package com.roiguri.burstalarm.ui.navigation

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.ui.theme.BurstColors

enum class BurstDestination(
    val label: String,
    val icon: ImageVector
) {
    ALARMS("Alarms", Icons.Rounded.Alarm),
    TIMERS("Timers", Icons.Rounded.Timer),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

/**
 * Native Material 3 bottom navigation bar styled with Horological Expressive tokens.
 * Used in portrait and tall centered windows.
 */
@Composable
fun BurstBottomNavigationBar(
    currentDestination: BurstDestination,
    onSelect: (BurstDestination) -> Unit,
    activeTimersCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = BurstColors.SubtleHairline)
        NavigationBar(
            containerColor = BurstColors.Surface,
            tonalElevation = 0.dp
        ) {
            BurstDestination.entries.forEach { destination ->
                val selected = destination == currentDestination
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelect(destination)
                        }
                    },
                    icon = {
                        DestinationIcon(
                            destination = destination,
                            activeTimersCount = activeTimersCount
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BurstColors.OnPrimaryFixedVariant,
                        selectedTextColor = BurstColors.Primary,
                        indicatorColor = BurstColors.PrimaryFixed,
                        unselectedIconColor = BurstColors.OnSurfaceVariant,
                        unselectedTextColor = BurstColors.OnSurfaceVariant
                    )
                )
            }
        }
    }
}

/**
 * Compact start-edge Material 3 NavigationRail for landscape and wide tablet windows,
 * preserving full vertical space for the Polar Dial and Timer controls.
 */
@Composable
fun BurstNavigationRail(
    currentDestination: BurstDestination,
    onSelect: (BurstDestination) -> Unit,
    activeTimersCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Row(modifier = modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = BurstColors.Surface
        ) {
            Spacer(modifier = Modifier.weight(1f))
            BurstDestination.entries.forEach { destination ->
                val selected = destination == currentDestination
                NavigationRailItem(
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelect(destination)
                        }
                    },
                    icon = {
                        DestinationIcon(
                            destination = destination,
                            activeTimersCount = activeTimersCount
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = BurstColors.OnPrimaryFixedVariant,
                        selectedTextColor = BurstColors.Primary,
                        indicatorColor = BurstColors.PrimaryFixed,
                        unselectedIconColor = BurstColors.OnSurfaceVariant,
                        unselectedTextColor = BurstColors.OnSurfaceVariant
                    )
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
        VerticalDivider(thickness = 1.dp, color = BurstColors.SubtleHairline)
    }
}

@Composable
private fun DestinationIcon(
    destination: BurstDestination,
    activeTimersCount: Int
) {
    if (destination == BurstDestination.TIMERS && activeTimersCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = BurstColors.Primary,
                    contentColor = Color.White
                ) {
                    Text(
                        text = activeTimersCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        ) {
            Icon(
                imageVector = destination.icon,
                contentDescription = destination.label
            )
        }
    } else {
        Icon(
            imageVector = destination.icon,
            contentDescription = destination.label
        )
    }
}
