package com.fabiantorrestech.mycalendarwidget.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.fabiantorrestech.mycalendarwidget.data.WidgetProfileEntry

/** Gap between profile cards; dragging accounts for it when it decides to swap. */
private val CardGap = 4.dp

/**
 * One widget's profiles: each is a full set of its settings. Drag a card by its handle to
 * reorder (the widget switches through them in this order), rename it, or open its menu to
 * show it on the widget, duplicate or delete it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    widgetLabel: String,
    profiles: List<WidgetProfileEntry>,
    activeProfileId: String,
    onBack: () -> Unit,
    onAdd: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onShow: (String) -> Unit,
    onReorder: (List<String>) -> Unit
) {
    // The order shown on screen. One state object for the screen's life: the drag handlers are
    // long-lived coroutines, so they must keep reading the same state. The saved order replaces
    // it whenever profiles change, except mid-drag.
    var order by remember { mutableStateOf(profiles) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    val savedProfiles by rememberUpdatedState(profiles)
    val reorder by rememberUpdatedState(onReorder)
    LaunchedEffect(profiles) { if (draggingId == null) order = profiles }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }
    val gapPx = with(LocalDensity.current) { CardGap.toPx() }

    var renameTarget by remember { mutableStateOf<WidgetProfileEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<WidgetProfileEntry?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }

    fun move(id: String, by: Int) {
        val from = order.indexOfFirst { it.id == id }
        val to = from + by
        if (from < 0 || to !in order.indices) return
        order = order.toMutableList().also { it.add(to, it.removeAt(from)) }
    }

    fun commit() {
        if (order.map { it.id } != savedProfiles.map { it.id }) reorder(order.map { it.id })
        draggingId = null
        dragOffset = 0f
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                title = {
                    Column {
                        Text("Profiles")
                        Text(widgetLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Text(
                text = "Each profile is a full set of this widget's settings. Switch between them from the widget itself.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(CardGap)) {
                order.forEachIndexed { index, profile ->
                    val isDragging = profile.id == draggingId
                    val top = if (index == 0) 20.dp else 6.dp
                    val bottom = if (index == order.lastIndex) 20.dp else 6.dp
                    Surface(
                        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
                        color = if (profile.id == activeProfileId) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = if (isDragging) 6.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer { translationY = if (isDragging) dragOffset else 0f }
                            .onSizeChanged { heights[profile.id] = it.height }
                    ) {
                        ProfileRow(
                            profile = profile,
                            showing = profile.id == activeProfileId,
                            canDelete = order.size > 1,
                            dragHandle = Modifier
                                .semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction("Move up") { move(profile.id, -1); commit(); true },
                                        CustomAccessibilityAction("Move down") { move(profile.id, 1); commit(); true }
                                    )
                                }
                                .pointerInput(profile.id) {
                                    detectDragGestures(
                                        onDragStart = { draggingId = profile.id; dragOffset = 0f },
                                        onDragEnd = { commit() },
                                        onDragCancel = { commit() },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                            val i = order.indexOfFirst { it.id == profile.id }
                                            val next = order.getOrNull(i + 1)
                                            val prev = order.getOrNull(i - 1)
                                            if (next != null) {
                                                val step = (heights[next.id] ?: 0) + gapPx
                                                if (dragOffset > step / 2) { move(profile.id, 1); dragOffset -= step }
                                            }
                                            if (prev != null) {
                                                val step = (heights[prev.id] ?: 0) + gapPx
                                                if (dragOffset < -step / 2) { move(profile.id, -1); dragOffset += step }
                                            }
                                        }
                                    )
                                },
                            onRename = { renameTarget = profile },
                            onShow = { onShow(profile.id) },
                            onDuplicate = { onDuplicate(profile.id) },
                            onDelete = { deleteTarget = profile }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { adding = true },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("New profile")
            }

            Tip("Every profile adds a little memory and battery use. A few is fine; keep the list short.")
            Tip("Drag a card by its handle to reorder. The widget switches through them in this order.")
        }
    }

    if (adding) {
        NameDialog(
            title = "New profile",
            initial = "",
            confirmLabel = "Add",
            onConfirm = { onAdd(it); adding = false },
            onDismiss = { adding = false }
        )
    }
    renameTarget?.let { target ->
        NameDialog(
            title = "Rename profile",
            initial = target.name,
            confirmLabel = "Rename",
            onConfirm = { onRename(target.id, it); renameTarget = null },
            onDismiss = { renameTarget = null }
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("Its settings are removed. The widget's other profiles stay as they are.") },
            confirmButton = {
                TextButton(
                    onClick = { onDelete(target.id); deleteTarget = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileRow(
    profile: WidgetProfileEntry,
    showing: Boolean,
    canDelete: Boolean,
    dragHandle: Modifier,
    onRename: () -> Unit,
    onShow: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = dragHandle.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Filled.DragIndicator,
                contentDescription = "Reorder ${profile.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(profile.name, style = MaterialTheme.typography.bodyLarge)
                if (showing) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = "Showing",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = "${profile.config.widgetStyle.displayName} · ${profile.config.daysAheadToLoad} days",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRename) {
            Icon(Icons.Filled.Edit, contentDescription = "Rename ${profile.name}")
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More actions for ${profile.name}")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Show on widget") },
                    leadingIcon = { Icon(Icons.Filled.Visibility, contentDescription = null) },
                    enabled = !showing,
                    onClick = { menuOpen = false; onShow() }
                )
                DropdownMenuItem(
                    text = { Text("Duplicate") },
                    leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                    onClick = { menuOpen = false; onDuplicate() }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = if (canDelete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                    enabled = canDelete,
                    onClick = { menuOpen = false; onDelete() }
                )
            }
        }
    }
}

@Composable
private fun Tip(text: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Profile name") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
