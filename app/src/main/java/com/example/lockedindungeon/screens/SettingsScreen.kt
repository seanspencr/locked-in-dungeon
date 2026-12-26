package com.example.lockedindungeon.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lockedindungeon.components.MessageToast
import com.example.lockedindungeon.components.TitleBar
import com.example.lockedindungeon.components.WriteTagMessageDialog
import com.example.lockedindungeon.utils.auth.IdentityManager
import com.example.lockedindungeon.viewmodels.SettingsViewmodel
import com.example.lockedindungeon.viewmodels.WriteTagViewModel

@Composable
fun SettingsScreen(
    viewmodel: SettingsViewmodel = viewModel(),
    writeTagViewModel: WriteTagViewModel = viewModel(),
    onNavigateToLogin: () -> Unit = {}
) {

    val state by viewmodel.state.collectAsStateWithLifecycle()
    val isLoggedIn by IdentityManager.isLoggedIn.collectAsStateWithLifecycle()
    var isWriteTagDialogOpen by rememberSaveable { mutableStateOf(false) }

    MessageToast(message = state.errorMessage, onShown = viewmodel::clearError)

    Column(Modifier.fillMaxSize()) {
        TitleBar(text = "Settings")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SettingsSection(
                title = "General",
                icon = Icons.Default.Tune
            ) {
                SettingCard(
                    name = "Disable Attempt Word",
                    icon = Icons.Default.Password,
                    value = state.appSettings.disableAttemptWord,
                    onEditSaved = { viewmodel.saveDisableAttemptWord(it) }
                )
            }

            SettingsSection(
                title = "Social",
                icon = Icons.Default.People
            ) {
                SettingToggleCard(
                    name = "Show stats on brag",
                    description = "Whether or not you want to show your stats when bragging to friend",
                    icon = Icons.Default.BarChart,
                    checked = state.appSettings.showStats,
                    onCheckedChange = { viewmodel.saveShowStats(it) }
                )

                SettingToggleCard(
                    name = "Show block list",
                    description = "Share you app block list when bragging to friend",
                    icon = Icons.Default.List,
                    checked = state.appSettings.showBlockList,
                    onCheckedChange = { viewmodel.saveShowBlockList(it) }
                )

                SettingToggleCard(
                    name = "Always brag",
                    description = "Your app usage will always be visible to your friends",
                    icon = Icons.Default.List,
                    checked = state.appSettings.alwaysBrag,
                    onCheckedChange = { viewmodel.saveAlwaysBrag(it) }
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        writeTagViewModel.reset()
                        isWriteTagDialogOpen = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset / Register new card")
                }

                Button(
                    onClick = {
                        if (isLoggedIn) viewmodel.signOut() else onNavigateToLogin()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isLoggedIn) "Sign out" else "Sign in")
                }
            }
        }

        if (isWriteTagDialogOpen) {
            WriteTagMessageDialog(
                viewModel = writeTagViewModel,
                onDismiss = { isWriteTagDialogOpen = false }
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        content()
    }
}

@Composable
fun EditStringSettingDialog(initialValue: String, name: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var fieldState by remember { mutableStateOf(initialValue) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.9f),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                TitleBar(
                    text = "Edit $name",
                    actionLeft = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = "Cancel"
                            )
                        }
                    }
                )

                Spacer(Modifier.height(16.dp))

                TextField(
                    value = fieldState,
                    onValueChange = { fieldState = it },
                    label = { Text(name) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(24.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonColors(
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer,
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer,
                        ),
                    ) {
                        Text("Cancel")
                    }

                    Spacer(Modifier.width(10.dp))

                    Button(
                        onClick = { onSave(fieldState) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Save"
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingToggleCard(
    name: String,
    description : String? = null,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = name
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun SettingCard(name: String, icon: ImageVector, value: String?, onEditSaved: (String) -> Unit) {
    var isDialogOpen by remember { mutableStateOf(false) }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { isDialogOpen = true }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = name
            )
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value ?: "Not set",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "Edit $name"
            )
        }
    }

    if (isDialogOpen) {
        EditStringSettingDialog(
            name = name,
            initialValue = value.orEmpty(),
            onDismiss = { isDialogOpen = false },
            onSave = { onEditSaved(it); isDialogOpen = false }
        )
    }
}
