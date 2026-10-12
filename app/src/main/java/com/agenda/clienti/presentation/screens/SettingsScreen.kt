@file:OptIn(ExperimentalMaterial3Api::class)

package com.agenda.clienti.presentation.screens

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.PowerManager
import android.content.ContentUris
import android.provider.MediaStore
import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.navigation.NavController
import com.agenda.clienti.backup.BackupManager
import com.agenda.clienti.backup.BackupWorker
import com.agenda.clienti.notifications.NotificationHelper
import com.agenda.clienti.notifications.UserNotificationScheduler
import com.agenda.clienti.presentation.viewmodel.AppointmentViewModel
import com.agenda.clienti.sms.SmsScheduler
import com.agenda.clienti.sms.TemplateManager
import com.agenda.clienti.ui.theme.LocalThemeManager
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: AppointmentViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeManager = LocalThemeManager.current
    val backupManager = remember { BackupManager(context) }
    val templateManager = remember { TemplateManager(context) }
    val settingsPreferences = remember { SettingsPreferences(context) }
    val smsScheduler = remember { SmsScheduler(context) }
    
    var templates by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var selectedTemplateIndex by remember { mutableStateOf(0) }
    var editedTemplateText by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var backupFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var backupEnabled by remember { mutableStateOf(false) }
    var batteryOptimizationEnabled by remember { mutableStateOf(false) }
    var backupPendingActivation by remember { mutableStateOf(false) }
    var exactAlarmPermissionGranted by remember { mutableStateOf(true) }

    fun checkExactAlarmPermission(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(android.app.AlarmManager::class.java)
            alarmManager?.canScheduleExactAlarms() ?: true
        } else {
            true
        }
    }
    
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pm = context.getSystemService(android.os.PowerManager::class.java)
                batteryOptimizationEnabled = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
                exactAlarmPermissionGranted = checkExactAlarmPermission()
                if (backupPendingActivation && batteryOptimizationEnabled) {
                    backupPendingActivation = false
                    backupEnabled = true
                    scope.launch {
                        settingsPreferences.setBackupEnabled(true)
                        settingsPreferences.setBackupFailureCount(0)
                        val backupWorkRequest = PeriodicWorkRequestBuilder<BackupWorker>(
                            1, TimeUnit.DAYS
                        ).build()
                        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                            "daily_backup_work",
                            ExistingPeriodicWorkPolicy.KEEP,
                            backupWorkRequest
                        )
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    
    LaunchedEffect(Unit) {
        val pm = context.getSystemService(android.os.PowerManager::class.java)
        batteryOptimizationEnabled = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        exactAlarmPermissionGranted = checkExactAlarmPermission()
    }
    var backupFailureCount by remember { mutableStateOf(0) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var backupToRestore by remember { mutableStateOf<File?>(null) }
    var restoreBackupDateTime by remember { mutableStateOf<String?>(null) }
    var isRestoring by remember { mutableStateOf(false) }
    var showExternalImportConfirmDialog by remember { mutableStateOf(false) }
    var pendingExternalImport by remember { mutableStateOf<File?>(null) }
    var pendingExternalImportName by remember { mutableStateOf<String?>(null) }
    
    var reminderMode by remember { mutableStateOf(false) }
    var fixedHour by remember { mutableStateOf(10) }
    var fixedMinute by remember { mutableStateOf(0) }
    var showFixedTimePicker by remember { mutableStateOf(false) }
    var themeMode by remember { mutableStateOf("auto") }
    var defaultReminderMinutes by remember { mutableStateOf(1440) }
    var defaultReminderMinutesText by remember { mutableStateOf("1440") }
    var isUserEditingReminder by remember { mutableStateOf(false) }

    val isXiaomiDevice = remember {
        android.os.Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) ||
        android.os.Build.BRAND.equals("Xiaomi", ignoreCase = true) ||
        android.os.Build.BRAND.equals("Redmi", ignoreCase = true) ||
        android.os.Build.BRAND.equals("POCO", ignoreCase = true)
    }

    // Notifica all'utente N minuti prima dell'appuntamento
    var userNotifEnabled by remember { mutableStateOf(true) }
    var userNotifMinutesBefore by remember { mutableStateOf(15) }
    var userNotifMinutesText by remember { mutableStateOf("15") }
    var userNotifSoundUri by remember { mutableStateOf<String?>(null as String?) }
    var userNotifSoundName by remember { mutableStateOf("Suono di sistema") }
    var userNotifPermissionGranted by remember { mutableStateOf(true) }
    val userNotificationScheduler = remember { UserNotificationScheduler(context) }

    // SMS di conferma immediata con link calendario
    var confirmSmsEnabled by remember { mutableStateOf(false) }
    var confirmReminderHour by remember { mutableStateOf(8) }
    var confirmReminderMinute by remember { mutableStateOf(30) }
    var showConfirmTimePicker by remember { mutableStateOf(false) }
    var confirmIcsBaseUrl by remember { mutableStateOf("") }
    var isUserEditingIcsUrl by remember { mutableStateOf(false) }
    var confirmEventService by remember { mutableStateOf("mani") }
    var isUserEditingService by remember { mutableStateOf(false) }
    var autoMoveSmsEnabled by remember { mutableStateOf(true) }

    fun resolveSoundName(setting: String?): String = when (setting) {
        null -> "Suono di sistema"
        NotificationHelper.SOUND_SILENT -> "Silenzioso"
        else -> try {
            RingtoneManager.getRingtone(context, Uri.parse(setting))?.getTitle(context)
                ?: "Suono personalizzato"
        } catch (e: Exception) {
            "Suono personalizzato"
        }
    }
    
    LaunchedEffect(settingsPreferences) {
        settingsPreferences.defaultReminderMinutes.collect { 
            if (!isUserEditingReminder) {
                defaultReminderMinutes = it
                if (defaultReminderMinutesText.isNotBlank()) {
                    defaultReminderMinutesText = it.toString()
                }
            }
        }
    }
    
    LaunchedEffect(Unit) {
        try {
            templates = templateManager.getTemplates().first()
        } catch (e: Exception) {
            // Usa i template di default
        }
        backupFiles = backupManager.getBackupFiles()
        try {
            reminderMode = settingsPreferences.reminderMode.first()
            fixedHour = settingsPreferences.fixedHour.first()
            fixedMinute = settingsPreferences.fixedMinute.first()
            backupFailureCount = settingsPreferences.backupFailureCount.first()
            themeMode = settingsPreferences.themeMode.first()
        } catch (e: Exception) {
            // Usa valori di default
        }
        try {
            userNotifEnabled = settingsPreferences.userNotifEnabled.first()
            userNotifMinutesBefore = settingsPreferences.userNotifMinutesBefore.first()
            userNotifMinutesText = userNotifMinutesBefore.toString()
            userNotifSoundUri = settingsPreferences.userNotifSoundUri.first()
            userNotifSoundName = resolveSoundName(userNotifSoundUri)
        } catch (e: Exception) {
            // Usa valori di default
        }
        try {
            confirmSmsEnabled = settingsPreferences.confirmSmsEnabled.first()
            confirmReminderHour = settingsPreferences.confirmReminderHour.first()
            confirmReminderMinute = settingsPreferences.confirmReminderMinute.first()
            confirmIcsBaseUrl = settingsPreferences.confirmIcsBaseUrl.first()
            confirmEventService = settingsPreferences.confirmEventService.first()
            autoMoveSmsEnabled = settingsPreferences.autoMoveSmsEnabled.first()
        } catch (e: Exception) {
            // Usa valori di default
        }
        userNotifPermissionGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    
    LaunchedEffect(settingsPreferences) {
        settingsPreferences.backupEnabled.collect { backupEnabled = it }
    }

    LaunchedEffect(settingsPreferences) {
        if (!isUserEditingIcsUrl) {
            settingsPreferences.confirmIcsBaseUrl.collect { confirmIcsBaseUrl = it }
        }
    }

    // Selettore suono notifica promemoria (suoni di sistema, con opzione Silenzioso)
    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            val newValue = pickedUri?.toString() ?: NotificationHelper.SOUND_SILENT
            userNotifSoundUri = newValue
            userNotifSoundName = resolveSoundName(newValue)
            scope.launch {
                settingsPreferences.setUserNotifSoundUri(newValue)
                NotificationHelper(context).ensureUserReminderChannel()
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                val fileName = try {
                    val cursor = context.contentResolver.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )
                    cursor?.use {
                        if (it.moveToFirst()) {
                            val nameIndex = it.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME)
                            it.getString(nameIndex) ?: ""
                        } else {
                            ""
                        }
                    } ?: ""
                } catch (e: Exception) {
                    ""
                }
                val isBackupFile = fileName.isNotBlank() && fileName.startsWith("agenda_backup_") && fileName.endsWith(".json")
                if (isBackupFile) {
                    scope.launch {
                        try {
                            val file = File(context.cacheDir, "temp_backup.json")
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                file.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                            pendingExternalImport = file
                            pendingExternalImportName = fileName
                            showExternalImportConfirmDialog = true
                        } catch (e: Exception) {
                            backupStatus = "❌ Errore: ${e.message}"
                        }
                    }
                } else {
                    backupStatus = "❌ Seleziona un file di backup valido"
                }
            }
        }
    }


    fun openBackupPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        filePickerLauncher.launch(intent)
    }



    fun scheduleDailyBackup() {
        val backupWorkRequest = PeriodicWorkRequestBuilder<BackupWorker>(
            1, TimeUnit.DAYS
        ).build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "daily_backup_work",
            ExistingPeriodicWorkPolicy.KEEP,
            backupWorkRequest
        )
    }

    fun cancelDailyBackup() {
        WorkManager.getInstance(context).cancelUniqueWork("daily_backup_work")
    }

    fun openBatteryOptimizationSettings() {
        val intent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    }

    fun openExactAlarmSettings() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        }
    }

    fun openMiuiAutostartSettings() {
        try {
            val intent = Intent().apply {
                component = android.content.ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
            } catch (e2: Exception) {
                // Ignore
            }
        }
    }

    fun openMiuiPowerkeeperSettings() {
        try {
            val intent = Intent("miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY").apply {
                putExtra("package_name", context.packageName)
                putExtra("package_label", "AppointMe")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent().apply {
                    component = android.content.ComponentName(
                        "com.miui.powerkeeper",
                        "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
                    )
                    putExtra("package_name", context.packageName)
                    putExtra("package_label", "AppointMe")
                }
                context.startActivity(intent)
            } catch (e2: Exception) {
                try {
                    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                } catch (e3: Exception) {
                    // Ignore
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Impostazioni") },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ========== TEMA ==========
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tema",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = themeMode == "auto",
                                onClick = { themeManager.updateTheme("auto") },
                                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = "Auto") },
                                label = { Text("Auto") }
                            )
                            FilterChip(
                                selected = themeMode == "light",
                                onClick = { themeManager.updateTheme("light") },
                                leadingIcon = { Icon(Icons.Default.LightMode, contentDescription = "Chiaro") },
                                label = { Text("Chiaro") }
                            )
                            FilterChip(
                                selected = themeMode == "dark",
                                onClick = { themeManager.updateTheme("dark") },
                                leadingIcon = { Icon(Icons.Default.DarkMode, contentDescription = "Scuro") },
                                label = { Text("Scuro") }
                            )
                        }
                    }
                }
            }
            
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            
            // ========== RICERCA ==========
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate("search") },
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Cerca appuntamenti",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            
            // ========== STATISTICHE ==========
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate("statistics") },
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Statistiche",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            
            // ========== RUBRICA ==========
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate("clients_list") },
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Gestione rubrica clienti",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            
            // ========== BACKUP ==========
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Backup,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Backup e ripristino",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        try {
                                            val file = backupManager.exportData()
                                            if (file.isSuccess) {
                                                val path = file.getOrNull()?.absolutePath
                                                backupStatus = "✅ Backup creato: ${path?.substringAfterLast("/")}"
                                                backupFiles = backupManager.getBackupFiles()
                                            } else {
                                                backupStatus = "❌ Errore: ${file.exceptionOrNull()?.message}"
                                            }
                                        } catch (e: Exception) {
                                            backupStatus = "❌ Errore: ${e.message}"
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !isRestoring
                            ) {
                                Icon(Icons.Default.Save, contentDescription = "Backup")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Backup")
                            }
                            
                            Button(
                                onClick = { openBackupPicker() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                enabled = !isRestoring
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = "Ripristina")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ripristina")
                            }
                        }
                        
                        if (isRestoring) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        
                        if (backupStatus != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = backupStatus!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (backupStatus!!.startsWith("✅")) 
                                    MaterialTheme.colorScheme.primary 
                                else 
                                    MaterialTheme.colorScheme.error
                            )
                        }
                        
                        if (backupFiles.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Backup disponibili:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${backupFiles.size} / 10 conservati",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            backupFiles.forEach { file ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            backupToRestore = file
                                            restoreBackupDateTime = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ITALIAN)
                                                .format(Date(file.lastModified()))
                                            showRestoreConfirmDialog = true
                                        },
                                        enabled = !isRestoring
                                    ) {
                                        Text("Ripristina", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
            
            // ========== BACKUP AUTOMATICO ==========
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = "Backup automatico")
                            Column {
                                Text("Backup automatico giornaliero", style = MaterialTheme.typography.bodyLarge)
                                Text("Ogni giorno", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = backupEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !batteryOptimizationEnabled) {
                                    backupPendingActivation = true
                                    val intent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                } else {
                                    backupEnabled = enabled
                                    scope.launch {
                                        settingsPreferences.setBackupEnabled(enabled)
                                        if (enabled) {
                                            settingsPreferences.setBackupFailureCount(0)
                                            scheduleDailyBackup()
                                        } else {
                                            cancelDailyBackup()
                                        }
                                    }
                                }
                            }
                        )
                    }
                    if (backupFailureCount >= 3) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "⚠️ Backup disabilitato automaticamente dopo ripetuti errori. Controlla lo spazio disponibile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            
            // ========== GESTIONE BACKUP ==========
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate("backup_management") },
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Gestione backup",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            
            // ========== BATTERY OPTIMIZATION ==========
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                if (batteryOptimizationEnabled) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = "Battery optimization",
                                tint = if (batteryOptimizationEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Column {
                                Text(
                                    text = if (batteryOptimizationEnabled) "Backup protetto" else "Backup non garantito",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (batteryOptimizationEnabled) {
                                        "App esclusa dalle ottimizzazioni batteria"
                                    } else {
                                        "L'ottimizzazione batteria potrebbe ritardare il backup automatico"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        if (!batteryOptimizationEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { openBatteryOptimizationSettings() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = "Impostazioni batteria")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Escludi dalle ottimizzazioni batteria")
                            }
                        }
                    }
                }
            }

            // ========== SVEGLIE E PROMEMORIA (EXACT ALARM) ==========
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    if (exactAlarmPermissionGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = "Sveglie e promemoria",
                                    tint = if (exactAlarmPermissionGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Column {
                                    Text(
                                        text = if (exactAlarmPermissionGranted) "Invio SMS puntuale attivo" else "Permesso allarmi esatti non concesso",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = if (exactAlarmPermissionGranted) {
                                            "L'app può impostare allarmi esatti per inviare gli SMS al minuto stabilito"
                                        } else {
                                            "Senza questo permesso gli SMS potrebbero essere ritardati o non partire"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!exactAlarmPermissionGranted) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { openExactAlarmSettings() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Alarm, contentDescription = "Sveglie e promemoria")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Abilita allarmi esatti nelle impostazioni")
                                }
                            }
                        }
                    }
                }
            }
            
            // ========== OTTIMIZZAZIONE XIAOMI / MIUI ==========
            if (isXiaomiDevice) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Bolt,
                                    contentDescription = "Ottimizzazione Xiaomi",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Protezione Xiaomi / MIUI",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Impedisci a MIUI di terminare l'agenda o bloccare l'invio degli SMS a schermo spento",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedButton(
                                onClick = { openMiuiAutostartSettings() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PowerSettingsNew, contentDescription = "Avvio automatico")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("1. Abilita Avvio automatico")
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = { openMiuiPowerkeeperSettings() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.BatteryChargingFull, contentDescription = "Risparmio energetico MIUI")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("2. Risparmio MIUI: Nessuna restrizione")
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            
            // ========== MODALITÀ PROMEMORIA ==========
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Modalità promemoria SMS",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Scegli come calcolare il momento di invio del SMS promemoria",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (reminderMode) "Orario fisso" else "Minuti prima",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = reminderMode,
                                onCheckedChange = {
                                    reminderMode = it
                                    scope.launch {
                                        settingsPreferences.setReminderMode(it)
                                        smsScheduler.rescheduleAllFuture()
                                    }
                                }
                            )
                        }

                        if (reminderMode) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Orario SMS: ${String.format("%02d:%02d", fixedHour, fixedMinute)} del giorno prima",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showFixedTimePicker = true }
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = "Modifica orario")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Modifica orario")
                            }
                        } else {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (defaultReminderMinutesText.isBlank()) {
                                    "Promemoria: 1 minuto prima"
                                } else {
                                    val reminderHours = defaultReminderMinutes / 60
                                    val reminderMins = defaultReminderMinutes % 60
                                    val reminderTimeText = if (reminderMins == 0) {
                                        "$reminderHours ore"
                                    } else {
                                        "$reminderHours ore e $reminderMins minuti"
                                    }
                                    "Promemoria: $reminderTimeText prima"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = defaultReminderMinutesText,
                                    onValueChange = { value ->
                                        defaultReminderMinutesText = value
                                        if (value.isBlank()) {
                                            
                                        } else {
                                            val minutes = value.toIntOrNull()
                                            if (minutes != null && minutes > 0) {
                                                defaultReminderMinutes = minutes
                                                scope.launch {
                                                    settingsPreferences.setDefaultReminderMinutes(minutes)
                                                    smsScheduler.rescheduleAllFuture()
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { focusState ->
                                            isUserEditingReminder = focusState.isFocused
                                            if (!focusState.isFocused) {
                                                if (defaultReminderMinutesText.isBlank()) {
                                                    defaultReminderMinutes = 1
                                                    scope.launch {
                                                        settingsPreferences.setDefaultReminderMinutes(1)
                                                        smsScheduler.rescheduleAllFuture()
                                                    }
                                                } else {
                                                    val minutes = defaultReminderMinutesText.toIntOrNull()
                                                    if (minutes == null || minutes <= 0) {
                                                        defaultReminderMinutesText = defaultReminderMinutes.toString()
                                                    }
                                                }
                                            }
                                        },
                                    label = { Text("Minuti prima") },
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val current = if (defaultReminderMinutesText.isBlank()) 0 else defaultReminderMinutes
                                        val next = current + 60
                                        defaultReminderMinutes = next
                                        defaultReminderMinutesText = next.toString()
                                        scope.launch {
                                            settingsPreferences.setDefaultReminderMinutes(next)
                                            smsScheduler.rescheduleAllFuture()
                                        }
                                    }
                                ) {
                                    Text("+")
                                }
                            }
                            val reminderHours = defaultReminderMinutes / 60
                            val reminderMins = defaultReminderMinutes % 60
                            val reminderTimeText = if (reminderMins == 0) {
                                "$reminderHours ore"
                            } else {
                                "$reminderHours ore e $reminderMins minuti"
                            }
                            Text(
                                text = if (defaultReminderMinutesText.isBlank()) {
                                    "Il promemoria verrà inviato 1 minuto prima dell'appuntamento"
                                } else {
                                    "Il promemoria verrà inviato $reminderTimeText prima dell'appuntamento"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            
            // ========== PROMEMORIA APPUNTAMENTO (NOTIFICA UTENTE) ==========
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Promemoria appuntamento",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Ricevi una notifica qualche minuto prima di ogni appuntamento",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Notifica prima dell'appuntamento",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = userNotifEnabled,
                                onCheckedChange = { enabled ->
                                    userNotifEnabled = enabled
                                    scope.launch {
                                        settingsPreferences.setUserNotifEnabled(enabled)
                                        if (enabled) {
                                            userNotificationScheduler.rescheduleAllFuture()
                                        } else {
                                            userNotificationScheduler.cancelAllFuture()
                                        }
                                    }
                                }
                            )
                        }

                        if (userNotifEnabled) {
                            if (!userNotifPermissionGranted) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "⚠️ Permesso notifiche non concesso: abilitalo dalle impostazioni di sistema per ricevere gli avvisi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // --- Anticipo configurabile ---
                            Text(
                                text = "Anticipo notifica",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = userNotifMinutesText,
                                    onValueChange = { value ->
                                        userNotifMinutesText = value
                                        val minutes = value.toIntOrNull()
                                        if (minutes != null && minutes >= 0) {
                                            userNotifMinutesBefore = minutes
                                            scope.launch {
                                                settingsPreferences.setUserNotifMinutesBefore(minutes)
                                                userNotificationScheduler.rescheduleAllFuture()
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    label = { Text("Minuti prima") },
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                    )
                                )
                                OutlinedButton(
                                    onClick = {
                                        val next = (userNotifMinutesText.toIntOrNull() ?: 0) + 5
                                        userNotifMinutesBefore = next
                                        userNotifMinutesText = next.toString()
                                        scope.launch {
                                            settingsPreferences.setUserNotifMinutesBefore(next)
                                            userNotificationScheduler.rescheduleAllFuture()
                                        }
                                    }
                                ) {
                                    Text("+5")
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Verrai avvisato $userNotifMinutesBefore minuti prima di ogni appuntamento",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // --- Suono ---
                            Text(
                                text = "Suono notifica",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val pickIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Scegli suono promemoria")
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                        val current = userNotifSoundUri
                                        if (current != null && current != NotificationHelper.SOUND_SILENT) {
                                            putExtra(
                                                RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                                Uri.parse(current)
                                            )
                                        }
                                    }
                                    ringtonePickerLauncher.launch(pickIntent)
                                }
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = "Cambia suono")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(userNotifSoundName)
                            }
                        }
                    }
                }
            }

            // ========== SMS DI CONFERMA IMMEDIATA ==========
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SMS di conferma immediata",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Al salvataggio di un appuntamento, proponi l'invio immediato di un SMS al cliente con i link per aggiungerlo al proprio calendario",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Proponi SMS di conferma",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = confirmSmsEnabled,
                                onCheckedChange = { enabled ->
                                    confirmSmsEnabled = enabled
                                    scope.launch {
                                        settingsPreferences.setConfirmSmsEnabled(enabled)
                                    }
                                }
                            )
                        }

                        if (confirmSmsEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))

                            // --- Servizio nel titolo dell'evento calendario ---
                            Text(
                                text = "Servizio nel titolo",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (confirmEventService.isBlank()) {
                                    "Titolo evento: \"Appuntamento alle ore HH:mm\""
                                } else {
                                    "Titolo evento: \"Appuntamento $confirmEventService alle ore HH:mm\""
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = confirmEventService,
                                onValueChange = { value ->
                                    confirmEventService = value
                                    isUserEditingService = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focusState ->
                                        if (!focusState.isFocused) {
                                            isUserEditingService = false
                                            scope.launch {
                                                settingsPreferences.setConfirmEventService(confirmEventService)
                                            }
                                        }
                                    },
                                label = { Text("Servizio (es. mani)") },
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // --- Orario promemoria nel calendario del cliente ---
                            Text(
                                text = "Promemoria calendario: ${String.format("%02d:%02d", confirmReminderHour, confirmReminderMinute)} del giorno stesso",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Nota: Google Calendar usa i promemoria predefiniti del destinatario; l'orario è garantito su iPhone (Apple Calendar)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showConfirmTimePicker = true }
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = "Modifica orario")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Modifica orario")
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // --- URL Apps Script per il link iPhone (ICS) ---
                            Text(
                                text = "Link iPhone (ICS, opzionale)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Incolla l'URL del tuo Apps Script (vedi apps_script/ISTRUZIONI.md nel progetto). Se vuoto, l'SMS conterrà solo il link Google.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = confirmIcsBaseUrl,
                                onValueChange = { value ->
                                    confirmIcsBaseUrl = value
                                    isUserEditingIcsUrl = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focusState ->
                                        if (!focusState.isFocused) {
                                            isUserEditingIcsUrl = false
                                            scope.launch {
                                                settingsPreferences.setConfirmIcsBaseUrl(confirmIcsBaseUrl)
                                            }
                                        }
                                    },
                                label = { Text("URL Apps Script") },
                                singleLine = true,
                                placeholder = { Text("https://script.google.com/…") }
                            )
                        }
                    }
                }
            }

            // ========== SMS AUTOMATICI ALLO SPOSTAMENTO ==========
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SMS automatici allo spostamento",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Quando sposti un appuntamento che ha già ricevuto il promemoria: invia automaticamente l'SMS di annullamento allo slot vecchio e, se la nuova data è oggi (da un orario ancora futuro) o domani, invia subito il nuovo promemoria. Se attivazione disattivata, nessun SMS automatico: il promemoria resta programmato solo per le date oltre oggi/domani.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SMS automatici allo spostamento",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = autoMoveSmsEnabled,
                                onCheckedChange = { enabled ->
                                    autoMoveSmsEnabled = enabled
                                    scope.launch {
                                        settingsPreferences.setAutoMoveSmsEnabled(enabled)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // ========== TEMPLATE SMS ==========
item {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Message,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Template SMS",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Variabili disponibili:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "• {smsName} - Nome per SMS\n" +
                       "• {clientName} - Nome completo cliente\n" +
                       "• {title} - Titolo appuntamento\n" +
                       "• {day} - Giorno della settimana (es. Lunedì)\n" +
                       "• {date} - Data (es. 31/12/2024)\n" +
                       "• {time} - Ora (es. 14:30)\n" +
                       "• {clientPhone} - Telefono\n" +
                       "• {reminderTime} - Tempo del promemoria",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            templates.forEach { (index, template) ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = template,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        IconButton(
                            onClick = {
                                selectedTemplateIndex = index
                                editedTemplateText = template
                                showTemplateDialog = true
                            }
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Modifica template")
                        }
                    }
                }
            }
        }
    }
}
            
