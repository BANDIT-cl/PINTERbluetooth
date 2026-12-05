package com.zplprinter.app.ui.designer

import androidx.annotation.StringRes
import com.zplprinter.app.R
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.zplprinter.app.data.model.BarcodeSymbology
import com.zplprinter.app.data.model.Label
import com.zplprinter.app.data.model.LabelElement
import com.zplprinter.app.data.model.PrinterLanguage
import com.zplprinter.app.data.model.TextDataType
import com.zplprinter.app.image.MonoBitmap
import com.zplprinter.app.ui.components.ZplTopAppBar
import com.zplprinter.app.zpl.LabelCommandGenerator
import com.zplprinter.app.zpl.MediaType
import com.zplprinter.app.zpl.PrintSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignerScreen(
    initialLabelId: String?,
    initialWidthMm: Float,
    initialHeightMm: Float,
    initialDpi: Int,
    mediaType: MediaType,
    printSpeed: Int,
    darkness: Int,
    printerLanguage: PrinterLanguage,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onPrint: (command: String, description: String) -> Unit,
    viewModel: DesignerViewModel = viewModel(),
) {
    LaunchedEffect(Unit) {
        if (initialLabelId != null) {
            viewModel.loadLabel(initialLabelId)
        } else {
            viewModel.initializeSizeIfNeeded(initialWidthMm, initialHeightMm, initialDpi)
        }
    }

    val label by viewModel.label.collectAsState()
    val selectedId by viewModel.selectedElementId.collectAsState()
    val selectedElement = label.elements.firstOrNull { it.id == selectedId }
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val lastSaveOk by viewModel.lastSaveOk.collectAsState()
    var copies by rememberSaveable { mutableStateOf(1) }
    var showRenameDialog by rememberSaveable { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showDoodleDialog by rememberSaveable { mutableStateOf(false) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        pendingPhotoUri = uri
    }

    val context = LocalContext.current
    val scanPrompt = stringResource(R.string.scan_prompt)
    val defaultLabelName = stringResource(R.string.label_default_name)
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let { data -> viewModel.addScannedCode(data, result.formatName) }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scanLauncher.launch(buildScanOptions(scanPrompt))
    }
    fun startScan() {
        val hasCameraPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPermission) {
            scanLauncher.launch(buildScanOptions(scanPrompt))
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun printNow() {
        val settings = PrintSettings(copies = copies, printSpeed = printSpeed, darkness = darkness, mediaType = mediaType)
        onPrint(LabelCommandGenerator.generate(label, settings, printerLanguage), label.name.ifBlank { defaultLabelName })
    }

    Scaffold(
        topBar = {
            ZplTopAppBar(
                title = label.name.ifBlank { stringResource(R.string.label_default_name) },
                subtitle = "${label.widthMm.toInt()}x${label.heightMm.toInt()}(mm)",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.cd_rename_label))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.print_settings_title))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            EditActionsRow(
                canUndo = canUndo,
                canRedo = canRedo,
                selectedElement = selectedElement,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onDuplicate = { selectedId?.let(viewModel::duplicateElement) },
                onDelete = { selectedId?.let(viewModel::deleteElement) },
                onToggleLock = { selectedId?.let(viewModel::toggleLock) },
                onRotate = { selectedId?.let(viewModel::rotateElement) },
                onScaleUp = { selectedId?.let { viewModel.scaleElement(it, grow = true) } },
                onScaleDown = { selectedId?.let { viewModel.scaleElement(it, grow = false) } },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                LabelCanvas(
                    label = label,
                    selectedId = selectedId,
                    onSelect = viewModel::selectElement,
                    onMove = viewModel::moveElement,
                    onResize = viewModel::resizeElement,
                    onDragStart = viewModel::beginCanvasTransform,
                )
            }

            if (selectedElement != null) {
                PropertyPanel(element = selectedElement, viewModel = viewModel)
            }

            InsertionGrid(
                onAddText = viewModel::addText,
                onAddBarcode = viewModel::addBarcode,
                onAddQr = viewModel::addQr,
                onAddLine = viewModel::addLine,
                onAddShape = viewModel::addShape,
                onAddDate = viewModel::addDate,
                onAddImage = { pickPhotoLauncher.launch("image/*") },
                onAddDoodle = { showDoodleDialog = true },
                onAddScan = { startScan() },
            )

            CopiesRow(copies = copies, onCopiesChange = { copies = it.coerceIn(1, 99) })

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = viewModel::saveLabel,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.height(18.dp))
                    } else {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text(stringResource(R.string.action_save))
                    }
                }
                Button(onClick = { printNow() }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text(stringResource(R.string.action_print))
                }
            }

            lastSaveOk?.let { ok ->
                Text(
                    if (ok) stringResource(R.string.designer_saved) else stringResource(R.string.designer_save_failed),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    if (showRenameDialog) {
        RenameLabelDialog(
            currentName = label.name,
            onConfirm = { newName ->
                viewModel.updateName(newName)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false },
        )
    }

    pendingPhotoUri?.let { uri ->
        PhotoCropDialog(
            uri = uri,
            onConfirm = { bitmap ->
                viewModel.addImage(bitmap, label.dpi)
                pendingPhotoUri = null
            },
            onCancel = { pendingPhotoUri = null },
        )
    }

    if (showDoodleDialog) {
        DoodleDialog(
            onConfirm = { bitmap ->
                viewModel.addImage(bitmap, label.dpi)
                showDoodleDialog = false
            },
            onCancel = { showDoodleDialog = false },
        )
    }
}

@Composable
private fun RenameLabelDialog(currentName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(currentName) }
    val defaultName = stringResource(R.string.label_default_name)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.label_name_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.ifBlank { defaultName }) }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/**
 * Fila de 8 acciones rápidas sobre el elemento seleccionado (ícono + etiqueta, scroll
 * horizontal), al estilo de la barra de edición de com.print.label: deshacer/rehacer,
 * copiar, borrar, bloquear, rotar, ampliar, reducir.
 */
