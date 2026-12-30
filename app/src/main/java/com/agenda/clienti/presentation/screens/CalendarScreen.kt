@file:OptIn(ExperimentalMaterial3Api::class)

package com.agenda.clienti.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.animation.core.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.presentation.viewmodel.AppointmentViewModel
import com.agenda.clienti.ui.components.AppointmentSmsStatusBadge
import com.agenda.clienti.utils.PdfGenerator
import com.agenda.clienti.utils.SettingsPreferences
import android.content.Intent
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.*

@Composable
fun CalendarScreen(
    navController: NavController,
    viewModel: AppointmentViewModel
) {
    val appointments by viewModel.appointments.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val context = LocalContext.current
    val settingsPreferences = remember { SettingsPreferences(context) }
    val nonWorkingDays by settingsPreferences.nonWorkingDays.collectAsState(initial = emptySet())
    var showNonWorkingDaysDialog by remember { mutableStateOf(false) }
    var pendingBlockDayWithAppointments by remember { mutableStateOf<Pair<String, Int>?>(null) }

    val today = LocalDate.now()
    var displayYear by rememberSaveable { mutableStateOf(today.year) }
    var displayMonth by rememberSaveable { mutableStateOf(today.monthValue - 1) }
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    var selectedYear by rememberSaveable { mutableStateOf(today.year) }
    var selectedMonth by rememberSaveable { mutableStateOf(today.monthValue - 1) }
    var selectedDay by rememberSaveable { mutableStateOf(today.dayOfMonth) }

    val backStackEntry = navController.currentBackStackEntry
    LaunchedEffect(backStackEntry) {
        backStackEntry?.savedStateHandle?.getStateFlow<Long?>("selected_date_millis", null)?.collect { timestamp ->
            if (timestamp != null && timestamp > 0) {
                val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                val y = cal.get(Calendar.YEAR)
                val m = cal.get(Calendar.MONTH)
                val d = cal.get(Calendar.DAY_OF_MONTH)
                displayYear = y
                displayMonth = m
                selectedYear = y
                selectedMonth = m
                selectedDay = d
                backStackEntry.savedStateHandle.remove<Long?>("selected_date_millis")
            }
        }
    }

    var dragOffset by remember { mutableStateOf(0f) }
    val snackbarHostState = remember { SnackbarHostState() }
    var isSnackbarVisible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var showPdfSheet by remember { mutableStateOf(false) }
    var pdfResult by remember { mutableStateOf<PdfGenerator.PdfResult?>(null) }

    var showBatchSmsDialog by remember { mutableStateOf(false) }
    var appointmentPendingDelete by remember { mutableStateOf<Appointment?>(null) }

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { targetUri ->
        val result = pdfResult
        if (targetUri == null || result == null) {
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            try {
                val copied = context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    result.file.inputStream().use { it.copyTo(out) }
                } != null
                if (copied) {
                    Toast.makeText(context, "PDF salvato", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Errore durante il salvataggio", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Errore durante il salvataggio", Toast.LENGTH_SHORT).show()
            } finally {
                result.file.delete()
                result.file.parentFile?.listFiles()
                    ?.filter { it.isFile && it.name.endsWith(".pdf") && it.name != result.file.name }
                    ?.forEach { it.delete() }
                pdfResult = null
                showPdfSheet = false
            }
        }
    }

    LaunchedEffect(snackbarHostState) {
        snapshotFlow { snackbarHostState.currentSnackbarData }
            .collectLatest { data ->
                isSnackbarVisible = data != null
            }
    }

    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN)
    val timeFormat = SimpleDateFormat("HH:mm", Locale.ITALIAN)
    val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.ITALIAN)
    val monthOnlyFormat = SimpleDateFormat("MMMM", Locale.ITALIAN)

    val appointmentsByDay = remember(appointments) {
        appointments.groupBy { app ->
            val cal = Calendar.getInstance().apply { timeInMillis = app.dataOra }
            "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}-${cal.get(Calendar.DAY_OF_MONTH)}"
        }
    }

    val appointmentsByMonth = remember(appointments) {
        appointments.groupBy { app ->
            val cal = Calendar.getInstance().apply { timeInMillis = app.dataOra }
            "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"
        }
    }

    fun getAppointmentsForDay(year: Int, month: Int, day: Int): List<Appointment> {
        return appointmentsByDay["$year-$month-$day"] ?: emptyList()
    }

    fun getAppointmentsForMonth(year: Int, month: Int): List<Appointment> {
        return appointmentsByMonth["$year-$month"] ?: emptyList()
    }

    val selectedDayAppointments = remember(selectedYear, selectedMonth, selectedDay, appointmentsByDay) {
        getAppointmentsForDay(selectedYear, selectedMonth, selectedDay)
    }

    val nextDayCal = Calendar.getInstance().apply {
        set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, 1)
    }
    val nextDayAppointments = remember(nextDayCal, appointmentsByDay) {
        getAppointmentsForDay(
            nextDayCal.get(Calendar.YEAR),
            nextDayCal.get(Calendar.MONTH),
            nextDayCal.get(Calendar.DAY_OF_MONTH)
        )
    }

    val monthAppointments = remember(displayYear, displayMonth, appointmentsByMonth) {
        getAppointmentsForMonth(displayYear, displayMonth)
    }

    val nextMonthYear = if (displayMonth == 11) displayYear + 1 else displayYear
    val nextMonth = if (displayMonth == 11) 0 else displayMonth + 1
    val nextMonthAppointments = remember(nextMonthYear, nextMonth, appointmentsByMonth) {
        getAppointmentsForMonth(nextMonthYear, nextMonth)
    }

    fun selectDay(year: Int, month: Int, day: Int) {
        selectedYear = year
        selectedMonth = month
        selectedDay = day
    }

    fun goToPreviousMonth() {
        val newYear = if (displayMonth == 0) displayYear - 1 else displayYear
        val newMonth = if (displayMonth == 0) 11 else displayMonth - 1
        displayYear = newYear
        displayMonth = newMonth
        selectDay(newYear, newMonth, 1)
    }

    fun goToNextMonth() {
        val newYear = if (displayMonth == 11) displayYear + 1 else displayYear
        val newMonth = if (displayMonth == 11) 0 else displayMonth + 1
        displayYear = newYear
        displayMonth = newMonth
        selectDay(newYear, newMonth, 1)
    }

    fun goToToday() {
        val todayCal = Calendar.getInstance()
        displayYear = todayCal.get(Calendar.YEAR)
        displayMonth = todayCal.get(Calendar.MONTH)
        selectDay(displayYear, displayMonth, todayCal.get(Calendar.DAY_OF_MONTH))
    }

    fun monthTitleText(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply { set(year, month, 1) }
        val monthName = monthOnlyFormat.format(cal.time)
            .replaceFirstChar { it.titlecase(Locale.ITALIAN) }
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        return if (year == currentYear) {
            monthName
        } else {
            "$monthName '${year % 100}"
        }
    }

    fun exportMonthPdf() {
        scope.launch {
            val result = PdfGenerator.generateMonthAppointments(
                context,
                monthAppointments,
                displayYear,
                displayMonth
            )
            if (result == null) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("Nessun appuntamento per questo mese")
                return@launch
            }
            result.file.parentFile?.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".pdf") && it.name != result.file.name }
                ?.forEach { it.delete() }
            pdfResult = result
            showPdfSheet = true
        }
    }

    fun closePdfSheet() {
        showPdfSheet = false
    }

    fun sharePdf(uri: android.net.Uri) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Condividi appuntamenti in PDF"))
        closePdfSheet()
    }

    fun openPdf(uri: android.net.Uri) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(Intent.createChooser(viewIntent, "Apri PDF"))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "Nessuna app installata per aprire il PDF", Toast.LENGTH_SHORT).show()
        }
        closePdfSheet()
    }

    fun pdfFileName(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply { set(year, month, 1) }
        val monthName = SimpleDateFormat("MMMM", Locale.ITALIAN)
            .format(cal.time)
            .replaceFirstChar { it.titlecase(Locale.ITALIAN) }
        return "Appuntamenti_${monthName}_$year.pdf"
    }

    fun savePdf() {
        val fileName = pdfFileName(displayYear, displayMonth)
        pdfSaveLauncher.launch(fileName)
    }

    fun onDayTap(year: Int, month: Int, day: Int) {
        selectDay(year, month, day)
        if (month != displayMonth || year != displayYear) {
            displayYear = year
            displayMonth = month
        }
    }

    fun showNonWorkingBlockedMessage() {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("Giorno non lavorativo: impossibile inserire appuntamenti")
        }
    }

    fun onDayLongPress(year: Int, month: Int, day: Int) {
        val dateIso = SettingsPreferences.toIsoDate(year, month, day)
        if (dateIso in nonWorkingDays) {
            onDayTap(year, month, day)
            showNonWorkingBlockedMessage()
            return
        }
        val cal = Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        navController.navigate("form/date/${cal.timeInMillis}")
    }

    fun isToday(year: Int, month: Int, day: Int): Boolean {
        val todayCal = Calendar.getInstance()
        return todayCal.get(Calendar.YEAR) == year &&
               todayCal.get(Calendar.MONTH) == month &&
               todayCal.get(Calendar.DAY_OF_MONTH) == day
    }

    fun isSelectedDay(year: Int, month: Int, day: Int): Boolean {
        return year == selectedYear && month == selectedMonth && day == selectedDay
    }

    val selectedDayTimestamp = remember(selectedYear, selectedMonth, selectedDay) {
        Calendar.getInstance().apply {
            set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val selectedDateIso = remember(selectedYear, selectedMonth, selectedDay) {
        SettingsPreferences.toIsoDate(selectedYear, selectedMonth, selectedDay)
    }
    val isSelectedDayNonWorking = selectedDateIso in nonWorkingDays

    val titleDate = Calendar.getInstance().apply {
        set(displayYear, displayMonth, 1)
    }

    var showNextDay by rememberSaveable { mutableStateOf(false) }
    var showMonthAppointments by rememberSaveable { mutableStateOf(false) }
    var showNextMonthAppointments by rememberSaveable { mutableStateOf(false) }

    val firstOfMonth = LocalDate.of(displayYear, displayMonth + 1, 1)
    val daysInMonth = firstOfMonth.lengthOfMonth()
    val dayOfWeek = firstOfMonth.dayOfWeek.value
    val firstDayOffset = dayOfWeek - 1

    val calendarGrid = remember(displayYear, displayMonth) {
        val grid = mutableListOf<List<Int?>>()
        var dayCounter = 1
        var week = mutableListOf<Int?>()

        repeat(firstDayOffset) {
            week.add(null)
        }

        while (dayCounter <= daysInMonth) {
            week.add(dayCounter)
            dayCounter++

            if (week.size == 7) {
                grid.add(week.toList())
                week = mutableListOf()
            }
        }

        if (week.isNotEmpty()) {
            while (week.size < 7) {
                week.add(null)
            }
            grid.add(week.toList())
        }

        grid
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        IconButton(onClick = { goToPreviousMonth() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Mese precedente",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = { goToNextMonth() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Mese successivo",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { showMonthPicker = true }
                                .padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = monthTitleText(displayYear, displayMonth),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { goToToday() }) {
                        Icon(Icons.Default.Today, contentDescription = "Oggi")
                    }
                    IconButton(onClick = { navController.navigate("search") }) {
                        Icon(Icons.Default.Search, contentDescription = "Cerca")
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Altre azioni")
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Esporta mese in PDF") },
                                leadingIcon = {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    exportMonthPdf()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Giorni non lavorativi") },
                                leadingIcon = {
                                    Icon(Icons.Default.DateRange, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showNonWorkingDaysDialog = true
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Rubrica clienti") },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    navController.navigate("clients_list")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Statistiche") },
                                leadingIcon = {
                                    Icon(Icons.Default.BarChart, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    navController.navigate("statistics")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Impostazioni") },
                                leadingIcon = {
                                    Icon(Icons.Default.Settings, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    navController.navigate("settings")
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (isSelectedDayNonWorking) {
                        showNonWorkingBlockedMessage()
                    } else {
                        navController.navigate("form/date/${selectedDayTimestamp}")
                    }
                },
                containerColor = if (isSelectedDayNonWorking) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    FloatingActionButtonDefaults.containerColor
                },
                contentColor = if (isSelectedDayNonWorking) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    contentColorFor(FloatingActionButtonDefaults.containerColor)
                }
            ) {
                Icon(
                    imageVector = if (isSelectedDayNonWorking) Icons.Default.EventBusy else Icons.Default.Add,
                    contentDescription = if (isSelectedDayNonWorking) "Giorno non lavorativo" else "Nuovo Appuntamento"
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        val screenWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
        val cellSize = (screenWidth.value / 7).dp

        val selectedDateObj = remember(selectedYear, selectedMonth, selectedDay) {
            Calendar.getInstance().apply {
                set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
        val nextDayDate = remember(selectedYear, selectedMonth, selectedDay) {
            Calendar.getInstance().apply {
                set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        val todayCal = remember { Calendar.getInstance() }
        val isTodaySelected = selectedYear == todayCal.get(Calendar.YEAR) &&
            selectedMonth == todayCal.get(Calendar.MONTH) &&
            selectedDay == todayCal.get(Calendar.DAY_OF_MONTH)
        val nextMonthDate = remember(nextMonthYear, nextMonth) {
            Calendar.getInstance().apply {
                set(nextMonthYear, nextMonth, 1)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // ========== CALENDARIO CON SWIPE ==========
            item(key = "calendar_grid") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { delta ->
                                dragOffset += delta
                                if (kotlin.math.abs(dragOffset) > 200f) {
                                    if (dragOffset > 0) {
                                        goToPreviousMonth()
                                    } else {
                                        goToNextMonth()
                                    }
                                    dragOffset = 0f
                                }
                            },
                            onDragStopped = {
                                dragOffset = 0f
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            val headerColors = listOf(
                                MaterialTheme.colorScheme.onSurface,
                                MaterialTheme.colorScheme.onSurface,
                                MaterialTheme.colorScheme.onSurface,
                                MaterialTheme.colorScheme.onSurface,
                                MaterialTheme.colorScheme.onSurface,
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                MaterialTheme.colorScheme.error
                            )
                            listOf("L", "M", "M", "G", "V", "S", "D").forEachIndexed { index, day ->
                                Text(
                                    text = day,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 4.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = headerColors[index]
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        calendarGrid.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                week.forEach { day ->
                                    if (day == null) {
                                        Box(modifier = Modifier.size(cellSize))
                                    } else {
                                        val dayAppointments = getAppointmentsForDay(displayYear, displayMonth, day)
                                        val dayIso = SettingsPreferences.toIsoDate(displayYear, displayMonth, day)

                                        DayCell(
                                            day = day,
                                            year = displayYear,
                                            month = displayMonth,
                                            appointments = dayAppointments,
                                            isToday = isToday(displayYear, displayMonth, day),
                                            isSelected = isSelectedDay(displayYear, displayMonth, day),
                                            isNonWorking = dayIso in nonWorkingDays,
                                            cellSize = cellSize,
                                            onTap = { onDayTap(displayYear, displayMonth, day) },
                                            onLongPress = { onDayLongPress(displayYear, displayMonth, day) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "divider_after_grid") {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            if (uiState.isLoading) {
                item(key = "loading_indicator") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            // ========== DATA SELEZIONATA ==========
            item(key = "selected_day_header") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = dateFormat.format(selectedDateObj.time),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedDayAppointments.size} appuntamenti",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedDayAppointments.any { it.isValidPhone() }) {
                                Spacer(modifier = Modifier.width(4.dp))
                                FilledTonalIconButton(
                                    onClick = { showBatchSmsDialog = true }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Invia promemoria del giorno",
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Controllo Giorno Non Lavorativo + Banner visibile
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSelectedDayNonWorking) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EventBusy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Giorno non lavorativo — Inserimento appuntamenti bloccato",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = isSelectedDayNonWorking,
                                onClick = {
                                    if (isSelectedDayNonWorking) {
                                        scope.launch {
                                            settingsPreferences.setNonWorkingDay(selectedDateIso, false)
                                        }
                                    } else if (selectedDayAppointments.isNotEmpty()) {
                                        pendingBlockDayWithAppointments = selectedDateIso to selectedDayAppointments.size
                                    } else {
                                        scope.launch {
                                            settingsPreferences.setNonWorkingDay(selectedDateIso, true)
                                        }
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                label = {
                                    Text(
                                        text = if (isSelectedDayNonWorking) "Rimuovi non lavorativo" else "Segna non lavorativo",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSelectedDayNonWorking) Icons.Default.EventAvailable else Icons.Default.EventBusy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.error
                                )
                            )

                            FilterChip(
                                selected = false,
                                onClick = { showNonWorkingDaysDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                label = {
                                    Text(
                                        text = "Periodo",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (selectedDayAppointments.isEmpty()) {
                item(key = "selected_day_empty") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.EventNote,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nessun appuntamento",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Premi + per aggiungerne uno",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = selectedDayAppointments,
                    key = { "sel_${it.id}" }
                ) { appointment ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                    ) {
                        SwipeableAppointmentItem(
                            appointment = appointment,
                            timeFormat = timeFormat,
                            onClick = {
                                navController.navigate("detail/${appointment.id}")
                            },
                            onDelete = { id ->
                                appointmentPendingDelete = appointments.find { it.id == id }
                            }
                        )
                    }
                }
            }

            // ========== GIORNO SUCCESSIVO ==========
            item(key = "divider_next_day") {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }

            item(key = "next_day_header") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { showNextDay = !showNextDay },
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (showNextDay) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showNextDay) "Nascondi" else "Espandi"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTodaySelected) "Domani (${dateFormat.format(nextDayDate.time)})" else dateFormat.format(nextDayDate.time),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = "${nextDayAppointments.size} appuntamenti",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (showNextDay) {
                if (nextDayAppointments.isEmpty()) {
                    item(key = "next_day_empty") {
                        Text(
                            text = "Nessun appuntamento per domani",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(
                        items = nextDayAppointments,
                        key = { "next_${it.id}" }
                    ) { appointment ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            SwipeableAppointmentItem(
                                appointment = appointment,
                                timeFormat = timeFormat,
                                onClick = {
                                    navController.navigate("detail/${appointment.id}")
                                },
                                onDelete = { id ->
                                    appointmentPendingDelete = appointments.find { it.id == id }
                                }
                            )
                        }
                    }
                }
            }

            // ========== MESE CORRENTE ==========
            item(key = "divider_month") {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }

            item(key = "month_header") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { showMonthAppointments = !showMonthAppointments },
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (showMonthAppointments) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showMonthAppointments) "Nascondi" else "Espandi"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = monthFormat.format(titleDate.time),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                        Text(
                            text = "${monthAppointments.size} appuntamenti",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (showMonthAppointments) {
                if (monthAppointments.isEmpty()) {
                    item(key = "month_empty") {
                        Text(
                            text = "Nessun appuntamento questo mese",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(
                        items = monthAppointments,
                        key = { "month_${it.id}" }
                    ) { appointment ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            SwipeableAppointmentItem(
                                appointment = appointment,
                                timeFormat = timeFormat,
                                onClick = {
                                    navController.navigate("detail/${appointment.id}")
                                },
                                onDelete = { id ->
                                    appointmentPendingDelete = appointments.find { it.id == id }
                                }
                            )
                        }
                    }
                }
            }

            // ========== MESE SUCCESSIVO ==========
            item(key = "divider_next_month") {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }

            item(key = "next_month_header") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { showNextMonthAppointments = !showNextMonthAppointments },
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (showNextMonthAppointments) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showNextMonthAppointments) "Nascondi" else "Espandi"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = monthFormat.format(nextMonthDate.time),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                        Text(
                            text = "${nextMonthAppointments.size} appuntamenti",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (showNextMonthAppointments) {
                if (nextMonthAppointments.isEmpty()) {
                    item(key = "next_month_empty") {
                        Text(
                            text = "Nessun appuntamento nel mese successivo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(
                        items = nextMonthAppointments,
                        key = { "nextmonth_${it.id}" }
                    ) { appointment ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            SwipeableAppointmentItem(
                                appointment = appointment,
                                timeFormat = timeFormat,
                                onClick = {
                                    navController.navigate("detail/${appointment.id}")
                                },
                                onDelete = { id ->
                                    appointmentPendingDelete = appointments.find { it.id == id }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog selettore mese/anno
    if (showMonthPicker) {
        com.agenda.clienti.presentation.screens.calendar.MonthPickerDialog(
            displayYear = displayYear,
            displayMonth = displayMonth,
            onDismiss = { showMonthPicker = false },
            onMonthYearSelected = { year, month ->
                displayYear = year
                displayMonth = month
                selectDay(year, month, 1)
            }
        )
    }

    if (showPdfSheet) {
        com.agenda.clienti.presentation.screens.calendar.PdfExportSheet(
            title = "Esporta PDF — ${monthTitleText(displayYear, displayMonth)}",
            uri = pdfResult?.uri,
            onShare = { sharePdf(it) },
            onSave = { savePdf() },
            onOpen = { openPdf(it) },
            onDismiss = { closePdfSheet() }
        )
    }

    // Dialog Conferma e Invio Massivo SMS del Giorno
    if (showBatchSmsDialog) {
        com.agenda.clienti.presentation.screens.calendar.BatchSmsDialog(
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            selectedDay = selectedDay,
            selectedDayAppointments = selectedDayAppointments,
            dateFormat = dateFormat,
            timeFormat = timeFormat,
            context = context,
            scope = scope,
            snackbarHostState = snackbarHostState,
            onDismiss = { showBatchSmsDialog = false }
        )
    }

    if (appointmentPendingDelete != null) {
        val appt = appointmentPendingDelete!!
        com.agenda.clienti.presentation.screens.form.dialogs.DeleteAppointmentDialog(
            clientName = appt.clientName,
            dataOra = appt.dataOra,
            isFuture = appt.dataOra > System.currentTimeMillis(),
            hasPhone = appt.isValidPhone(),
            onConfirmWithSms = {
                viewModel.deleteAppointment(appt.id, sendCancellationSms = true)
                scope.launch {
                    snackbarHostState.showSnackbar("Appuntamento eliminato e SMS inviato")
                }
                appointmentPendingDelete = null
            },
            onConfirmWithoutSms = {
                viewModel.deleteAppointment(appt.id, sendCancellationSms = false)
                scope.launch {
                    snackbarHostState.showSnackbar("Appuntamento eliminato")
                }
                appointmentPendingDelete = null
            },
            onDismiss = {
                appointmentPendingDelete = null
            }
        )
    }

    if (showNonWorkingDaysDialog) {
        com.agenda.clienti.presentation.screens.calendar.NonWorkingDaysDialog(
            nonWorkingDays = nonWorkingDays,
            appointments = appointments,
            initialDate = LocalDate.of(selectedYear, selectedMonth + 1, selectedDay),
            filterToMonth = true,
            onAddDates = { dates ->
                scope.launch {
                    settingsPreferences.addNonWorkingDays(dates)
                }
            },
            onRemoveDate = { dateIso ->
                scope.launch {
                    settingsPreferences.setNonWorkingDay(dateIso, false)
                }
            },
            onRemoveDates = { dates ->
                scope.launch {
                    settingsPreferences.removeNonWorkingDays(dates)
                }
            },
            onDismiss = { showNonWorkingDaysDialog = false }
        )
    }

    pendingBlockDayWithAppointments?.let { (dateIso, count) ->
        AlertDialog(
            onDismissRequest = { pendingBlockDayWithAppointments = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Appuntamenti già presenti") },
            text = {
                Text(
                    "In questa data sono già presenti $count appuntamenti. " +
                        "Vuoi comunque impostare il giorno come non lavorativo? " +
                        "Gli appuntamenti esistenti resteranno visibili e gestibili, ma non potrai aggiungerne di nuovi."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            settingsPreferences.setNonWorkingDay(dateIso, true)
                        }
                        pendingBlockDayWithAppointments = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Conferma")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBlockDayWithAppointments = null }) {
                    Text("Annulla")
                }
            }
        )
    }
}

@Composable
fun DayCell(
    day: Int,
    year: Int,
    month: Int,
    appointments: List<Appointment>,
    isToday: Boolean,
    isSelected: Boolean,
    isNonWorking: Boolean = false,
    cellSize: androidx.compose.ui.unit.Dp,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    Box(
        modifier = Modifier
            .size(cellSize)
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isSelected && isNonWorking -> MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    isNonWorking -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    appointments.isNotEmpty() -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    else -> Color.Transparent
                }
            )
            .then(
                if (isNonWorking) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp)
                    )
                } else {
                    Modifier
                }
            )
            .pointerInput(day, year, month) {
                detectTapGestures(
                    onTap = { currentOnTap() },
                    onLongPress = { currentOnLongPress() }
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = when {
                    isSelected -> FontWeight.Bold
                    isToday -> FontWeight.Bold
                    isNonWorking -> FontWeight.SemiBold
                    else -> FontWeight.Normal
                },
                color = when {
                    isNonWorking -> MaterialTheme.colorScheme.error
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primary
                    else -> getCalendarDayColor(day, month, year, -1)
                }
            )

            Spacer(modifier = Modifier.height(2.dp))

            when {
                isNonWorking -> {
                    Icon(
                        imageVector = Icons.Default.EventBusy,
                        contentDescription = "Giorno non lavorativo",
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                appointments.size >= 4 -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = appointments.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            maxLines = 1
                        )
                    }
                }
                appointments.isNotEmpty() -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(appointments.size) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        }
                                    )
                            )
                        }
                    }
                }
                else -> {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
fun SwipeableAppointmentItem(
    appointment: Appointment,
    timeFormat: SimpleDateFormat,
    onDelete: (String) -> Unit,
    onClick: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState) {
        snapshotFlow { dismissState.currentValue }
            .collectLatest { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) {
                    onDelete(appointment.id)
                    dismissState.reset()
                }
            }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val color = when (dismissState.targetValue) {
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Elimina",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        content = {
            CompactAppointmentItem(
                appointment = appointment,
                timeFormat = timeFormat,
                onClick = onClick
            )
        }
    )
}

@Composable
fun CompactAppointmentItem(
    appointment: Appointment,
    timeFormat: SimpleDateFormat,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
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
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = timeFormat.format(Date(appointment.dataOra)),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(50.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = appointment.title,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = appointment.clientName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            AppointmentSmsStatusBadge(appointment = appointment)
        }
    }
}