// ========== INFO ==========
item {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Informazioni",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "AppointMe v3.0",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "App per la gestione degli appuntamenti",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "• Database locale\n• Rubrica integrata\n• SMS personalizzati\n• Backup/Ripristino\n• Permessi avanzati per SMS esatti",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
        }
    }

    // ========== DIALOG MODIFICA TEMPLATE ==========
    if (showTemplateDialog) {
        var tempText by remember { mutableStateOf(editedTemplateText) }
        
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Modifica template",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = tempText,
                        onValueChange = { tempText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5,
                        label = { Text("Testo template") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                templateManager.updateTemplate(selectedTemplateIndex, tempText)
                                templates = templateManager.getTemplates().first()
                                showTemplateDialog = false
                            } catch (e: Exception) {
                                // Silenzioso
                            }
                        }
                    }
                ) {
                    Text("Salva")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateDialog = false }) {
                    Text("Annulla")
                }
            }
        )
    }

    // ========== DIALOG CONFERMA RIPRISTINO BACKUP ==========
    if (showRestoreConfirmDialog && backupToRestore != null) {
        AlertDialog(
            onDismissRequest = { 
                if (!isRestoring) {
                    showRestoreConfirmDialog = false
                    backupToRestore = null
                    restoreBackupDateTime = null
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Conferma ripristino backup",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Sei sicuro di voler ripristinare il backup del $restoreBackupDateTime?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Questa operazione sovrascriverà tutti gli appuntamenti e i clienti esistenti.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (isRestoring) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                isRestoring = true
                                val result = backupManager.importData(backupToRestore!!)
                                if (result.isSuccess) {
                                    val importedAppointments = result.getOrNull() ?: emptyList()
                                    importedAppointments.forEach { appointment ->
                                        if (!appointment.reminderSent) {
                                            try {
                                                smsScheduler.scheduleReminder(appointment)
                                            } catch (e: Exception) {
                                                android.util.Log.e("SettingsScreen", "Errore programmazione SMS dopo restore", e)
                                            }
                                        }
                                    }
                                    backupStatus = "✅ Backup ripristinato: ${backupToRestore!!.name}"
                                    backupFiles = backupManager.getBackupFiles()
                                } else {
                                    backupStatus = "❌ Errore: ${result.exceptionOrNull()?.message}"
                                }
                            } catch (e: Exception) {
                                backupStatus = "❌ Errore: ${e.message}"
                            } finally {
                                isRestoring = false
                                showRestoreConfirmDialog = false
                                backupToRestore = null
                                restoreBackupDateTime = null
                            }
                        }
                    },
                    enabled = !isRestoring
                ) {
                    if (isRestoring) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Ripristina")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        if (!isRestoring) {
                            showRestoreConfirmDialog = false
                            backupToRestore = null
                            restoreBackupDateTime = null
                        }
                    },
                    enabled = !isRestoring
                ) {
                    Text("Annulla")
                }
            }
        )
    }

    // ========== CONFERMA IMPORT BACKUP DA FILE ESTERNO ==========
    if (showExternalImportConfirmDialog && pendingExternalImport != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isRestoring) {
                    showExternalImportConfirmDialog = false
                    pendingExternalImport = null
                    pendingExternalImportName = null
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Conferma importazione backup",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Vuoi importare il backup \"${pendingExternalImportName ?: ""}\"?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Questa operazione sovrascriverà tutti gli appuntamenti e i clienti esistenti.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (isRestoring) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isRestoring = true
                        scope.launch {
                            try {
                                val file = pendingExternalImport
                                if (file != null) {
                                    val resultImport = backupManager.importData(file)
                                    if (resultImport.isSuccess) {
                                        val importedAppointments = resultImport.getOrNull() ?: emptyList()
                                        importedAppointments.forEach { appointment ->
                                            if (!appointment.reminderSent) {
                                                try {
                                                    smsScheduler.scheduleReminder(appointment)
                                                } catch (e: Exception) {
                                                    android.util.Log.e("SettingsScreen", "Errore programmazione SMS dopo restore", e)
                                                }
                                            }
                                        }
                                        backupStatus = "✅ Backup importato con successo!"
                                        backupFiles = backupManager.getBackupFiles()
                                    } else {
                                        backupStatus = "❌ Errore durante l'importazione: ${resultImport.exceptionOrNull()?.message}"
                                    }
                                }
                            } catch (e: Exception) {
                                backupStatus = "❌ Errore: ${e.message}"
                            } finally {
                                isRestoring = false
                                showExternalImportConfirmDialog = false
                                pendingExternalImport = null
                                pendingExternalImportName = null
                            }
                        }
                    },
                    enabled = !isRestoring
                ) {
                    if (isRestoring) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Importa")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!isRestoring) {
                            showExternalImportConfirmDialog = false
                            pendingExternalImport = null
                            pendingExternalImportName = null
                        }
                    },
                    enabled = !isRestoring
                ) {
                    Text("Annulla")
                }
            }
        )
    }

    // ========== TIME PICKER PER ORARIO FISSO ==========
    if (showFixedTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = fixedHour,
            initialMinute = fixedMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showFixedTimePicker = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Orario promemoria SMS",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        fixedHour = timePickerState.hour
                        fixedMinute = timePickerState.minute
                        scope.launch {
                            settingsPreferences.setFixedTime(fixedHour, fixedMinute)
                            smsScheduler.rescheduleAllFuture()
                        }
                        showFixedTimePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFixedTimePicker = false }) {
                    Text("Annulla")
                }
            }
        )
    }

    if (showConfirmTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = confirmReminderHour,
            initialMinute = confirmReminderMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showConfirmTimePicker = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Orario promemoria nel calendario",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReminderHour = timePickerState.hour
                        confirmReminderMinute = timePickerState.minute
                        scope.launch {
                            settingsPreferences.setConfirmReminderTime(
                                timePickerState.hour, timePickerState.minute
                            )
                        }
                        showConfirmTimePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmTimePicker = false }) {
                    Text("Annulla")
                }
            }
        )
    }
}
