/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: Project Infinity X
 * SPDX-License-Identifier: Apache-2.0
 */

package co.neoteric.xparts.ui.thermal

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.neoteric.xparts.R
import co.neoteric.xparts.data.ThermalUtils.ThermalState
import co.neoteric.xparts.ui.components.AppIcon
import co.neoteric.xparts.ui.components.ExpressiveConfirmDialog
import co.neoteric.xparts.ui.components.ExpressiveGroup
import co.neoteric.xparts.ui.components.ExpressiveRow
import co.neoteric.xparts.ui.components.ExpressiveScaffold
import co.neoteric.xparts.ui.components.ExpressiveSegment
import co.neoteric.xparts.ui.components.ExpressiveStatusChip
import co.neoteric.xparts.ui.components.ExpressiveSwitchRow
import co.neoteric.xparts.ui.components.ExpressiveTone
import co.neoteric.xparts.ui.components.expressiveInset
import com.android.settingslib.spa.framework.theme.SettingsSpace
import com.android.settingslib.spa.framework.theme.settingsBackground
import com.android.settingslib.spa.widget.ui.CategoryTitle
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThermalScreen(
    viewModel: ThermalViewModel,
    onBackPressed: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<AppThermalState?>(null) }
    
    val view = LocalView.current
    val context = LocalContext.current
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ExpressiveScaffold(
        title = stringResource(R.string.thermal_title),
        onBack = onBackPressed,
        actions = {
            IconButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    showResetDialog = true
                },
                enabled = uiState.isEnabled && uiState.apps.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.thermal_reset),
                )
            }
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(
                top = SettingsSpace.extraSmall4,
                bottom = SettingsSpace.medium1,
            ),
            verticalArrangement = Arrangement.spacedBy(SettingsSpace.extraSmall1),
        ) {
            item {
                ExpressiveGroup(title = "") {
                    item {
                        ExpressiveSwitchRow(
                            titleText = stringResource(R.string.thermal_enable),
                            summaryText = stringResource(R.string.thermal_summary),
                            isChecked = uiState.isEnabled,
                            onChange = { viewModel.toggleThermalEnabled(it) },
                        )
                    }
                }
            }

            if (uiState.isEnabled) {
                val error = uiState.error
                when {
                    uiState.isLoading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    error != null -> item { ErrorState(error = error) }
                    uiState.apps.isEmpty() -> item { EmptyState() }
                    else -> {
                        item {
                            Box(modifier = Modifier.expressiveInset()) {
                                CategoryTitle(stringResource(R.string.thermal_apps_title))
                            }
                        }
                        itemsIndexed(
                            items = uiState.apps,
                            key = { _, app -> app.packageName }
                        ) { index, app ->
                            ExpressiveSegment(index = index, count = uiState.apps.size) {
                                AppThermalItem(
                                    app = app,
                                    onClick = {
                                        view.performHapticFeedback(
                                            HapticFeedbackConstants.KEYBOARD_TAP
                                        )
                                        selectedApp = app
                                    },
                                    modifier = Modifier.expressiveInset(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedApp != null) {
        val currentApp = selectedApp!!
        
        ModalBottomSheet(
            onDismissRequest = { selectedApp = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.settingsBackground,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            ThermalProfileGridSheet(
                currentApp = currentApp,
                onProfileSelected = { newState ->
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    
                    val profileName = context.getString(newState.label)
                    Toast.makeText(context, "Applied $profileName to ${currentApp.label}", Toast.LENGTH_SHORT).show()
                    viewModel.updateAppThermalState(currentApp.packageName, newState)
                    selectedApp = null 
                }
            )
        }
    }

    if (showResetDialog) {
        ExpressiveConfirmDialog(
            title = stringResource(R.string.thermal_reset),
            message = stringResource(R.string.thermal_reset_message),
            confirmText = stringResource(android.R.string.ok),
            onConfirm = {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                viewModel.resetProfiles()
            },
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
fun AppThermalItem(
    app: AppThermalState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ExpressiveRow(
        title = app.label,
        modifier = modifier,
        summary = app.packageName,
        onClick = onClick,
        leading = { AppIcon(app.icon) },
        trailing = {
            ExpressiveStatusChip(
                text = stringResource(app.currentState.label),
                tone = if (app.currentState == ThermalState.DEFAULT) {
                    ExpressiveTone.Neutral
                } else {
                    ExpressiveTone.Positive
                },
            )
        },
    )
}

@Composable
fun ThermalProfileGridSheet(
    currentApp: AppThermalState,
    onProfileSelected: (ThermalState) -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val sheetHeight = screenHeight * 0.35f 

    val transitionState = remember { MutableTransitionState(false).apply { targetState = true } }
    val transition = updateTransition(transitionState, label = "SheetEnter")
    
    val offsetY by transition.animateDp(
        transitionSpec = { spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy) },
        label = "OffsetY"
    ) { visible -> if (visible) 0.dp else 250.dp }

    val alpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 200) },
        label = "Alpha"
    ) { visible -> if (visible) 1f else 0f }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .offset(y = offsetY)
            .graphicsLayer { this.alpha = alpha }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(drawable = currentApp.icon, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = currentApp.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(text = stringResource(R.string.thermal_title), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = sheetHeight)
        ) {
            items(ThermalState.values()) { state ->
                ThermalGridItem(
                    state = state,
                    isSelected = state == currentApp.currentState,
                    onItemClick = onProfileSelected
                )
            }
        }
    }
}

@Composable
fun ThermalGridItem(
    state: ThermalState,
    isSelected: Boolean,
    onItemClick: (ThermalState) -> Unit
) {
    var isClicked by remember { mutableStateOf(false) }
    
    val scale by animateFloatAsState(
        targetValue = if (isClicked) 0.9f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh)
    )

    val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceBright
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .clickable { isClicked = true }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = getIconForState(state), contentDescription = null, tint = contentColor, modifier = Modifier.size(30.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(state.label),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }

    LaunchedEffect(isClicked) {
        if (isClicked) {
            delay(100)
            onItemClick(state)
        }
    }
}

private fun getIconForState(state: ThermalState): ImageVector {
    return when (state) {
        ThermalState.BENCHMARK -> Icons.Rounded.Speed
        ThermalState.BROWSER -> Icons.Rounded.Public
        ThermalState.CAMERA -> Icons.Rounded.CameraAlt
        ThermalState.DIALER -> Icons.Rounded.Phone
        ThermalState.GAMING -> Icons.Rounded.SportsEsports
        ThermalState.NAVIGATION -> Icons.Rounded.NearMe
        ThermalState.VIDEOCALL -> Icons.Rounded.VideoCall
        ThermalState.VIDEO -> Icons.Rounded.PlayCircle
        ThermalState.DEFAULT -> Icons.Rounded.Android
    }
}

@Composable
private fun ErrorState(error: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = "Error: $error",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun EmptyState() {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Text(text = "No apps found", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Install some apps to manage thermal profiles", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