@Composable
private fun EditActionsRow(
    canUndo: Boolean,
    canRedo: Boolean,
    selectedElement: LabelElement?,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggleLock: () -> Unit,
    onRotate: () -> Unit,
    onScaleUp: () -> Unit,
    onScaleDown: () -> Unit,
) {
    val hasSelection = selectedElement != null
    val locked = selectedElement?.locked == true

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditActionButton(Icons.Filled.Undo, stringResource(R.string.edit_undo), enabled = canUndo, onClick = onUndo)
        EditActionButton(Icons.Filled.Redo, stringResource(R.string.edit_redo), enabled = canRedo, onClick = onRedo)
        EditActionButton(Icons.Filled.ContentCopy, stringResource(R.string.edit_copy), enabled = hasSelection, onClick = onDuplicate)
        EditActionButton(Icons.Filled.Delete, stringResource(R.string.action_delete), enabled = hasSelection, onClick = onDelete)
        EditActionButton(
            icon = if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
            label = if (locked) stringResource(R.string.edit_unlock) else stringResource(R.string.edit_lock),
            enabled = hasSelection,
            onClick = onToggleLock,
        )
        EditActionButton(Icons.Filled.RotateRight, stringResource(R.string.edit_rotate), enabled = hasSelection && !locked, onClick = onRotate)
        EditActionButton(Icons.Filled.ZoomIn, stringResource(R.string.edit_zoom_in), enabled = hasSelection && !locked, onClick = onScaleUp)
        EditActionButton(Icons.Filled.ZoomOut, stringResource(R.string.edit_zoom_out), enabled = hasSelection && !locked, onClick = onScaleDown)
    }
}

@Composable
private fun EditActionButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

/**
 * Grilla de 10 herramientas de inserción (2 filas x 5), al estilo de com.print.label.
 * "Material" (biblioteca de íconos/clipart) todavía no está implementada y se muestra atenuada.
 */
