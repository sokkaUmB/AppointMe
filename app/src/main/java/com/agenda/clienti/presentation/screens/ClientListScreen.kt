@file:OptIn(ExperimentalMaterial3Api::class)

package com.agenda.clienti.presentation.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.agenda.clienti.domain.model.Client
import com.agenda.clienti.presentation.viewmodel.ClientViewModel
import com.agenda.clienti.utils.getContactInfo
import com.agenda.clienti.utils.PhoneUtils
import kotlinx.coroutines.delay

@Composable
fun ClientListScreen(
    navController: NavController,
    clientViewModel: ClientViewModel,
    selectMode: Boolean = false,
    onClientSelected: (Client) -> Unit = {}
) {
    val context = LocalContext.current
    val clients by clientViewModel.clients.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<Client?>(null) }
    
    var newName by remember { mutableStateOf("") }
    var newSmsName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var showImportMessage by remember { mutableStateOf<String?>(null) }

    // Selettore contatti Android
    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            data?.data?.let { contactUri ->
                val contactInfo = getContactInfo(context.contentResolver, contactUri)
                if (contactInfo != null) {
                    val (name, phone) = contactInfo
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        val exists = clients.any { PhoneUtils.normalizePhone(it.phone) == PhoneUtils.normalizePhone(phone) }
                        if (!exists) {
                            clientViewModel.addClient(
                                Client(
                                    name = name,
                                    smsName = name,  // ⚠️ Inizializza Nome SMS con lo stesso nome
                                    phone = phone
                                )
                            )
                            showImportMessage = "✅ Contatto '$name' aggiunto!"
                        } else {
                            showImportMessage = "⚠ Numero ${PhoneUtils.sanitizePhone(phone)} già presente in rubrica"
                        }
                    }
                } else {
                    showImportMessage = "⚠️ Contatto senza numero di telefono"
                }
            }
        }
    }

    // Permessi contatti
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            showImportMessage = "⚠️ Permesso negato. Abilita dalla impostazioni."
        }
    }

    fun openContactPicker() {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }
    
    fun openEditDialog(client: Client) {
        editingClient = client
        newName = client.name
        newSmsName = client.smsName
        newPhone = client.phone
        showEditDialog = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (selectMode) "Seleziona Cliente" else "Rubrica Clienti") },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (!selectMode) {
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Nuovo Cliente")
                        }
                        IconButton(onClick = { openContactPicker() }) {
                            Icon(Icons.Default.Contacts, contentDescription = "Seleziona da rubrica")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (showImportMessage != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (showImportMessage!!.startsWith("✅")) 
                            MaterialTheme.colorScheme.primaryContainer 
                        else 
                            MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = showImportMessage!!,
                        modifier = Modifier.padding(12.dp),
                        color = if (showImportMessage!!.startsWith("✅")) 
                            MaterialTheme.colorScheme.onPrimaryContainer 
                        else 
                            MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                LaunchedEffect(showImportMessage) {
                    if (showImportMessage != null) {
                        delay(3000)
                        showImportMessage = null
                    }
                }
            }

            if (clients.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Nessun cliente in rubrica", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Aggiungi clienti dalla rubrica del telefono o manualmente",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!selectMode) {
                            Button(onClick = { showAddDialog = true }) {
                                Text("Aggiungi cliente")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { openContactPicker() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Icon(Icons.Default.Contacts, contentDescription = "Seleziona")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Seleziona da rubrica")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${clients.size} clienti in rubrica",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!selectMode) {
                                TextButton(
                                    onClick = { openContactPicker() },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Contacts,
                                        contentDescription = "Seleziona",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Seleziona da rubrica")
                                }
                            }
                        }
                    }
                    
                    items(clients) { client ->
                        ClientItem(
                            client = client,
                            selectMode = selectMode,
                            onSelect = {
                                if (selectMode) {
                                    // Usa il ViewModel per passare il cliente selezionato
                                    clientViewModel.selectClient(client)
                                    navController.navigateUp()
                                }
                            },
                            onEdit = {
                                if (!selectMode) {
                                    openEditDialog(client)
                                }
                            },
                            onDelete = {
                                if (!selectMode) {
                                    clientViewModel.deleteClient(client.id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialog per aggiungere cliente manualmente
    if (showAddDialog) {
        var addName by remember { mutableStateOf("") }
        var addSmsName by remember { mutableStateOf("") }
        var addPhone by remember { mutableStateOf("") }
        
        val addPhoneDuplicate = addPhone.isNotBlank() && clients.any { PhoneUtils.normalizePhone(it.phone) == PhoneUtils.normalizePhone(addPhone) }
        AlertDialog(
            onDismissRequest = { 
                showAddDialog = false
                addName = ""
                addSmsName = ""
                addPhone = ""
            },
            title = { Text("Nuovo Cliente") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = addName,
                        onValueChange = { addName = it },
                        label = { Text("Nome *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = addSmsName,
                        onValueChange = { addSmsName = it },
                        label = { Text("Nome per SMS *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        supportingText = {
                            Text(
                                text = "Nome breve da usare nei messaggi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    OutlinedTextField(
                        value = addPhone,
                        onValueChange = { addPhone = PhoneUtils.enforcePhoneLimit(it) },
                        label = { Text("Telefono *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = (!PhoneUtils.isValidPhone(addPhone) && addPhone.isNotBlank()) || addPhoneDuplicate,
                        supportingText = {
                            if (!PhoneUtils.isValidPhone(addPhone) && addPhone.isNotBlank()) {
                                Text(
                                    text = "Numero non valido (es. 3331234567 o +393331234567)",
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (addPhoneDuplicate) {
                                Text(
                                    text = "⚠ Numero già presente in rubrica",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (addName.isNotBlank() && addSmsName.isNotBlank() && PhoneUtils.isValidPhone(addPhone) && !addPhoneDuplicate) {
                            clientViewModel.addClient(
                                Client(
                                    name = addName,
                                    smsName = addSmsName,
                                    phone = addPhone
                                )
                            )
                            showAddDialog = false
                        }
                    },
                    enabled = addName.isNotBlank() && addSmsName.isNotBlank() && PhoneUtils.isValidPhone(addPhone) && !addPhoneDuplicate
                ) {
                    Text("Salva")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showAddDialog = false
                    addName = ""
                    addSmsName = ""
                    addPhone = ""
                }) {
                    Text("Annulla")
                }
            }
        )
    }
    
    // Dialog per modificare cliente
    if (showEditDialog) {
        val editClient = editingClient
        if (editClient != null) {
        val editPhoneDuplicate = newPhone.isNotBlank() && clients.any { it.id != editClient.id && PhoneUtils.normalizePhone(it.phone) == PhoneUtils.normalizePhone(newPhone) }
        AlertDialog(
            onDismissRequest = { 
                showEditDialog = false
                editingClient = null
                newName = ""
                newSmsName = ""
                newPhone = ""
            },
            title = { Text("Modifica Cliente") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nome *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newSmsName,
                        onValueChange = { newSmsName = it },
                        label = { Text("Nome per SMS *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        supportingText = {
                            Text(
                                text = "Nome breve da usare nei messaggi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = PhoneUtils.enforcePhoneLimit(it) },
                        label = { Text("Telefono *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = (!PhoneUtils.isValidPhone(newPhone) && newPhone.isNotBlank()) || editPhoneDuplicate,
                        supportingText = {
                            if (!PhoneUtils.isValidPhone(newPhone) && newPhone.isNotBlank()) {
                                Text(
                                    text = "Numero non valido (es. 3331234567 o +393331234567)",
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (editPhoneDuplicate) {
                                Text(
                                    text = "⚠ Numero già presente in rubrica",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank() && newSmsName.isNotBlank() && PhoneUtils.isValidPhone(newPhone) && !editPhoneDuplicate) {
                            val updatedClient = editClient.copy(
                                name = newName,
                                smsName = newSmsName,
                                phone = newPhone
                            )
                            clientViewModel.updateClient(updatedClient)
                            showEditDialog = false
                            editingClient = null
                        }
                    },
                    enabled = newName.isNotBlank() && newSmsName.isNotBlank() && PhoneUtils.isValidPhone(newPhone) && !editPhoneDuplicate
                ) {
                    Text("Aggiorna")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showEditDialog = false
                    editingClient = null
                    newName = ""
                    newSmsName = ""
                    newPhone = ""
                }) {
                    Text("Annulla")
                }
            }
        )
        }
    }
}

@Composable
fun ClientItem(
    client: Client,
    selectMode: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (selectMode) onSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = client.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "📞 ${client.phone}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (client.smsName != client.name) {
                    Text(
                        text = "📨 SMS: ${client.smsName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            if (!selectMode) {
                Row {
                    IconButton(
                        onClick = onEdit
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Modifica")
                    }
                    IconButton(
                        onClick = onDelete
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Elimina")
                    }
                }
            }
        }
    }
}
