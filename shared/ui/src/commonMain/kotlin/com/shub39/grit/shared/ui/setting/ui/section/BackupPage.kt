/*
 * Copyright (C) 2026  Shubham Gorai
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.shub39.grit.shared.ui.setting.ui.section

import com.shub39.grit.shared.ui.theme.LocalFloatingBarInset
import com.shub39.grit.shared.ui.components.glass.GlassButton
import com.shub39.grit.shared.ui.components.glass.GlassIconButton
import com.shub39.grit.shared.ui.components.glass.GlassAlertDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.shub39.grit.shared.ui.components.detachedItemShape
import com.shub39.grit.shared.ui.components.glassItem
import com.shub39.grit.shared.ui.components.glassListItemColors
import com.shub39.grit.shared.ui.hasPhoneFeatures
import com.shub39.grit.shared.ui.supportsLanSync
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.shub39.grit.core.settings.backup.ExportState
import com.shub39.grit.core.settings.backup.RestoreState
import com.shub39.grit.core.theme.Theme
import com.shub39.grit.shared.ui.components.endItemShape
import com.shub39.grit.shared.ui.components.leadingItemShape
import com.shub39.grit.shared.ui.components.listItemColors
import com.shub39.grit.shared.ui.setting.SettingsAction
import com.shub39.grit.shared.ui.setting.SettingsState
import com.shub39.grit.shared.ui.theme.GritTheme
import com.shub39.grit.shared.ui.theme.flexFontEmphasis
import grit.shared.ui.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun BackupPage(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToLanSync: () -> Unit = {},
) {
    LaunchedEffect(Unit) { onAction(SettingsAction.OnResetBackupState) }

    state.restorePreview?.let { preview ->
        GlassAlertDialog(
            onDismissRequest = { onAction(SettingsAction.OnCancelRestore) },
            title = { Text("Replace current data") },
            text = {
                Text(
                    "Import ${preview.categoryCount} categories, ${preview.taskCount} tasks, ${preview.sectionCount} sections and ${preview.habitCount} habits. This replaces everything stored now; export a backup first."
                )
            },
            confirmButton = {
                TextButton(onClick = { onAction(SettingsAction.OnConfirmRestore) }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { onAction(SettingsAction.OnCancelRestore) }) { Text("Cancel") }
            },
        )
    }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Column(
        modifier =
            Modifier.fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .background(MaterialTheme.colorScheme.background)
    ) {
        MediumFlexibleTopAppBar(
            scrollBehavior = scrollBehavior,
            title = {
                Text(text = stringResource(Res.string.backup), fontFamily = flexFontEmphasis())
            },
            navigationIcon = {
                GlassIconButton(
                    icon = vectorResource(Res.drawable.nav_arrow_back),
                    contentDescription = "Back",
                    onClick = onNavigateBack,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            // Runs on beneath the floating nav bar.
            contentPadding =
                PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 16.dp,
                    bottom = LocalFloatingBarInset.current + 24.dp,
                ),
        ) {
            if (supportsLanSync)
                item {
                    ListItem(
                        modifier = Modifier.glassItem(detachedItemShape()).clickable { onNavigateToLanSync() },
                        colors = glassListItemColors(),
                        leadingContent = {
                            Icon(imageVector = vectorResource(Res.drawable.language), contentDescription = null)
                        },
                        headlineContent = { Text("LAN Sync") },
                        supportingContent = {
                            Text(
                                if (hasPhoneFeatures)
                                    "Push to or pull from the Grit Glass desktop app on the same Wi-Fi"
                                else "Let the Grit Glass phone app on the same network push or pull"
                            )
                        },
                        trailingContent = {
                            Icon(imageVector = vectorResource(Res.drawable.arrow_forward), contentDescription = null)
                        },
                    )
                }
            item {
                Text("Imports JSON backups exported by Grit Glass and Grhinet. A backup holds categories, tasks and sections, not the settings of this device.", Modifier.padding(12.dp))
            }
            state.backupMessage?.let { message ->
                item {
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Column(modifier = Modifier.clip(leadingItemShape())) {
                        ListItem(
                            headlineContent = { Text(text = stringResource(Res.string.export)) },
                            leadingContent = {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.drive_folder_upload),
                                    contentDescription = null,
                                )
                            },
                            colors = listItemColors(),
                            supportingContent = {
                                Text(text = stringResource(Res.string.export_desc))
                            },
                        )

                        Row(
                            modifier =
                                Modifier.fillParentMaxWidth()
                                    .background(listItemColors().containerColor)
                                    .padding(start = 52.dp, end = 16.dp, bottom = 8.dp)
                        ) {
                            GlassButton(
                                onClick = { onAction(SettingsAction.OnExport) },
                                enabled = state.backupState.exportState == ExportState.IDLE,
                                modifier = Modifier.weight(1f),
                            ) {
                                when (state.backupState.exportState) {
                                    IDLE ->
                                        Icon(
                                            painter = painterResource(Res.drawable.play_arrow),
                                            contentDescription = "Start",
                                        )

                                    EXPORTING ->
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))

                                    EXPORTED ->
                                        Icon(
                                            imageVector = vectorResource(Res.drawable.check_circle),
                                            contentDescription = "Done",
                                        )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.clip(endItemShape())) {
                        ListItem(
                            colors = listItemColors(),
                            leadingContent = {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.download),
                                    contentDescription = null,
                                )
                            },
                            headlineContent = { Text(text = stringResource(Res.string.restore)) },
                            supportingContent = {
                                Text(text = stringResource(Res.string.restore_desc))
                            },
                        )

                        Row(
                            modifier =
                                Modifier.fillParentMaxWidth()
                                    .background(listItemColors().containerColor)
                                    .padding(start = 52.dp, end = 16.dp, bottom = 8.dp)
                        ) {
                            GlassButton(
                                onClick = { onAction(SettingsAction.OnRestore) },
                                enabled =
                                    state.backupState.restoreState == RestoreState.IDLE ||
                                        state.backupState.restoreState == RestoreState.FAILURE,
                                modifier = Modifier.weight(1f),
                            ) {
                                when (state.backupState.restoreState) {
                                    IDLE ->
                                        Icon(
                                            painter = painterResource(Res.drawable.play_arrow),
                                            contentDescription = "Start",
                                        )

                                    RESTORING ->
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))

                                    RESTORED ->
                                        Icon(
                                            imageVector = vectorResource(Res.drawable.check_circle),
                                            contentDescription = "Done",
                                        )

                                    FAILURE ->
                                        Icon(
                                            imageVector = vectorResource(Res.drawable.warning),
                                            contentDescription = "Fail",
                                        )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    GritTheme(theme = Theme()) {
        Surface { BackupPage(state = SettingsState(), onAction = {}, onNavigateBack = {}) }
    }
}