@Composable
private fun InsertionGrid(
    onAddText: () -> Unit,
    onAddBarcode: () -> Unit,
    onAddQr: () -> Unit,
    onAddLine: () -> Unit,
    onAddShape: () -> Unit,
    onAddDate: () -> Unit,
    onAddImage: () -> Unit,
    onAddDoodle: () -> Unit,
    onAddScan: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            InsertionTool(Icons.Filled.TextFields, stringResource(R.string.default_text), enabled = true, onClick = onAddText)
            InsertionTool(Icons.Filled.ViewWeek, "1D", enabled = true, onClick = onAddBarcode)
            InsertionTool(Icons.Filled.QrCode, "2D", enabled = true, onClick = onAddQr)
            InsertionTool(Icons.Filled.HorizontalRule, stringResource(R.string.tool_line), enabled = true, onClick = onAddLine)
            InsertionTool(Icons.Filled.CropSquare, stringResource(R.string.tool_shape), enabled = true, onClick = onAddShape)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            InsertionTool(Icons.Filled.CalendarToday, stringResource(R.string.tool_date), enabled = true, onClick = onAddDate)
            InsertionTool(Icons.Filled.Collections, stringResource(R.string.tool_material), enabled = false, onClick = {})
            InsertionTool(Icons.Filled.Image, stringResource(R.string.tool_image), enabled = true, onClick = onAddImage)
            InsertionTool(Icons.Filled.Brush, stringResource(R.string.tool_doodle), enabled = true, onClick = onAddDoodle)
            InsertionTool(Icons.Filled.CameraAlt, stringResource(R.string.tool_scan), enabled = true, onClick = onAddScan)
        }
    }
}

/** Formatos de 1D y 2D habituales en etiquetas de despacho; ZXing decide solo cuál matchea el código. */
private fun buildScanOptions(prompt: String): ScanOptions = ScanOptions().apply {
    setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
    setPrompt(prompt)
    setBeepEnabled(true)
    setOrientationLocked(true)
}

@Composable
private fun InsertionTool(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val tint = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }
    Column(
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
private fun CopiesRow(copies: Int, onCopiesChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.copies_label), modifier = Modifier.padding(top = 12.dp))
        IconButton(onClick = { onCopiesChange(copies - 1) }) {
            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.cd_fewer_copies))
        }
        Text(copies.toString(), modifier = Modifier.padding(top = 12.dp))
        IconButton(onClick = { onCopiesChange(copies + 1) }) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_more_copies))
        }
    }
}

@Composable
private fun LabelCanvas(
    label: Label,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onMove: (String, Float, Float) -> Unit,
    onResize: (String, Float, Float) -> Unit,
    onDragStart: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val scalePxPerMm = maxWidthPx / label.widthMm
        val canvasHeightDp = with(density) { (scalePxPerMm * label.heightMm).toDp() }

        Box(
            modifier = Modifier
                .width(maxWidth)
                .height(canvasHeightDp)
                .background(Color.White)
                .border(1.dp, Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onSelect(null) })
                }
        ) {
            label.elements.forEach { element ->
                ElementView(
                    element = element,
                    scalePxPerMm = scalePxPerMm,
                    isSelected = element.id == selectedId,
                    onSelect = { onSelect(element.id) },
                    onMove = { dxMm, dyMm -> onMove(element.id, dxMm, dyMm) },
                    onResize = { dWidthMm, dHeightMm -> onResize(element.id, dWidthMm, dHeightMm) },
                    onDragStart = onDragStart,
                )
            }
        }
    }
}

/** Tamaño visual aproximado (mm) de un elemento, usado para dibujar su caja y ubicar el handle de resize. */
private fun elementSizeMm(element: LabelElement): Pair<Float, Float> = when (element) {
    is LabelElement.TextElement -> {
        // El contador y la fecha no imprimen element.text (ese campo puede estar vacío, como en
        // una Fecha recién agregada): el tamaño del cuadro tiene que salir del texto que se ve
        // de verdad (resolvedText), o un texto largo queda recortado dentro de un cuadro minúsculo.
        val visibleLength = element.resolvedText(0).length.coerceAtLeast(1)
        (element.fontWidthMm * visibleLength * 0.6f) to element.fontHeightMm
    }
    is LabelElement.BarcodeElement ->
        (element.data.length.coerceAtLeast(4) * element.moduleWidthDots) to element.heightMm
    is LabelElement.QrElement ->
        (element.magnification * 5f) to (element.magnification * 5f)
    is LabelElement.ShapeElement ->
        element.widthMm to element.heightMm.coerceAtLeast(element.thicknessMm).coerceAtLeast(1f)
    is LabelElement.ImageElement -> element.widthMm to element.heightMm
}

