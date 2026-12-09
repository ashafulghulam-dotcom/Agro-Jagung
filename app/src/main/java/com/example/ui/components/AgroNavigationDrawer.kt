package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.util.AppThemeMode

enum class DrawerMenuDestination {
    HOME,
    HARVEST,
    MARKET,
    FINANCE,
    WEATHER,
    CALENDAR_ROI,
    CALCULATOR,
    EXPORT_REPORT,
    SMART_ALERTS,
    ABOUT
}

@Composable
fun AgroDrawerSheetContent(
    farmerName: String,
    farmerEmail: String,
    isOnline: Boolean,
    hasPendingWrites: Boolean,
    plotsCount: Int,
    harvestsCount: Int,
    activeAlertsCount: Int,
    dueCalendarTasksCount: Int,
    currentDestination: DrawerMenuDestination,
    themeMode: AppThemeMode,
    onSelectDestination: (DrawerMenuDestination) -> Unit,
    onCycleThemeMode: () -> Unit,
    onSignOut: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.width(310.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp)
        ) {
            // Executive Branded Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF144B2C),
                                Color(0xFF1F6E42)
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0x33FFFFFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Eco,
                                contentDescription = null,
                                tint = Color(0xFFFFE5A8),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC7F2D4)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = farmerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (farmerEmail.isNotBlank()) {
                        Text(
                            text = farmerEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0x2BFFFFFF),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "$plotsCount Lahan • $harvestsCount Panen",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = if (isOnline) Color(0x334ADE80) else Color(0x33FBBF24),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = when {
                                    !isOnline -> "Offline"
                                    hasPendingWrites -> "Sinkron..."
                                    else -> "Real-Time"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            DrawerSectionLabel("OPERASIONAL UTAMA")

            NavigationDrawerItem(
                label = { Text("Beranda Hulu-Hilir") },
                icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                selected = currentDestination == DrawerMenuDestination.HOME,
                onClick = { onSelectDestination(DrawerMenuDestination.HOME) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_home")
            )
            NavigationDrawerItem(
                label = { Text("Manajemen Panen & Lahan") },
                icon = { Icon(Icons.Filled.Agriculture, contentDescription = null) },
                selected = currentDestination == DrawerMenuDestination.HARVEST,
                onClick = { onSelectDestination(DrawerMenuDestination.HARVEST) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_harvest")
            )
            NavigationDrawerItem(
                label = { Text("Analisis Pasar & Pengepul") },
                icon = { Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null) },
                selected = currentDestination == DrawerMenuDestination.MARKET,
                onClick = { onSelectDestination(DrawerMenuDestination.MARKET) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_market")
            )
            NavigationDrawerItem(
                label = { Text("Keuangan Bulanan & Pupuk") },
                icon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null) },
                selected = currentDestination == DrawerMenuDestination.FINANCE,
                onClick = { onSelectDestination(DrawerMenuDestination.FINANCE) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_finance")
            )
            NavigationDrawerItem(
                label = { Text("Cuaca & Panduan Rawat") },
                icon = { Icon(Icons.Filled.WbSunny, contentDescription = null) },
                selected = currentDestination == DrawerMenuDestination.WEATHER,
                onClick = { onSelectDestination(DrawerMenuDestination.WEATHER) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_weather")
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp))
            DrawerSectionLabel("ALAT PROFESIONAL")

            NavigationDrawerItem(
                label = { Text(stringResource(R.string.menu_calendar_roi)) },
                icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                badge = {
                    if (dueCalendarTasksCount > 0) {
                        Badge { Text(dueCalendarTasksCount.toString()) }
                    }
                },
                selected = currentDestination == DrawerMenuDestination.CALENDAR_ROI,
                onClick = { onSelectDestination(DrawerMenuDestination.CALENDAR_ROI) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_calendar_roi")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.menu_calculator)) },
                icon = { Icon(Icons.Filled.Calculate, contentDescription = null) },
                selected = currentDestination == DrawerMenuDestination.CALCULATOR,
                onClick = { onSelectDestination(DrawerMenuDestination.CALCULATOR) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_calculator")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.menu_export_report)) },
                icon = { Icon(Icons.Filled.Assessment, contentDescription = null) },
                selected = currentDestination == DrawerMenuDestination.EXPORT_REPORT,
                onClick = { onSelectDestination(DrawerMenuDestination.EXPORT_REPORT) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_export")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.menu_smart_alerts)) },
                icon = { Icon(Icons.Filled.NotificationsActive, contentDescription = null) },
                badge = {
                    if (activeAlertsCount > 0) {
                        Badge { Text(activeAlertsCount.toString()) }
                    }
                },
                selected = currentDestination == DrawerMenuDestination.SMART_ALERTS,
                onClick = { onSelectDestination(DrawerMenuDestination.SMART_ALERTS) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_alerts")
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp))
            DrawerSectionLabel("PENGATURAN & AKUN")

            NavigationDrawerItem(
                label = { Text("Tema: ${themeMode.label}") },
                icon = { Icon(Icons.Filled.DarkMode, contentDescription = null) },
                selected = false,
                onClick = onCycleThemeMode,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_theme_toggle")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.menu_about)) },
                icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                selected = currentDestination == DrawerMenuDestination.ABOUT,
                onClick = { onSelectDestination(DrawerMenuDestination.ABOUT) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_about")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.sign_out)) },
                icon = {
                    Icon(
                        Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                selected = false,
                onClick = onSignOut,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_sign_out")
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.copyright_notice),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
    )
}
