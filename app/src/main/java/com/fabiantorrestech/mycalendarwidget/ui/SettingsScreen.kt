package com.fabiantorrestech.mycalendarwidget.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fabiantorrestech.mycalendarwidget.data.WidgetSummary
import com.fabiantorrestech.mycalendarwidget.widget.use24Hour
import kotlinx.coroutines.launch

/**
 * The widget editor: a live preview on top and the settings in a tabbed sheet under it
 * (Style, Layout, Header, Calendars, Behavior). Every change is saved as it is made; Save
 * refreshes the widgets, runs the auto-backup and closes. Profiles open as their own screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    appWidgetId: Int,
    onSaveComplete: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val calendars by viewModel.calendars.collectAsState()
    val exportState by viewModel.exportState.collectAsState()
    val previewEvents by viewModel.previewEvents.collectAsState()
    val previewDensity by viewModel.previewDensity.collectAsState()
    val syncSource by viewModel.syncSource.collectAsState()
    val availableWidgets by viewModel.availableWidgetsToSync.collectAsState()
    val allOtherWidgets by viewModel.allOtherWidgets.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val activeProfileId by viewModel.activeProfileId.collectAsState()
    val cycleUiStyle by viewModel.cycleUiStyle.collectAsState()
    val widgetName by viewModel.widgetName.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showProfiles by rememberSaveable { mutableStateOf(false) }
    var showSyncDialog by rememberSaveable { mutableStateOf(false) }
    var selectedSyncId by rememberSaveable { mutableIntStateOf(-1) }
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var previewView by rememberSaveable { mutableStateOf(PreviewView.WIDGET) }
    val use24HourClock = remember(context) { use24Hour(context) }

    // Local state for the name field — avoids a DataStore write on every keystroke
    var localWidgetName by rememberSaveable { mutableStateOf(widgetName) }
    LaunchedEffect(widgetName) {
        if (localWidgetName != widgetName) localWidgetName = widgetName
    }
    // Commits the name; on a duplicate, reverts the field and warns the user.
    val commitWidgetName: () -> Unit = {
        if (localWidgetName.trim() != widgetName) {
            if (!viewModel.setWidgetName(localWidgetName)) {
                localWidgetName = widgetName
                scope.launch { snackbarHostState.showSnackbar("A widget with that name already exists") }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { viewModel.exportConfig(context, it) }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importConfig(context, it) }
    }

    LaunchedEffect(exportState) {
        when (val state = exportState) {
            is ExportState.Success -> {
                snackbarHostState.showSnackbar("Backup saved")
                viewModel.clearExportState()
            }
            is ExportState.Error -> {
                snackbarHostState.showSnackbar("Export failed: ${state.message}")
                viewModel.clearExportState()
            }
            else -> {}
        }
    }

    if (showProfiles) {
        BackHandler { showProfiles = false }
        ProfilesScreen(
            widgetLabel = widgetName.ifBlank { "This widget" },
            profiles = profiles,
            activeProfileId = activeProfileId,
            onBack = { showProfiles = false },
            onAdd = viewModel::addProfile,
            onRename = viewModel::renameProfile,
            onDuplicate = viewModel::duplicateProfile,
            onDelete = viewModel::deleteProfile,
            onShow = viewModel::setActiveProfile,
            onReorder = viewModel::reorderProfiles
        )
        return
    }

    if (showSyncDialog) {
        SyncDialog(
            syncSource = syncSource,
            availableWidgets = availableWidgets,
            selectedId = selectedSyncId,
            onSelectId = { selectedSyncId = it },
            onConfirm = {
                viewModel.setSyncSource(if (selectedSyncId == -1) null else selectedSyncId)
                showSyncDialog = false
                selectedSyncId = -1
            },
            onUnlink = {
                viewModel.setSyncSource(null)
                showSyncDialog = false
            },
            onDismiss = {
                showSyncDialog = false
                selectedSyncId = -1
            }
        )
    }

    val currentSyncSource = syncSource
    val syncLabel = currentSyncSource?.let { id ->
        allOtherWidgets.firstOrNull { it.appWidgetId == id }?.let { s -> s.name.ifBlank { "Widget ${s.displayIndex}" } }
            ?: "Widget $id"
    }
    // The preview is capped so the settings always keep most of the screen.
    val previewMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.38f).dp

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                },
                title = {
                    Text(
                        text = if (widgetName.isBlank()) "Customize widget" else "Customize $widgetName",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    Button(onClick = onSaveComplete, modifier = Modifier.padding(end = 8.dp)) { Text("Save") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                PreviewPane(
                    config = config,
                    eventsByDay = previewEvents,
                    densitySnapshot = previewDensity,
                    profiles = profiles,
                    activeProfileId = activeProfileId,
                    cycleUiStyle = cycleUiStyle,
                    use24Hour = use24HourClock,
                    view = previewView,
                    onViewChange = { previewView = it },
                    scrollInside = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = previewMaxHeight)
                )
            }

            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 2.dp)
                            .size(width = 32.dp, height = 4.dp)
                            .background(MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp))
                            .align(Alignment.CenterHorizontally)
                    )
                    PrimaryScrollableTabRow(
                        selectedTabIndex = tabIndex,
                        edgePadding = 12.dp,
                        containerColor = Color.Transparent
                    ) {
                        EditorTab.entries.forEachIndexed { index, tab ->
                            Tab(
                                selected = tabIndex == index,
                                onClick = { tabIndex = index },
                                text = { Text(tab.label) }
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        if (syncLabel != null) {
                            SyncBanner(sourceLabel = syncLabel)
                        }
                        when (EditorTab.entries[tabIndex]) {
                            EditorTab.STYLE -> StyleTab(config, calendars, viewModel::updateConfig)
                            EditorTab.LAYOUT -> LayoutTab(config, viewModel::updateConfig) { viewModel.applyProfile(it) }
                            EditorTab.HEADER -> HeaderTab(config, viewModel::updateConfig, cycleUiStyle, viewModel::setCycleUiStyle)
                            EditorTab.CALENDARS -> CalendarsTab(
                                config = config,
                                calendars = calendars,
                                onConfigChange = viewModel::updateConfig,
                                onToggleCalendar = { id, enabled ->
                                    val currentIds = config.enabledCalendarIds
                                    val newIds: Set<Long> = if (currentIds.isEmpty()) {
                                        // All calendars currently enabled — build explicit set minus the toggled one
                                        if (!enabled) calendars.map { it.id }.toMutableSet().also { it.remove(id) } else emptySet()
                                    } else {
                                        val ids = currentIds.toMutableSet()
                                        if (enabled) ids.add(id) else ids.remove(id)
                                        // If everything is now on, collapse back to "all" (empty set)
                                        if (ids.size >= calendars.size) emptySet() else ids
                                    }
                                    viewModel.updateConfig(config.copy(enabledCalendarIds = newIds))
                                }
                            )
                            EditorTab.BEHAVIOR -> BehaviorTab(
                                config = config,
                                onConfigChange = viewModel::updateConfig,
                                nameField = {
                                    OutlinedTextField(
                                        value = localWidgetName,
                                        onValueChange = { localWidgetName = it },
                                        label = { Text("Widget name (optional)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { commitWidgetName() }),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                            .onFocusChanged { if (!it.isFocused) commitWidgetName() }
                                    )
                                },
                                profilesSummary = profiles.joinToString(", ") { it.name }.ifBlank { "One profile" },
                                onOpenProfiles = { showProfiles = true },
                                syncSummary = syncLabel?.let { "Synced with $it" },
                                onOpenSync = if (appWidgetId != android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID) {
                                    { showSyncDialog = true }
                                } else null,
                                onExport = { exportLauncher.launch("bridgecal_widget_backup_$appWidgetId.json") },
                                onImport = { importLauncher.launch(arrayOf("application/json")) },
                                onReset = {
                                    viewModel.resetAllDefaults {
                                        localWidgetName = ""
                                        scope.launch { snackbarHostState.showSnackbar("Settings reset to defaults") }
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncBanner(sourceLabel: String) {
    OutlinedCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Settings shared with $sourceLabel — changes here affect both widgets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SyncDialog(
    syncSource: Int?,
    availableWidgets: List<WidgetSummary>,
    selectedId: Int,
    onSelectId: (Int) -> Unit,
    onConfirm: () -> Unit,
    onUnlink: () -> Unit,
    onDismiss: () -> Unit
) {
    if (syncSource != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Synced settings") },
            text = {
                Text("This widget shares its settings with another widget. Changes made here apply to both. Tap Unlink to make this widget independent.")
            },
            confirmButton = {
                TextButton(onClick = onUnlink) { Text("Unlink") }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Sync settings with…") },
            text = {
                if (availableWidgets.isEmpty()) {
                    Text("No other widgets are available to sync with.")
                } else {
                    LazyColumn {
                        items(availableWidgets) { widget ->
                            val label = widget.name.ifBlank { "Widget ${widget.displayIndex}" }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectId(widget.appWidgetId) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedId == widget.appWidgetId,
                                    onClick = { onSelectId(widget.appWidgetId) }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$label — ${widget.style.displayName}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirm,
                    enabled = selectedId != -1 && availableWidgets.isNotEmpty()
                ) { Text("Sync") }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        )
    }
}
