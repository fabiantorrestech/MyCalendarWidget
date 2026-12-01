package com.fabiantorrestech.mycalendarwidget.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fabiantorrestech.mycalendarwidget.data.WidgetSummary
import com.fabiantorrestech.mycalendarwidget.ui.sections.AutoBackupSection

/** What a widget is called on the home screen and in pickers. */
internal fun WidgetSummary.label(): String = name.ifBlank { "Widget $displayIndex" }

// ---------------------------------------------------------------- Home

/**
 * The app's front page: every placed widget as a card (tap to customize it), how to add
 * another, and tiles for the notification and backups. The gear opens app settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    widgets: List<WidgetSummary>,
    notificationSummary: String,
    notificationOn: Boolean,
    backupSummary: String,
    onOpenWidget: (Int) -> Unit,
    onOpenNotification: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onHowToAdd: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("BridgeCal", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenAppSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "App settings")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text("Your widgets", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (widgets.isNotEmpty()) {
                    Text(
                        text = "${widgets.size} on home screen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                widgets.forEachIndexed { index, widget ->
                    val top = if (index == 0) 20.dp else 6.dp
                    val bottom = if (index == widgets.lastIndex) 20.dp else 6.dp
                    WidgetCard(
                        widget = widget,
                        syncedWith = widget.syncSourceId?.let { id -> widgets.firstOrNull { it.appWidgetId == id }?.label() ?: "another widget" },
                        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
                        onClick = { onOpenWidget(widget.appWidgetId) }
                    )
                }
            }

            AddWidgetCard(onClick = onHowToAdd)

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Tile(
                    icon = Icons.Filled.Notifications,
                    title = "Notification",
                    summary = notificationSummary,
                    badge = if (notificationOn) "On" else "Off",
                    onClick = onOpenNotification,
                    modifier = Modifier.weight(1f)
                )
                Tile(
                    icon = Icons.Filled.CloudUpload,
                    title = "Backup",
                    summary = backupSummary,
                    badge = null,
                    onClick = onOpenAppSettings,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WidgetCard(
    widget: WidgetSummary,
    syncedWith: String?,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClickLabel = "Customize", onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StyleSketch(widget.style, size = 56.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(widget.label(), style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = widget.style.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (syncedWith != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Synced with $syncedWith", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddWidgetCard(onClick: () -> Unit) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .drawBehind {
                drawRoundRect(
                    color = outline,
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text("Add another widget", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Long-press your home screen › Widgets › BridgeCal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Tile(
    icon: ImageVector,
    title: String,
    summary: String,
    badge: String?,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f, fill = false))
                Spacer(modifier = Modifier.weight(1f))
                if (badge != null) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
    }
}

// ---------------------------------------------------------------- Notification

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                title = { Text("Notification") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            content()
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------- App settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsScreen(
    calendarAllowed: Boolean,
    onCalendarAccess: () -> Unit,
    notificationSummary: String,
    onOpenNotification: () -> Unit,
    autoBackupEnabled: Boolean,
    backupFolderLabel: String?,
    onAutoBackupChange: (Boolean) -> Unit,
    onChooseBackupFolder: () -> Unit,
    onRestore: () -> Unit,
    onHowToAdd: () -> Unit,
    onWhatsNew: () -> Unit,
    versionName: String?,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                title = { Text("Settings") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            NavRow(
                Icons.Filled.CalendarMonth,
                "Calendar access",
                if (calendarAllowed) "Allowed" else "Not allowed — tap to allow",
                onCalendarAccess
            )
            NavRow(Icons.Filled.Notifications, "Notification", notificationSummary, onOpenNotification)

            Spacer(modifier = Modifier.height(16.dp))
            AutoBackupSection(
                enabled = autoBackupEnabled,
                folderLabel = backupFolderLabel,
                onEnabledChange = onAutoBackupChange,
                onChooseFolder = onChooseBackupFolder
            )
            NavRow(Icons.Filled.Restore, "Restore from a backup", "Pick a backup file to load into a widget", onRestore)

            TabGroupTitle("Help")
            NavRow(Icons.AutoMirrored.Filled.HelpOutline, "How to add a widget", null, onHowToAdd)
            NavRow(Icons.Filled.NewReleases, "What's new", null, onWhatsNew)

            if (versionName != null) {
                Text(
                    text = "BridgeCal · version $versionName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 24.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Dialogs

@Composable
fun HowToAddDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a BridgeCal widget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    "Long-press an empty spot on your home screen",
                    "Tap Widgets",
                    "Find BridgeCal and drag it onto your screen",
                    "Pick its look in the screen that opens, then tap Save"
                ).forEachIndexed { i, step ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(20.dp))
                        Text(step, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it") } }
    )
}

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What's new") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "A new home screen with all your widgets in one list",
                    "A widget editor with a live preview and tabs",
                    "Profiles: drag to reorder, duplicate, rename",
                    "Widgets: the month title scrolls with the list, so it never shows the wrong month",
                    "Clearer event chips: better text contrast, faded past events and a now line"
                ).forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/** "Restore from a backup": which widget should the chosen file be loaded into? */
@Composable
fun RestoreTargetDialog(
    widgets: List<WidgetSummary>,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Load this backup into…") },
        text = {
            if (widgets.isEmpty()) {
                Text("Place a BridgeCal widget first, then restore into it.")
            } else {
                Column {
                    widgets.forEach { widget ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) { onPick(widget.appWidgetId) }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StyleSketch(widget.style, size = 32.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("${widget.label()} — ${widget.style.displayName}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
