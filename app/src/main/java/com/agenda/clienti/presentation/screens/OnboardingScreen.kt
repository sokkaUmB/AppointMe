@file:OptIn(ExperimentalMaterial3Api::class)

package com.agenda.clienti.presentation.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.*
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.core.app.ActivityCompat
import androidx.navigation.NavController
import com.agenda.clienti.R
import com.agenda.clienti.backup.BackupWorker
import com.agenda.clienti.ui.theme.LocalThemeManager
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

data class OnboardingResult(
    val reminderMode: Boolean,
    val fixedHour: Int,
    val fixedMinute: Int,
    val defaultReminderMinutes: Int,
    val backupEnabled: Boolean,
    val themeMode: String
)

@Composable
fun OnboardingScreen(
    navController: NavController,
    onOnboardingFinished: (OnboardingResult) -> Unit
) {
    val context = LocalContext.current
    val settingsPreferences = remember { SettingsPreferences(context) }
    val themeManager = LocalThemeManager.current
    
    var currentPage by remember { mutableIntStateOf(0) }
    var reminderMode by remember { mutableStateOf(true) }
    var fixedHour by remember { mutableIntStateOf(10) }
    var fixedMinute by remember { mutableIntStateOf(0) }
    var backupEnabled by remember { mutableStateOf(true) }
    var showFixedTimePicker by remember { mutableStateOf(false) }
    var defaultReminderMinutes by remember { mutableIntStateOf(1440) }
    var reminderMinutesText by remember { mutableStateOf(defaultReminderMinutes.toString()) }
    var isUserEditingReminder by remember { mutableStateOf(false) }
    var permissionsGranted by remember { mutableStateOf(false) }
    var batteryOptimizationEnabled by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pm = context.getSystemService(android.os.PowerManager::class.java)
                batteryOptimizationEnabled = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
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
    }
    
    LaunchedEffect(defaultReminderMinutes) {
        if (!isUserEditingReminder && reminderMinutesText.isNotBlank()) {
            reminderMinutesText = defaultReminderMinutes.toString()
        }
    }
    
    LaunchedEffect(reminderMode) {
        settingsPreferences.setReminderMode(reminderMode)
    }
    LaunchedEffect(defaultReminderMinutes) {
        settingsPreferences.setDefaultReminderMinutes(defaultReminderMinutes)
    }
    LaunchedEffect(backupEnabled) {
        settingsPreferences.setBackupEnabled(backupEnabled)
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
    
    val pages = listOf("benvenuto", "permessi", "tema", "promemoria", "backup")
    
    Scaffold(
        topBar = {
            if (currentPage > 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Passaggio ${currentPage + 1} di ${pages.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { (currentPage + 1).toFloat() / pages.size },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    )
                }
            }
        },
        bottomBar = {
            if (currentPage > 0 && currentPage < pages.size - 1) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { currentPage-- }) {
                            Text("Indietro")
                        }
                        Button(
                            onClick = { currentPage++ },
                            enabled = currentPage != 1 || permissionsGranted
                        ) {
                            Text("Avanti")
                        }
                    }
                }
            } else if (currentPage == pages.size - 1) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { currentPage-- }) {
                            Text("Indietro")
                        }
                        Button(
                            onClick = {
                                onOnboardingFinished(
                                    OnboardingResult(
                                        reminderMode = reminderMode,
                                        fixedHour = fixedHour,
                                        fixedMinute = fixedMinute,
                                        defaultReminderMinutes = defaultReminderMinutes,
                                        backupEnabled = backupEnabled,
                                        themeMode = themeManager.themeMode
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !(backupEnabled && !batteryOptimizationEnabled)
                        ) {
                            Text("Inizia a usare AppointMe")
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        AnimatedContent(
            targetState = currentPage,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            label = "onboarding"
        ) { page ->
            when (page) {
                0 -> WelcomeStep(onStart = { currentPage++ })
                1 -> PermissionsStep(
                    onPermissionsResult = { granted ->
                        permissionsGranted = granted
                        if (granted) currentPage++
                    },
                    onRequiredPermissionsChanged = { granted ->
                        permissionsGranted = granted
                    }
                )
                2 -> ThemeStep(
                    themeMode = themeManager.themeMode,
                    onThemeSelected = { mode ->
                        themeManager.updateTheme(mode)
                    }
                )
                3 -> ReminderStep(
                    reminderMode = reminderMode,
                    fixedHour = fixedHour,
                    fixedMinute = fixedMinute,
                    defaultReminderMinutes = defaultReminderMinutes,
                    onReminderModeChanged = { reminderMode = it },
                    onTimeSelected = { hour, minute ->
                        fixedHour = hour
                        fixedMinute = minute
                    },
                    onDefaultReminderMinutesChanged = { defaultReminderMinutes = it },
                    onShowTimePicker = { showFixedTimePicker = it }
                )
                4 -> BackupStep(
                    backupEnabled = backupEnabled,
                    batteryOptimizationEnabled = batteryOptimizationEnabled,
                    onBackupEnabledChanged = { backupEnabled = it },
                     onFinished = {}
                )
            }
        }
    }
    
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
}

@Composable
fun WelcomeStep(onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.CalendarToday,
            contentDescription = "Logo",
            modifier = Modifier.size(120.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = "Benvenuto in AppointMe",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Gestisci appuntamenti e invia promemoria SMS automatici ai tuoi clienti.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Inizia")
        }
    }
}

@Composable
fun PermissionsStep(
    onPermissionsResult: (Boolean) -> Unit,
    onRequiredPermissionsChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    
    val requiredPermissions = remember {
        arrayOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.SEND_SMS
        )
    }
    val recommendedPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.POST_NOTIFICATIONS
    } else {
        null
    }
    
    var requiredGranted by remember { mutableStateOf(false) }
    var recommendedGranted by remember { mutableStateOf(false) }
    var permanentlyDenied by remember { mutableStateOf(false) }
    var deniedPermissions by remember { mutableStateOf<List<String>>(emptyList()) }
    var autoRequested by remember { mutableStateOf(false) }
    
    fun updatePermissionStatus() {
        val requiredResults = requiredPermissions.map { perm ->
            perm to ContextCompat.checkSelfPermission(context, perm)
        }
        
        requiredGranted = requiredResults.all { it.second == PackageManager.PERMISSION_GRANTED }
        deniedPermissions = requiredResults.filter { it.second != PackageManager.PERMISSION_GRANTED }.map { it.first }
        permanentlyDenied = deniedPermissions.any { perm ->
            !ActivityCompat.shouldShowRequestPermissionRationale(context as Activity, perm)
        }
        
        recommendedPermission?.let {
            recommendedGranted = ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        } ?: run {
            recommendedGranted = true
        }
        
        onRequiredPermissionsChanged(requiredGranted)
    }
    
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                updatePermissionStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        updatePermissionStatus()
        if (requiredGranted) {
            onPermissionsResult(true)
        }
    }
    
    LaunchedEffect(Unit) {
        updatePermissionStatus()
        delay(1500)
        if (!requiredGranted && !autoRequested) {
            autoRequested = true
            permissionLauncher.launch(requiredPermissions + listOfNotNull(recommendedPermission))
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Security,
            contentDescription = "Permessi",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Permessi obbligatori",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Questi permessi sono obbligatori per procedere:",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        PermissionItem(
            icon = Icons.Default.Contacts,
            title = "Contatti",
            description = "Importare i clienti dalla rubrica",
            granted = requiredGranted && !deniedPermissions.contains(Manifest.permission.READ_CONTACTS)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        PermissionItem(
            icon = Icons.AutoMirrored.Filled.Message,
            title = "SMS",
            description = "Inviare promemoria automatici",
            granted = requiredGranted && !deniedPermissions.contains(Manifest.permission.SEND_SMS)
        )
        
        if (recommendedPermission != null) {
            Spacer(modifier = Modifier.height(12.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    PermissionItem(
                        icon = Icons.Default.Notifications,
                        title = "Notifiche",
                        description = "Avvisare l'utente",
                        granted = recommendedGranted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Non obbligatorio ma consigliato",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        if (permanentlyDenied) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = "Attenzione",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Permessi negati permanentemente",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Per procedere, devi abilitare i permessi manualmente dalle impostazioni dell'app.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }
                    ) {
                        Text("Vai alle impostazioni")
                    }
                }
            }
        } else if (!requiredGranted && deniedPermissions.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Permessi non concessi",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Concedi tutti i permessi obbligatori per procedere.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = {
                        permissionLauncher.launch(requiredPermissions + listOfNotNull(recommendedPermission))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Riprova")
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    granted: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (granted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = title,
                modifier = Modifier.size(40.dp),
                tint = if (granted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (granted) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Concesso",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ThemeStep(
    themeMode: String,
    onThemeSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Palette,
            contentDescription = "Tema",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Scegli il tema",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Seleziona l'aspetto grafico dell'app",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = themeMode == "auto",
                onClick = { onThemeSelected("auto") },
                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = "Auto") },
                label = { Text("Auto") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = themeMode == "light",
                onClick = { onThemeSelected("light") },
                leadingIcon = { Icon(Icons.Default.LightMode, contentDescription = "Chiaro") },
                label = { Text("Chiaro") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = themeMode == "dark",
                onClick = { onThemeSelected("dark") },
                leadingIcon = { Icon(Icons.Default.DarkMode, contentDescription = "Scuro") },
                label = { Text("Scuro") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ReminderStep(
    reminderMode: Boolean,
    fixedHour: Int,
    fixedMinute: Int,
    defaultReminderMinutes: Int,
    onReminderModeChanged: (Boolean) -> Unit,
    onTimeSelected: (Int, Int) -> Unit,
    onDefaultReminderMinutesChanged: (Int) -> Unit,
    onShowTimePicker: (Boolean) -> Unit
) {
    var reminderMinutesText by remember(defaultReminderMinutes) { mutableStateOf(defaultReminderMinutes.toString()) }
    var isUserEditingReminder by remember { mutableStateOf(false) }
    
    LaunchedEffect(defaultReminderMinutes) {
        if (!isUserEditingReminder && reminderMinutesText.isNotBlank()) {
            reminderMinutesText = defaultReminderMinutes.toString()
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.NotificationsActive,
            contentDescription = "Promemoria",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Promemoria SMS",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Scegli come e quando inviare i promemoria ai clienti",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (reminderMode) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (reminderMode) "Orario fisso" else "Minuti prima",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (reminderMode) {
                                "Il giorno prima alle ${String.format("%02d:%02d", fixedHour, fixedMinute)}"
                            } else {
                                "$defaultReminderMinutes minuti prima dell'appuntamento"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = reminderMode,
                        onCheckedChange = onReminderModeChanged
                    )
                }
                
                if (reminderMode) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { onShowTimePicker(true) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = "Modifica orario")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Modifica orario")
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    val reminderHours = defaultReminderMinutes / 60
                    val reminderMins = defaultReminderMinutes % 60
                    val reminderTimeText = if (reminderMins == 0) {
                        "$reminderHours ore"
                    } else {
                        "$reminderHours ore e $reminderMins minuti"
                    }
                    Text(
                        text = "Promemoria: $reminderTimeText prima",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = reminderMinutesText,
                            onValueChange = { value ->
                                reminderMinutesText = value
                                if (value.isBlank()) {
                                    
                                } else {
                                    val minutes = value.toIntOrNull()
                                    if (minutes != null && minutes > 0) {
                                        onDefaultReminderMinutesChanged(minutes)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { focusState ->
                                    isUserEditingReminder = focusState.isFocused
                                    if (!focusState.isFocused) {
                                        if (reminderMinutesText.isBlank()) {
                                            onDefaultReminderMinutesChanged(1)
                                        } else {
                                            val minutes = reminderMinutesText.toIntOrNull()
                                            if (minutes == null || minutes <= 0) {
                                                reminderMinutesText = defaultReminderMinutes.toString()
                                            }
                                        }
                                    }
                                },
                            label = { Text("Minuti prima") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        )
                        OutlinedButton(
                            onClick = {
                                val next = defaultReminderMinutes + 60
                                reminderMinutesText = next.toString()
                                onDefaultReminderMinutesChanged(next)
                            }
                        ) {
                            Text("+")
                        }
                    }
                    Text(
                        text = if (reminderMinutesText.isBlank()) {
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
}

@Composable
fun BackupStep(
    backupEnabled: Boolean,
    batteryOptimizationEnabled: Boolean,
    onBackupEnabledChanged: (Boolean) -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Backup,
            contentDescription = "Backup",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Backup automatico",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Attiva il backup giornaliero per proteggere i tuoi dati",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (backupEnabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Backup giornaliero",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ogni giorno alle 23:00",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = backupEnabled,
                        onCheckedChange = onBackupEnabledChanged
                    )
                }
                
                if (backupEnabled && !batteryOptimizationEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = "Attenzione",
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Attenzione",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Per garantire il backup, escludi AppointMe dalle ottimizzazioni batteria",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Escludi dalle ottimizzazioni")
                            }
                        }
                    }
                }
            }
        }
    }
}
