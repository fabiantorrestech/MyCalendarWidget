package com.fabiantorrestech.mycalendarwidget.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.fabiantorrestech.mycalendarwidget.notification.DensityNotifier
import com.fabiantorrestech.mycalendarwidget.ui.theme.MyCalendarWidgetTheme
import com.fabiantorrestech.mycalendarwidget.widget.BridgeCalWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SettingsActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.READ_CALENDAR] == true) {
            viewModel.refreshPermissionState(this)
        }
    }

    private val widgetId: Int
        get() = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

    private val viewModel: SettingsViewModel by viewModels {
        SettingsViewModel.factory(applicationContext, widgetId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Check and request calendar permissions
        val permissions = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        val hasPermission = permissions.all {
            checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (!hasPermission) {
            requestPermissionLauncher.launch(permissions)
        } else {
            viewModel.refreshPermissionState(this)
        }

        // App settings' "Restore from a backup" opens this screen with the chosen file.
        if (savedInstanceState == null) {
            intent?.getStringExtra(EXTRA_IMPORT_URI)?.let { viewModel.importConfig(this, Uri.parse(it)) }
        }

        setContent {
            MyCalendarWidgetTheme(dynamicColor = viewModel.config.value.dynamicColor) {
                SettingsScreen(
                    viewModel = viewModel,
                    appWidgetId = widgetId,
                    // Every change is already saved; closing keeps it and confirms the widget.
                    onClose = {
                        refreshWidgets()
                        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                        }
                        finish()
                    },
                    onSaveComplete = {
                        refreshWidgets()
                        viewModel.finishWithBackup { backupError ->
                            if (backupError != null) {
                                Toast.makeText(this, "Auto-backup failed: $backupError", Toast.LENGTH_LONG).show()
                            }
                            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                                setResult(RESULT_OK, resultIntent)
                                finish()
                            }
                        }
                    }
                )
            }
        }
    }

    companion object {
        /** A backup file (content URI string) to load into this widget on open. */
        const val EXTRA_IMPORT_URI = "com.fabiantorrestech.mycalendarwidget.IMPORT_URI"
    }

    private fun refreshWidgets() {
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            val manager = GlanceAppWidgetManager(applicationContext)
            val ids = manager.getGlanceIds(BridgeCalWidget::class.java)
            ids.forEach { BridgeCalWidget().update(applicationContext, it) }
            // The notification draws a widget's profile, so a save may change it too.
            DensityNotifier.refresh(applicationContext)
        }
    }
}
