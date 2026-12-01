package com.fabiantorrestech.mycalendarwidget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import com.fabiantorrestech.mycalendarwidget.data.AutoBackup
import com.fabiantorrestech.mycalendarwidget.data.SettingsUiPrefs
import com.fabiantorrestech.mycalendarwidget.data.WidgetStyle
import com.fabiantorrestech.mycalendarwidget.ui.AppSettingsScreen
import com.fabiantorrestech.mycalendarwidget.ui.HomeScreen
import com.fabiantorrestech.mycalendarwidget.ui.HowToAddDialog
import com.fabiantorrestech.mycalendarwidget.ui.NotificationScreen
import com.fabiantorrestech.mycalendarwidget.ui.NotificationSettingsCard
import com.fabiantorrestech.mycalendarwidget.ui.NotificationSettingsViewModel
import com.fabiantorrestech.mycalendarwidget.ui.RestoreTargetDialog
import com.fabiantorrestech.mycalendarwidget.ui.SettingsActivity
import com.fabiantorrestech.mycalendarwidget.ui.WhatsNewDialog
import com.fabiantorrestech.mycalendarwidget.ui.WidgetListViewModel
import com.fabiantorrestech.mycalendarwidget.ui.label
import com.fabiantorrestech.mycalendarwidget.ui.theme.MyCalendarWidgetTheme

/** The app's screens outside a widget's editor. */
private enum class AppScreen { HOME, NOTIFICATION, APP_SETTINGS }

class MainActivity : ComponentActivity() {

