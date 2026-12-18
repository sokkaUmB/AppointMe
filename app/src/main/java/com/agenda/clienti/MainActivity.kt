package com.agenda.clienti

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.agenda.clienti.backup.BackupWorker
import com.agenda.clienti.presentation.screens.*
import com.agenda.clienti.presentation.screens.BackupManagementScreen
import com.agenda.clienti.presentation.screens.OnboardingScreen
import com.agenda.clienti.sms.TemplateManager
import com.agenda.clienti.presentation.viewmodel.AppointmentViewModel
import com.agenda.clienti.presentation.viewmodel.ClientViewModel
import com.agenda.clienti.presentation.viewmodel.SharedViewModel
import com.agenda.clienti.ui.theme.AgendaClientiTheme
import com.agenda.clienti.ui.theme.LocalThemeManager
import com.agenda.clienti.ui.theme.ThemeManager
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.isSystemInDarkTheme
import java.util.concurrent.TimeUnit
import com.agenda.clienti.backup.BackupManager
import com.agenda.clienti.data.database.AppointmentDatabase
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_APPOINTMENT_ID = "OPEN_APPOINTMENT_ID"
    }

    private val _alarmAppointmentId = mutableStateOf<String?>(null)
    val alarmAppointmentId: State<String?> = _alarmAppointmentId

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _alarmAppointmentId.value = intent.getStringExtra(EXTRA_OPEN_APPOINTMENT_ID)

        if (savedInstanceState == null) {
            deleteTempPdfs()
        }
        setContent {
            val themeManager = remember { ThemeManager(this) }
            val settingsPreferences = remember { SettingsPreferences(this) }
            val showOnboarding = remember { mutableStateOf(false) }
            val onboardingCompleted = remember { mutableStateOf(false) }
            val showRestoreDialog = remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            
            LaunchedEffect(Unit) {
                try {
                    TemplateManager(this@MainActivity).checkAndUpgradeTemplates()
                } catch (e: Exception) {
                    // Silenzioso
                }

                try {
                    val mode = settingsPreferences.themeMode.first()
                    themeManager.applyTheme(mode)
                } catch (e: Exception) {
                    themeManager.applyTheme("auto")
                }
                
                try {
                    onboardingCompleted.value = settingsPreferences.onboardingCompleted.first()
                    showOnboarding.value = !onboardingCompleted.value
                } catch (e: Exception) {
                    showOnboarding.value = true
                }
                
                if (showOnboarding.value) {
                    val backupManager = BackupManager(this@MainActivity)
                    val dbEmpty = try {
                        val db = AppointmentDatabase.getInstance(this@MainActivity)
                        val appointments = db.appointmentDao().getAll().first()
                        appointments.isEmpty()
                    } catch (e: Exception) {
                        true
                    }
                    val hasBackups = backupManager.getBackupFiles().isNotEmpty()
                    if (dbEmpty && hasBackups) {
                        showRestoreDialog.value = true
                    }
                }
            }
            
            CompositionLocalProvider(LocalThemeManager provides themeManager) {
                val currentThemeManager = LocalThemeManager.current
                
                val darkTheme = when (currentThemeManager.themeMode) {
                    "dark" -> true
                    "light" -> false
                    else -> isSystemInDarkTheme()
                }
                val dynamicColor = currentThemeManager.themeMode == "auto"
                
                val view = LocalView.current
                val window = (view.context as ComponentActivity).window
                DisposableEffect(darkTheme, window) {
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                    WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        window.statusBarColor = if (darkTheme) {
                            android.graphics.Color.BLACK
                        } else {
                            android.graphics.Color.WHITE
                        }
                    }
                    onDispose { }
                }
                
                AgendaClientiTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
                    if (showRestoreDialog.value) {
                        val backupManager = remember { BackupManager(this@MainActivity) }
                        val restoreMessage = remember { mutableStateOf<String?>(null) }
                        val isRestoring = remember { mutableStateOf(false) }
                        AlertDialog(
                            onDismissRequest = { showRestoreDialog.value = false },
                            title = { Text("Ripristina backup") },
                            text = {
                                Column {
                                    Text("È stato trovato un backup precedente. Vuoi ripristinare i dati?")
                                    restoreMessage.value?.let { message ->
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(text = message, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        isRestoring.value = true
                                        restoreMessage.value = null
                                        scope.launch {
                                            val backupFiles = backupManager.getBackupFiles()
                                            val latestBackup = backupFiles.maxByOrNull { it.lastModified() }
                                            if (latestBackup != null) {
                                                val result = backupManager.importData(latestBackup)
                                                if (result.isSuccess) {
                                                    showRestoreDialog.value = false
                                                } else {
                                                    restoreMessage.value = "Errore durante il ripristino"
                                                }
                                            } else {
                                                restoreMessage.value = "Nessun backup disponibile"
                                            }
                                            isRestoring.value = false
                                        }
                                    },
                                    enabled = !isRestoring.value
                                ) {
                                    Text("Ripristina")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRestoreDialog.value = false }) {
                                    Text("Salta")
                                }
                            }
                        )
                    }
                    
                    if (showOnboarding.value) {
                        OnboardingScreen(
                            navController = rememberNavController(),
                            onOnboardingFinished = { result ->
                                scope.launch {
                                    settingsPreferences.setReminderMode(result.reminderMode)
                                    settingsPreferences.setFixedTime(result.fixedHour, result.fixedMinute)
                                    settingsPreferences.setDefaultReminderMinutes(result.defaultReminderMinutes)
                                    settingsPreferences.setBackupEnabled(result.backupEnabled)
                                    settingsPreferences.setThemeMode(result.themeMode)
                                    settingsPreferences.setOnboardingCompleted(true)
                                    if (result.backupEnabled) {
                                        scheduleDailyBackup()
                                    } else {
                                        cancelDailyBackup()
                                    }
                                    showOnboarding.value = false
                                }
                            }
                        )
                    } else {
                        Surface(modifier = Modifier.fillMaxSize()) {
                            AppNavigation(alarmAppointmentId = alarmAppointmentId) {
                                _alarmAppointmentId.value = null
                            }
                        }
                    }
                }
            }
        }
    }
    
    private fun deleteTempPdfs() {
        runCatching {
            getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".pdf") }
                ?.forEach { it.delete() }
        }
    }

    private fun scheduleDailyBackup() {
        val backupWorkRequest = PeriodicWorkRequestBuilder<BackupWorker>(
            1, TimeUnit.DAYS
        ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "daily_backup_work",
            ExistingPeriodicWorkPolicy.KEEP,
            backupWorkRequest
        )
    }
    
    private fun cancelDailyBackup() {
        WorkManager.getInstance(this).cancelUniqueWork("daily_backup_work")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        _alarmAppointmentId.value = intent.getStringExtra(EXTRA_OPEN_APPOINTMENT_ID)
    }
}

