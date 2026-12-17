package com.gymtrack.app.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.*
import com.gymtrack.app.ui.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

private fun Float?.s() = this?.let { fmtWeight(it) } ?: ""
private fun String.f() = replace(',', '.').toFloatOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressEditScreen(vm: AppViewModel, data: AppData, entryId: String?, onDone: () -> Unit) {
    val existing = remember(entryId) { vm.progressEntry(entryId) }
    val last = data.progress.maxByOrNull { it.date }
    var date by remember { mutableStateOf(existing?.localDate() ?: LocalDate.now()) }
    val photos = remember { mutableStateMapOf<String, String>().apply { existing?.photos?.let(::putAll) } }
    val added = remember { mutableSetOf<String>() }
    var weight by remember { mutableStateOf((existing?.weight ?: data.profile.currentWeight).s()) }
    var waist by remember { mutableStateOf(existing?.waist.s()) }
    var hip by remember { mutableStateOf(existing?.hip.s()) }
    var chest by remember { mutableStateOf(existing?.chest.s()) }
    var arm by remember { mutableStateOf(existing?.arm.s()) }
    var thigh by remember { mutableStateOf(existing?.thigh.s()) }
    var fat by remember { mutableStateOf(existing?.bodyFat.s()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var datePicker by remember { mutableStateOf(false) }
    var pendingPose by remember { mutableStateOf<String?>(null) }
    var sourceFor by remember { mutableStateOf<String?>(null) }
    var cameraFile by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun importInto(pose: String, uri: Uri, cleanup: File? = null) {
        busy = pose
        scope.launch {
            val name = withContext(Dispatchers.IO) { vm.photos.import(uri).also { cleanup?.delete() } }
            if (name != null) {
                photos[pose]?.let { old -> if (old in added) { vm.photos.delete(old); added -= old } }
                photos[pose] = name; added += name
            }
            busy = null
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val pose = pendingPose
        if (uri != null && pose != null) importInto(pose, uri)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val pose = pendingPose
        val f = cameraFile
        if (ok && pose != null && f != null) importInto(pose, Uri.fromFile(f), cleanup = f) else f?.delete()
    }

    fun cancel() {
        added.forEach(vm.photos::delete)
        onDone()
    }

    fun save() {
        val e = ProgressEntry(
            id = existing?.id ?: UUID.randomUUID().toString(), date = date.toString(), photos = photos.toMap(),
            weight = weight.f(), waist = waist.f(), hip = hip.f(), chest = chest.f(), arm = arm.f(), thigh = thigh.f(),
            bodyFat = fat.f(), notes = notes.trim(),
        )
        vm.saveProgress(e)
        onDone()
    }

    BackHandler { cancel() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Novo registro" else "Editar registro") },
                navigationIcon = { IconButton(onClick = ::cancel) { Icon(Icons.Filled.Close, "Cancelar") } },
                actions = { TextButton(onClick = ::save, enabled = busy == null) { Text("Salvar") } },
            )
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedCard(onClick = { datePicker = true }, shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Data", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(date.format(DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", PtBr)).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium)
                    }
                    Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
                }
            }

            SectionTitle("Fotos")
            Text("Dica: use o mesmo local, luz e distância em todas as fotos. Elas ficam salvas só neste aparelho.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                POSES.forEach { pose ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().aspectRatio(0.75f).clip(RoundedCornerShape(18.dp))) {
                            Surface(onClick = { sourceFor = pose }, modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                if (photos[pose] != null) ProgressPhoto(vm, photos[pose], Modifier.fillMaxSize())
                                else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Icon(Icons.Filled.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Adicionar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (busy == pose) CircularProgressIndicator(Modifier.align(Alignment.Center))
                            if (photos[pose] != null) {
                                IconButton(
                                    onClick = {
                                        photos.remove(pose)?.let { if (it in added) { vm.photos.delete(it); added -= it } }
                                    },
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(30.dp),
                                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.55f), contentColor = Color.White),
                                ) { Icon(Icons.Filled.Close, "Remover foto", Modifier.size(16.dp)) }
                            }
                        }
                        Text(pose, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            SectionTitle("Medidas")
            last?.takeIf { it.id != existing?.id }?.let {
                Text("Último registro: ${it.localDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            @Composable
            fun field(label: String, unit: String, v: String, prev: Float?, set: (String) -> Unit, m: Modifier) =
                OutlinedTextField(v, set, label = { Text(label) }, suffix = { Text(unit) }, singleLine = true, modifier = m,
                    placeholder = prev?.let { { Text(fmtWeight(it)) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            val prevE = last?.takeIf { it.id != existing?.id }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                field("Peso", "kg", weight, prevE?.weight, { weight = it }, Modifier.weight(1f))
                field("% gordura", "%", fat, prevE?.bodyFat, { fat = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                field("Cintura", "cm", waist, prevE?.waist, { waist = it }, Modifier.weight(1f))
                field("Quadril", "cm", hip, prevE?.hip, { hip = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                field("Peito", "cm", chest, prevE?.chest, { chest = it }, Modifier.weight(1f))
                field("Braço", "cm", arm, prevE?.arm, { arm = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                field("Coxa", "cm", thigh, prevE?.thigh, { thigh = it }, Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }
            OutlinedTextField(notes, { notes = it }, label = { Text("Observações") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Button(onClick = ::save, enabled = busy == null, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Filled.Save, null); Spacer(Modifier.width(8.dp)); Text("Salvar registro")
            }
        }
    }

    sourceFor?.let { pose ->
        AlertDialog(
            onDismissRequest = { sourceFor = null },
            title = { Text("Foto — $pose") },
            text = {
                Column {
                    TextButton(onClick = {
                        pendingPose = pose; sourceFor = null
                        val (f, uri) = vm.photos.newCameraTarget()
                        cameraFile = f
                        runCatching { camera.launch(uri) }.onFailure { f.delete() }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.PhotoCamera, null); Spacer(Modifier.width(10.dp)); Text("Tirar foto", Modifier.weight(1f))
                    }
                    TextButton(onClick = {
                        pendingPose = pose; sourceFor = null
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.PhotoLibrary, null); Spacer(Modifier.width(10.dp)); Text("Escolher da galeria", Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { sourceFor = null }) { Text("Cancelar") } },
        )
    }

    if (datePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    utcTimeMillis <= LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            },
        )
        DatePickerDialog(
            onDismissRequest = { datePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    datePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { datePicker = false }) { Text("Cancelar") } },
        ) { DatePicker(state) }
    }
}