    private val widgetListViewModel: WidgetListViewModel by viewModels()
    private val notificationViewModel: NotificationSettingsViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) enableNotification() else showNotificationsBlocked()
    }

    /** Asks for POST_NOTIFICATIONS first on Android 13+, then turns the notification on. */
    private fun requestNotificationOn() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        when {
            needsPermission -> notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            !NotificationManagerCompat.from(this).areNotificationsEnabled() -> showNotificationsBlocked()
            else -> enableNotification()
        }
    }

    /**
     * Follows the widget already chosen if it is still placed, else the first density
     * widget, else the first widget of any style.
     */
    private fun enableNotification() {
        val widgets = widgetListViewModel.widgets.value
        val current = notificationViewModel.prefs.value.followedWidgetId
        val target = widgets.firstOrNull { it.appWidgetId == current }
            ?: widgets.firstOrNull { it.style == WidgetStyle.DENSITY }
            ?: widgets.firstOrNull()
            ?: return
        notificationViewModel.enable(target.appWidgetId)
    }

    /** The card's "Repost notification": only possible while notifications are allowed. */
    private fun repostNotification() {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            showNotificationsBlocked()
            return
        }
        notificationViewModel.repost()
        Toast.makeText(this, "Notification reposted", Toast.LENGTH_SHORT).show()
    }

    private fun showNotificationsBlocked() {
        Toast.makeText(
            this,
            "Notifications are off for BridgeCal. Turn them on in system settings.",
            Toast.LENGTH_LONG
        ).show()
    }

    /** Whether BridgeCal may read calendars; re-checked every time the app comes back. */
    private var calendarAllowed by mutableStateOf(false)

    private val calendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshCalendarAccess() }

    private fun refreshCalendarAccess() {
        calendarAllowed = checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    }

    /** Asks once; when already allowed (or asked before), opens the app's system settings instead. */
    private fun onCalendarAccess() {
        if (!calendarAllowed && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            calendarPermissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
        } else {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            )
        }
    }

    private fun openWidget(appWidgetId: Int, importUri: Uri? = null) {
        val intent = Intent(this, SettingsActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        if (importUri != null) intent.putExtra(SettingsActivity.EXTRA_IMPORT_URI, importUri.toString())
        startActivity(intent)
    }

    private val versionName: String? by lazy {
        runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyCalendarWidgetTheme {
                val context = LocalContext.current
                val widgets by widgetListViewModel.widgets.collectAsState()
                val notificationPrefs by notificationViewModel.prefs.collectAsState()
                var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
                var showHowToAdd by rememberSaveable { mutableStateOf(false) }
                var showWhatsNew by rememberSaveable { mutableStateOf(false) }
                var restoreUri by rememberSaveable { mutableStateOf<String?>(null) }
                var autoBackupEnabled by remember { mutableStateOf(SettingsUiPrefs.autoBackupEnabled(context)) }
                var autoBackupFolder by remember { mutableStateOf(AutoBackup.folderLabel(context)) }

                val folderLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocumentTree()
                ) { uri: Uri? ->
                    uri?.let {
                        // Keep the grant across reboots and app restarts; Save may run months later.
                        context.contentResolver.takePersistableUriPermission(
                            it,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                        SettingsUiPrefs.setAutoBackupTree(context, it)
                        autoBackupFolder = AutoBackup.folderLabel(context)
                    }
                }
                val restoreLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    uri ?: return@rememberLauncherForActivityResult
                    // Keep read access while the chosen widget's editor loads the file.
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    if (widgets.size == 1) {
                        openWidget(widgets.first().appWidgetId, uri)
                    } else {
                        restoreUri = uri.toString()
                    }
                }

                val followed = widgets.firstOrNull { it.appWidgetId == notificationPrefs.followedWidgetId }
                val notificationSummary = when {
                    !notificationPrefs.enabled -> "Off"
                    followed != null -> "Uses ${followed.label()}'s settings"
                    else -> "On"
                }
                val backupSummary = if (autoBackupEnabled) "Auto-saves when you tap Save" else "Auto-backup is off"

                if (screen != AppScreen.HOME) BackHandler { screen = AppScreen.HOME }

                when (screen) {
                    AppScreen.HOME -> HomeScreen(
                        widgets = widgets,
                        notificationSummary = notificationSummary,
                        notificationOn = notificationPrefs.enabled,
                        backupSummary = backupSummary,
                        onOpenWidget = { openWidget(it) },
                        onOpenNotification = { screen = AppScreen.NOTIFICATION },
                        onOpenAppSettings = { screen = AppScreen.APP_SETTINGS },
                        onHowToAdd = { showHowToAdd = true }
                    )
                    AppScreen.NOTIFICATION -> NotificationScreen(onBack = { screen = AppScreen.HOME }) {
                        NotificationSettingsCard(
                            prefs = notificationPrefs,
                            widgets = widgets,
                            onEnabledChange = { on ->
                                if (on) requestNotificationOn() else notificationViewModel.disable()
                            },
                            onFollow = notificationViewModel::follow,
                            onRowTapChange = notificationViewModel::setRowTap,
                            onPlacementChange = notificationViewModel::setPlacement,
                            onPagingModeChange = notificationViewModel::setPagingMode,
                            onShowAddButtonChange = notificationViewModel::setShowAddButton,
                            onShowRefreshButtonChange = notificationViewModel::setShowRefreshButton,
                            onLockScreenChange = notificationViewModel::setLockScreen,
                            onRepost = ::repostNotification
                        )
                    }
                    AppScreen.APP_SETTINGS -> AppSettingsScreen(
                        calendarAllowed = calendarAllowed,
                        onCalendarAccess = ::onCalendarAccess,
                        notificationSummary = notificationSummary,
                        onOpenNotification = { screen = AppScreen.NOTIFICATION },
                        autoBackupEnabled = autoBackupEnabled,
                        backupFolderLabel = autoBackupFolder,
                        onAutoBackupChange = {
                            autoBackupEnabled = it
                            SettingsUiPrefs.setAutoBackupEnabled(context, it)
                        },
                        onChooseBackupFolder = { folderLauncher.launch(null) },
                        onRestore = { restoreLauncher.launch(arrayOf("application/json")) },
                        onHowToAdd = { showHowToAdd = true },
                        onWhatsNew = { showWhatsNew = true },
                        versionName = versionName,
                        onBack = { screen = AppScreen.HOME }
                    )
                }

                if (showHowToAdd) HowToAddDialog(onDismiss = { showHowToAdd = false })
                if (showWhatsNew) WhatsNewDialog(onDismiss = { showWhatsNew = false })
                restoreUri?.let { pending ->
                    RestoreTargetDialog(
                        widgets = widgets,
                        onPick = { id ->
                            restoreUri = null
                            openWidget(id, Uri.parse(pending))
                        },
                        onDismiss = { restoreUri = null }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        widgetListViewModel.load()
        refreshCalendarAccess()
    }
}