@Composable
private fun ElementView(
    element: LabelElement,
    scalePxPerMm: Float,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onDragStart: () -> Unit,
) {
    val density = LocalDensity.current
    val xDp = with(density) { (element.xMm * scalePxPerMm).toDp() }
    val yDp = with(density) { (element.yMm * scalePxPerMm).toDp() }
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent

    val (widthMm, heightMm) = elementSizeMm(element)
    val widthDp = with(density) { (widthMm * scalePxPerMm).toDp() }
    val heightDp = with(density) { (heightMm * scalePxPerMm).toDp() }.coerceAtLeast(4.dp)

    Box(
        modifier = Modifier
            .offset(xDp, yDp)
            .size(widthDp, heightDp)
            // El botón "Rotar" solo cambiaba rotationDeg en el modelo (usado al generar el ZPL);
            // el lienzo nunca lo dibujaba rotado, así que tocar el botón no mostraba ningún cambio.
            .rotate(element.rotationDeg)
            .border(2.dp, borderColor)
            .pointerInput(element.id, element.locked) {
                detectDragGestures(onDragStart = { onSelect(); if (!element.locked) onDragStart() }) { change, dragAmount ->
                    change.consume()
                    if (!element.locked) onMove(dragAmount.x / scalePxPerMm, dragAmount.y / scalePxPerMm)
                }
            }
    ) {
        when (element) {
            is LabelElement.TextElement -> {
                val fontSizeSp = with(density) { (element.fontHeightMm * scalePxPerMm).toDp().toSp() }
                val preview = if (element.dataType == TextDataType.STATIC) element.text else element.resolvedText(0)
                Text(preview, fontSize = fontSizeSp, maxLines = 1)
            }
            is LabelElement.BarcodeElement -> {
                Text(
                    "|||| ${element.data}",
                    modifier = Modifier.fillMaxSize().background(Color.LightGray).padding(4.dp),
                    maxLines = 1,
                )
            }
            is LabelElement.QrElement -> {
                Text(
                    "QR: ${element.data}",
                    modifier = Modifier.fillMaxSize().background(Color.LightGray).padding(4.dp),
                    maxLines = 2,
                )
            }
            is LabelElement.ShapeElement -> {
                // ^GB/BOX dibujan solo el borde (grosor = thicknessMm), no un relleno; si acá se
                // pintara un bloque sólido no se parecería a lo que realmente sale impreso.
                val borderDp = with(density) { (element.thicknessMm * scalePxPerMm).toDp() }.coerceAtLeast(1.dp)
                Box(modifier = Modifier.fillMaxSize().border(borderDp, Color.Black))
            }
            is LabelElement.ImageElement -> {
                val imageBitmap = remember(element.id, element.sourcePackedMonoBase64) {
                    MonoBitmap.unpack(
                        MonoBitmap.fromBase64(element.sourcePackedMonoBase64),
                        element.sourceWidthDots,
                        element.sourceHeightDots,
                    ).asImageBitmap()
                }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                )
            }
        }

        if (element.locked) {
            Box(modifier = Modifier.align(Alignment.TopStart).size(16.dp).background(MaterialTheme.colorScheme.error)) {
                Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.cd_locked), tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }

        if (isSelected && !element.locked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.primary)
                    .pointerInput(element.id) {
                        detectDragGestures(onDragStart = { onDragStart() }) { change, dragAmount ->
                            change.consume()
                            onResize(dragAmount.x / scalePxPerMm, dragAmount.y / scalePxPerMm)
                        }
                    }
            )
        }
    }
}

