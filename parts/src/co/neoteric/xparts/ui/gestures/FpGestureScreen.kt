/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: Project Infinity X
 * SPDX-License-Identifier: Apache-2.0
 */

package co.neoteric.xparts.ui.gestures

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import co.neoteric.xparts.R
import co.neoteric.xparts.ui.components.ExpressiveFooter
import co.neoteric.xparts.ui.components.ExpressiveGroup
import co.neoteric.xparts.ui.components.ExpressiveRow
import co.neoteric.xparts.ui.components.ExpressiveScaffold
import co.neoteric.xparts.ui.components.ExpressiveScreen
import co.neoteric.xparts.ui.components.ExpressiveSwitchRow

private val ACTIONS = listOf(
    1 to R.string.action_screenshot,
    2 to R.string.action_assistant,
    3 to R.string.action_play_pause,
    4 to R.string.action_notifications,
    5 to R.string.action_camera,
    6 to R.string.action_flashlight,
    7 to R.string.action_mute,
    8 to R.string.action_vibrate,
    9 to R.string.action_volume,
    10 to R.string.action_sleep,
)

@Composable
fun FpGestureScreen(
    viewModel: FpGestureViewModel,
    onBackPressed: () -> Unit
) {
    val isEnabled by viewModel.isEnabled.collectAsState()
    val selectedAction by viewModel.selectedAction.collectAsState()

    ExpressiveScaffold(
        title = stringResource(R.string.fp_gestures_title),
        onBack = onBackPressed,
    ) { padding ->
        ExpressiveScreen(modifier = Modifier.padding(padding)) {
            ExpressiveGroup(title = "") {
                item {
                    ExpressiveSwitchRow(
                        titleText = stringResource(R.string.fp_double_tap_enable),
                        summaryText = null,
                        isChecked = isEnabled,
                        onChange = { viewModel.toggleEnabled(it) },
                    )
                }
            }

            if (isEnabled) {
                ExpressiveGroup(title = stringResource(R.string.fp_double_tap_action)) {
                    ACTIONS.forEach { (id, label) ->
                        item {
                            ExpressiveRow(
                                title = stringResource(label),
                                onClick = { viewModel.setAction(id) },
                                leading = {
                                    RadioButton(selected = selectedAction == id, onClick = null)
                                },
                            )
                        }
                    }
                }
            }

            ExpressiveFooter(stringResource(R.string.fp_double_tap_footer))
        }
    }
}