@Composable
fun AppNavigation(alarmAppointmentId: State<String?>? = null, onAlarmConsumed: () -> Unit = {}) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val appointmentIdFromAlarm = alarmAppointmentId?.value
    
    val appointmentViewModel: AppointmentViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                val app = extras[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as android.app.Application
                @Suppress("UNCHECKED_CAST")
                return AppointmentViewModel(app) as T
            }
        }
    )
    val clientViewModel: ClientViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                val app = extras[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as android.app.Application
                @Suppress("UNCHECKED_CAST")
                return ClientViewModel(app) as T
            }
        }
    )
    val sharedViewModel: SharedViewModel = viewModel()
    
    androidx.compose.runtime.LaunchedEffect(appointmentIdFromAlarm) {
        if (!appointmentIdFromAlarm.isNullOrBlank()) {
            navController.navigate("detail/$appointmentIdFromAlarm") {
                launchSingleTop = true
            }
            onAlarmConsumed()
        }
    }
    
    NavHost(navController = navController, startDestination = "calendar") {
        composable("calendar") {
            CalendarScreen(
                navController = navController,
                viewModel = appointmentViewModel
            )
        }
        
        // ⚠️ ROUTE PER NUOVO APPUNTAMENTO (senza parametri)
        composable("form") {
            android.util.Log.d("MainActivity", "📝 Nuovo appuntamento")
            FormScreen(
                navController = navController,
                appointmentViewModel = appointmentViewModel,
                clientViewModel = clientViewModel
            )
        }
        
        // ⚠️ ROUTE PER MODIFICA - con ID (form/edit/{id})
        composable("form/edit/{appointmentId}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("appointmentId")
            android.util.Log.d("MainActivity", "✏️ Modifica appuntamento con ID: '$id'")
            if (id != null) {
                FormScreen(
                    navController = navController,
                    appointmentId = id,
                    appointmentViewModel = appointmentViewModel,
                    clientViewModel = clientViewModel
                )
            } else {
                FormScreen(
                    navController = navController,
                    appointmentViewModel = appointmentViewModel,
                    clientViewModel = clientViewModel
                )
            }
        }
        
        // ⚠️ ROUTE PER NUOVO APPUNTAMENTO CON DATA (form/date/{timestamp})
        composable("form/date/{dateMillis}") { backStackEntry ->
            val date = backStackEntry.arguments?.getString("dateMillis")?.toLongOrNull() ?: System.currentTimeMillis()
            android.util.Log.d("MainActivity", "📅 Nuovo appuntamento con data: $date")
            
            val clientName = sharedViewModel.clientName
            val clientPhone = sharedViewModel.clientPhone
            
            sharedViewModel.clientName = ""
            sharedViewModel.clientPhone = ""
            
            FormScreen(
                navController = navController,
                initialDate = date,
                initialClientName = clientName,
                initialClientPhone = clientPhone,
                appointmentViewModel = appointmentViewModel,
                clientViewModel = clientViewModel
            )
        }
        
        composable("detail/{appointmentId}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("appointmentId") ?: return@composable
            android.util.Log.d("MainActivity", "🔍 Navigazione a detail con ID: '$id'")
            DetailScreen(
                navController = navController,
                appointmentId = id,
                viewModel = appointmentViewModel
            )
        }
        
        composable("settings") {
            SettingsScreen(
                navController = navController,
                viewModel = appointmentViewModel
            )
        }
        
        composable("search") {
            SearchScreen(
                navController = navController,
                viewModel = appointmentViewModel
            )
        }
        
        composable("backup_management") {
            BackupManagementScreen(
                navController = navController
            )
        }

        composable("statistics") {
            StatisticsScreen(
                navController = navController,
                appointmentViewModel = appointmentViewModel,
                clientViewModel = clientViewModel
            )
        }
        
        composable("clients_select/{dateMillis}") { backStackEntry ->
            val date = backStackEntry.arguments?.getString("dateMillis")?.toLongOrNull() ?: System.currentTimeMillis()
            ClientListScreen(
                navController = navController,
                clientViewModel = clientViewModel,
                selectMode = true,
                onClientSelected = { client ->
                    sharedViewModel.clientName = client.name
                    sharedViewModel.clientPhone = client.phone
                    navController.navigate("form/date/$date") {
                        popUpTo("clients_select/$date") { inclusive = true }
                    }
                }
            )
        }
        
        composable("clients_list") {
            ClientListScreen(
                navController = navController,
                clientViewModel = clientViewModel,
                selectMode = false
            )
        }
    }
}