/** Pestañas del panel de propiedades, al estilo Contenido/Estilo/Alinear de apps de etiquetado comerciales. */
private enum class PropertyTab(@StringRes val label: Int) { CONTENT(R.string.tab_content), STYLE(R.string.tab_style), ALIGN(R.string.tab_align) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PropertyPanel(element: LabelElement, viewModel: DesignerViewModel) {
    var selectedTab by rememberSaveable(element.id) { mutableStateOf(PropertyTab.CONTENT) }

    Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TabRow(selectedTabIndex = selectedTab.ordinal) {
                PropertyTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(stringResource(tab.label)) },
                    )
                }
            }

            when (selectedTab) {
                PropertyTab.CONTENT -> ContentTab(element, viewModel)
                PropertyTab.STYLE -> StyleTab(element, viewModel)
                PropertyTab.ALIGN -> AlignTab(element, viewModel)
            }
        }
    }
}

@Composable
private fun ContentTab(element: LabelElement, viewModel: DesignerViewModel) {
    when (element) {
        is LabelElement.TextElement -> TextContentTab(element, viewModel)
        is LabelElement.BarcodeElement -> OutlinedTextField(
            value = element.data,
            onValueChange = { viewModel.updateBarcodeData(element.id, it) },
            label = { Text(stringResource(R.string.barcode_data)) },
            modifier = Modifier.fillMaxWidth(),
        )
        is LabelElement.QrElement -> OutlinedTextField(
            value = element.data,
            onValueChange = { viewModel.updateQrData(element.id, it) },
            label = { Text(stringResource(R.string.qr_content)) },
            modifier = Modifier.fillMaxWidth(),
        )
        is LabelElement.ShapeElement -> {
            var widthText by rememberSaveable(element.id) { mutableStateOf(element.widthMm.toInt().toString()) }
            OutlinedTextField(
                value = widthText,
                onValueChange = { text ->
                    widthText = text.filter(Char::isDigit)
                    widthText.toFloatOrNull()?.let { viewModel.updateLineWidth(element.id, it) }
                },
                label = { Text(stringResource(R.string.width_mm)) },
                modifier = Modifier.fillMaxWidth(),
            )
            // "Línea" siempre tiene alto 0 (no se expone); "Forma" sí lo necesita, si no queda
            // pegada para siempre al alto con el que se creó (20mm), sin forma de cambiarlo.
            if (element.heightMm > 0f) {
                Spacer(Modifier.height(8.dp))
                var heightText by rememberSaveable(element.id) { mutableStateOf(element.heightMm.toInt().toString()) }
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { text ->
                        heightText = text.filter(Char::isDigit)
                        heightText.toFloatOrNull()?.let { viewModel.updateShapeHeight(element.id, it) }
                    },
                    label = { Text(stringResource(R.string.height_mm)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        is LabelElement.ImageElement -> Text(
            stringResource(R.string.designer_resize_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TextContentTab(element: LabelElement.TextElement, viewModel: DesignerViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.data_type), style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegmentedOption(
                label = stringResource(R.string.default_text),
                selected = element.dataType == TextDataType.STATIC,
                onClick = { viewModel.updateTextDataType(element.id, TextDataType.STATIC) },
                modifier = Modifier.weight(1f),
            )
            SegmentedOption(
                label = stringResource(R.string.counter),
                selected = element.dataType == TextDataType.COUNTER,
                onClick = { viewModel.updateTextDataType(element.id, TextDataType.COUNTER) },
                modifier = Modifier.weight(1f),
            )
            SegmentedOption(
                label = stringResource(R.string.tool_date),
                selected = element.dataType == TextDataType.DATE,
                onClick = { viewModel.updateTextDataType(element.id, TextDataType.DATE) },
                modifier = Modifier.weight(1f),
            )
        }

        when (element.dataType) {
            TextDataType.STATIC -> OutlinedTextField(
                value = element.text,
                onValueChange = { viewModel.updateText(element.id, it) },
                label = { Text(stringResource(R.string.default_text)) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextDataType.COUNTER -> CounterFields(element, viewModel)
            TextDataType.DATE -> Text(
                stringResource(R.string.designer_date_hint, element.resolvedText(0)),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * Campos del contador autoincremental: cada copia impresa sustituye este texto por
 * `inicio + copia*incremento`, rellenado a `dígitos` posiciones. Requiere imprimir N
 * bloques ZPL separados (ver [com.zplprinter.app.zpl.ZplGenerator.generate]), no una
 * sola etiqueta repetida con `^PQ`.
 */
@Composable
private fun CounterFields(element: LabelElement.TextElement, viewModel: DesignerViewModel) {
    var startText by rememberSaveable(element.id) { mutableStateOf(element.counterStart.toString()) }
    var stepText by rememberSaveable(element.id) { mutableStateOf(element.counterStep.toString()) }
    var digitsText by rememberSaveable(element.id) { mutableStateOf(element.counterDigits.toString()) }

    fun commit(start: String = startText, step: String = stepText, digits: String = digitsText) {
        viewModel.updateCounterConfig(
            element.id,
            start = start.toIntOrNull() ?: element.counterStart,
            step = step.toIntOrNull() ?: element.counterStep,
            digits = digits.toIntOrNull() ?: element.counterDigits,
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = startText,
            onValueChange = { startText = it.filter { c -> c.isDigit() }; commit(start = startText) },
            label = { Text(stringResource(R.string.counter_start)) },
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = stepText,
            onValueChange = { stepText = it.filter { c -> c.isDigit() }; commit(step = stepText) },
            label = { Text(stringResource(R.string.counter_step)) },
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = digitsText,
            onValueChange = { digitsText = it.filter(Char::isDigit); commit(digits = digitsText) },
            label = { Text(stringResource(R.string.counter_digits)) },
            modifier = Modifier.weight(1f),
        )
    }
    Text(
        stringResource(R.string.designer_counter_preview, element.resolvedText(0), element.resolvedText(1), element.resolvedText(2)),
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun StyleTab(element: LabelElement, viewModel: DesignerViewModel) {
    when (element) {
        is LabelElement.TextElement -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.font_height, element.fontHeightMm.toInt()))
            Slider(
                value = element.fontHeightMm,
                onValueChange = { viewModel.updateFontSize(element.id, it, element.fontWidthMm) },
                valueRange = 2f..50f,
            )
            Text(stringResource(R.string.font_width, element.fontWidthMm.toInt()))
            Slider(
                value = element.fontWidthMm,
                onValueChange = { viewModel.updateFontSize(element.id, element.fontHeightMm, it) },
                valueRange = 2f..50f,
            )
        }
        is LabelElement.BarcodeElement -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BarcodeSymbologyDropdown(
                selected = element.symbology,
                onSelected = { viewModel.updateBarcodeSymbology(element.id, it) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.show_human_readable))
                Switch(
                    checked = element.humanReadable,
                    onCheckedChange = { viewModel.updateBarcodeHumanReadable(element.id, it) },
                )
            }
        }
        is LabelElement.QrElement -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.magnification, element.magnification.toInt()))
            Slider(
                value = element.magnification,
                onValueChange = { viewModel.updateQrMagnification(element.id, it) },
                valueRange = 1f..10f,
            )
        }
        is LabelElement.ShapeElement -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.thickness, "%.1f".format(element.thicknessMm)))
            Slider(
                value = element.thicknessMm,
                onValueChange = { viewModel.updateLineThickness(element.id, it) },
                valueRange = 0.2f..5f,
            )
        }
        is LabelElement.ImageElement -> Text(
            "${element.widthMm.toInt()} x ${element.heightMm.toInt()} mm",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AlignTab(element: LabelElement, viewModel: DesignerViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { viewModel.rotateElement(element.id) },
            enabled = !element.locked,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.RotateRight, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
            Text(stringResource(R.string.rotate_90, element.rotationDeg.toInt()))
        }
        if (element.locked) {
            Text(
                stringResource(R.string.locked_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SegmentedOption(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(label) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarcodeSymbologyDropdown(selected: BarcodeSymbology, onSelected: (BarcodeSymbology) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.barcode_type)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            BarcodeSymbology.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.displayName) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
