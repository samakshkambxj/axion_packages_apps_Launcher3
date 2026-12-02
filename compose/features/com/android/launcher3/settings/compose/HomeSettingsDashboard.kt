/*
 * Copyright 2025-2026 AxionOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.launcher3.settings.compose

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.axion.compose.preferences.FeatureCard
import com.android.axion.compose.preferences.PreferenceGroup
import com.android.launcher3.R
import com.android.launcher3.settings.SettingsActivity

@Composable
internal fun DashboardScreen(
    activity: SettingsActivity,
    onNavigate: (String) -> Unit,
) {
    PreferenceGroup(spacing = 12.dp) {
        item {
            DashboardHeroTile(
                titleRes = R.string.home_settings_general_title,
                summaryRes = R.string.home_settings_general_summary,
                iconRes = R.drawable.ic_home_settings_general,
                onClick = { onNavigate(HomeSettingsRoutes.GENERAL) },
            )
        }
        item {
            DashboardTileRow {
                DashboardTile(
                    titleRes = R.string.home_screen,
                    summaryRes = R.string.home_settings_home_summary,
                    iconRes = R.drawable.ic_home_settings_home,
                    onClick = { onNavigate(HomeSettingsRoutes.HOME) },
                    modifier = Modifier.weight(1f),
                )
                DashboardTile(
                    titleRes = R.string.home_settings_overview_category,
                    summaryRes = R.string.home_settings_overview_summary,
                    iconRes = R.drawable.ic_home_settings_overview,
                    onClick = { onNavigate(HomeSettingsRoutes.OVERVIEW) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            DashboardTileRow {
                DashboardTile(
                    titleRes = R.string.all_apps_drawer_settings_title,
                    summaryRes = R.string.home_settings_all_apps_summary,
                    iconRes = R.drawable.ic_home_settings_all_apps,
                    onClick = { onNavigate(HomeSettingsRoutes.ALL_APPS) },
                    modifier = Modifier.weight(1f),
                )
                DashboardTile(
                    titleRes = R.string.home_settings_search_title,
                    summaryRes = R.string.home_settings_search_summary,
                    iconRes = R.drawable.ic_home_settings_search,
                    onClick = { onNavigate(HomeSettingsRoutes.SEARCH) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            DashboardTileRow {
                DashboardTile(
                    titleRes = R.string.home_settings_backup_title,
                    summaryRes = R.string.home_settings_backup_summary,
                    iconRes = R.drawable.ic_home_settings_backup,
                    onClick = { onNavigate(HomeSettingsRoutes.BACKUP) },
                    modifier = Modifier.weight(1f),
                )
                DashboardTile(
                    titleRes = R.string.home_settings_about_title,
                    summaryRes = R.string.home_settings_about_summary,
                    iconRes = R.drawable.ic_info_no_shadow,
                    onClick = { onNavigate(HomeSettingsRoutes.ABOUT) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DashboardTileRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun DashboardTile(
    @StringRes titleRes: Int,
    @StringRes summaryRes: Int,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FeatureCard(
        title = stringResource(titleRes),
        summary = stringResource(summaryRes),
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp),
        )
    }
}

@Composable
private fun DashboardHeroTile(
    @StringRes titleRes: Int,
    @StringRes summaryRes: Int,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(summaryRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
