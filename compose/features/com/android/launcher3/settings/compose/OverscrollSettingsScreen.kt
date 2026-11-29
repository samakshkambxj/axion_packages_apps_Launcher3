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

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.android.axion.compose.preferences.PreferenceGroup
import com.android.launcher3.LauncherPrefs
import com.android.launcher3.R

@Composable
internal fun OverscrollScreen() {
    PreferenceGroup(title = stringResource(R.string.overscroll_settings_title)) {
        item {
            IntSliderPreference(
                item = LauncherPrefs.OVERSCROLL_STIFFNESS,
                titleRes = R.string.overscroll_stiffness_title,
                min = 50,
                max = 1000,
                defaultValue = 200,
                interval = 10,
                valueLabel = { it.toString() },
            )
        }
        item {
            IntSliderPreference(
                item = LauncherPrefs.OVERSCROLL_DAMPING_RATIO,
                titleRes = R.string.overscroll_damping_title,
                min = 10,
                max = 100,
                defaultValue = 50,
                interval = 5,
                valueLabel = { stringResource(R.string.home_settings_percent_value, it) },
            )
        }
        item {
            IntSliderPreference(
                item = LauncherPrefs.OVERSCROLL_MAX_STRETCH,
                titleRes = R.string.overscroll_max_stretch_title,
                min = 5,
                max = 40,
                defaultValue = 15,
                interval = 1,
                valueLabel = { stringResource(R.string.home_settings_percent_value, it) },
            )
        }
        item {
            IntSliderPreference(
                item = LauncherPrefs.OVERSCROLL_VELOCITY_SCALE,
                titleRes = R.string.overscroll_velocity_scale_title,
                min = 10,
                max = 200,
                defaultValue = 60,
                interval = 5,
                valueLabel = { stringResource(R.string.home_settings_percent_value, it) },
            )
        }
    }
}
