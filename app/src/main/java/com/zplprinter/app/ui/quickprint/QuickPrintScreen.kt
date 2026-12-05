package com.zplprinter.app.ui.quickprint

import androidx.annotation.StringRes
import com.zplprinter.app.R
import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image as ImageIcon
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.zplprinter.app.data.model.PrinterLanguage
import com.zplprinter.app.image.MonoBitmap
import com.zplprinter.app.ui.components.ZplTopAppBar
import com.zplprinter.app.ui.designer.PhotoCropDialog
import com.zplprinter.app.zpl.LabelCommandGenerator
import com.zplprinter.app.zpl.PrintSettings
import com.zplprinter.app.zpl.ZplConstants

private enum class QuickPrintTab(@StringRes val label: Int, val icon: ImageVector) {
    TEXT(R.string.default_text, Icons.Filled.TextFields),
    IMAGE(R.string.tool_image, Icons.Filled.ImageIcon),
    QR(R.string.tab_qr, Icons.Filled.QrCode),
}

/**
 * Atajos de impresión directa (como los de PrinterL): texto, imagen o QR, listos para imprimir
 * al tamaño del papel cargado sin pasar por el diseñador completo de etiquetas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPrintScreen(
    widthMm: Float,
    heightMm: Float,
    dpi: Int,
    printSettings: PrintSettings,
    printerLanguage: PrinterLanguage,
    isPrinting: Boolean,
    lastPrintOk: Boolean?,
    printerErrorMessage: String?,
    onBack: () -> Unit,
    onPrint: (command: String, description: String) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(QuickPrintTab.TEXT) }
    var selectedWidthMm by rememberSaveable { mutableFloatStateOf(widthMm) }
    var selectedHeightMm by rememberSaveable { mutableFloatStateOf(heightMm) }

    Scaffold(
        topBar = { ZplTopAppBar(title = stringResource(R.string.quick_print_title), onBack = onBack) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp, 16.dp, 16.dp, 0.dp)) {
                QuickPrintSizePicker(
                    widthMm = selectedWidthMm,
                    heightMm = selectedHeightMm,
                    onSizeSelected = { w, h -> selectedWidthMm = w; selectedHeightMm = h },
                )
            }

            TabRow(selectedTabIndex = selectedTab.ordinal) {
                QuickPrintTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(stringResource(tab.label)) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                    )
                }
            }

            when (selectedTab) {
                QuickPrintTab.TEXT -> TextQuickPrintTab(selectedWidthMm, selectedHeightMm, dpi, printSettings, printerLanguage, isPrinting, lastPrintOk, printerErrorMessage, onPrint)
                QuickPrintTab.IMAGE -> ImageQuickPrintTab(selectedWidthMm, selectedHeightMm, dpi, printSettings, printerLanguage, isPrinting, lastPrintOk, printerErrorMessage, onPrint)
                QuickPrintTab.QR -> QrQuickPrintTab(selectedWidthMm, selectedHeightMm, dpi, printSettings, printerLanguage, isPrinting, lastPrintOk, printerErrorMessage, onPrint)
            }
        }
    }
}


/** Selector de tamaño de etiqueta propio de Impresión rápida: parte del tamaño de papel configurado pero permite cambiarlo solo para esta impresión. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickPrintSizePicker(
    widthMm: Float,
    heightMm: Float,
    onSizeSelected: (Float, Float) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val matchingPreset = remember(widthMm, heightMm) {
        ZplConstants.PRESETS.firstOrNull { it.widthMm == widthMm && it.heightMm == heightMm }
    }
    var isManual by rememberSaveable { mutableStateOf(matchingPreset == null) }
    var manualWidthText by rememberSaveable { mutableStateOf(widthMm.toInt().toString()) }
    var manualHeightText by rememberSaveable { mutableStateOf(heightMm.toInt().toString()) }

    val currentLabel = matchingPreset?.label
        ?: if (isManual) stringResource(R.string.size_custom) else "${widthMm.toInt()} x ${heightMm.toInt()} mm"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = currentLabel,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.qp_label_size)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                ZplConstants.PRESETS.forEach { preset ->
                    DropdownMenuItem(
                        text = { Text(preset.label) },
                        onClick = {
                            isManual = false
                            onSizeSelected(preset.widthMm, preset.heightMm)
                            expanded = false
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.size_custom)) },
                    onClick = {
                        isManual = true
                        expanded = false
                    }
                )
            }
        }

        if (isManual) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = manualWidthText,
                    onValueChange = { manualWidthText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.width_mm)) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = manualHeightText,
                    onValueChange = { manualHeightText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.height_mm)) },
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedButton(
                onClick = {
                    val width = manualWidthText.toFloatOrNull()
                    val height = manualHeightText.toFloatOrNull()
                    if (width != null && width > 0 && height != null && height > 0) {
                        onSizeSelected(width, height)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.action_apply_size))
            }
        }
    }
}

@Composable
private fun TextQuickPrintTab(
    widthMm: Float,
    heightMm: Float,
    dpi: Int,
    printSettings: PrintSettings,
    printerLanguage: PrinterLanguage,
    isPrinting: Boolean,
    lastPrintOk: Boolean?,
    printerErrorMessage: String?,
    onPrint: (String, String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var fontHeightMm by rememberSaveable { mutableFloatStateOf(8f) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.qp_text_hint, widthMm.toInt(), heightMm.toInt()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.default_text)) },
            minLines = 4,
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
        )
        Text(stringResource(R.string.qp_font_size, fontHeightMm.toInt()))
        Slider(value = fontHeightMm, onValueChange = { fontHeightMm = it }, valueRange = 3f..30f)

        Text(stringResource(R.string.label_preview), style = MaterialTheme.typography.labelMedium)
        LabelPreviewBox(widthMm = widthMm, heightMm = heightMm) {
            val fontSizeSp = with(LocalDensity.current) {
                (maxHeight * (fontHeightMm / heightMm).coerceIn(0.05f, 1f)).toSp()
            }
            Text(
                text = text.ifBlank { stringResource(R.string.default_text) },
                color = Color.Black,
                fontSize = fontSizeSp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(4.dp),
            )
        }

        val defaultText = stringResource(R.string.default_text)
        Button(
            onClick = {
                val command = LabelCommandGenerator.buildTextLabel(text, widthMm, heightMm, dpi, fontHeightMm, printSettings, printerLanguage)
                onPrint(command, text.take(40).ifBlank { defaultText })
            },
            enabled = !isPrinting && text.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (isPrinting) stringResource(R.string.printing) else stringResource(R.string.action_print)) }

        PrintResultText(lastPrintOk, printerErrorMessage)
    }
}

@Composable
private fun ImageQuickPrintTab(
    widthMm: Float,
    heightMm: Float,
    dpi: Int,
    printSettings: PrintSettings,
    printerLanguage: PrinterLanguage,
    isPrinting: Boolean,
    lastPrintOk: Boolean?,
    printerErrorMessage: String?,
    onPrint: (String, String) -> Unit,
) {
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var croppedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageScale by rememberSaveable { mutableFloatStateOf(1f) }

    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        pendingUri = uri
    }

    val targetWidthDots = remember(widthMm, dpi) { ZplConstants.mmToDots(widthMm, dpi) }
    val targetHeightDots = remember(heightMm, dpi) { ZplConstants.mmToDots(heightMm, dpi) }
    val preview = remember(croppedBitmap, imageScale, targetWidthDots, targetHeightDots) {
        croppedBitmap?.let { MonoBitmap.fitOnWhiteCanvas(it, targetWidthDots, targetHeightDots, imageScale) }
    }
    val pendingZpl = remember(preview, printSettings, printerLanguage) {
        preview?.let { LabelCommandGenerator.buildImageLabel(targetWidthDots, targetHeightDots, MonoBitmap.pack(it), printSettings, printerLanguage) }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.qp_image_hint, widthMm.toInt(), heightMm.toInt()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { pickLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.qp_pick_photo))
        }

        if (croppedBitmap != null) {
            Text(stringResource(R.string.qp_image_size, (imageScale * 100).toInt()))
            Slider(value = imageScale, onValueChange = { imageScale = it }, valueRange = 0.2f..1f)
        }

        preview?.let { bitmap ->
            Text(stringResource(R.string.label_preview), style = MaterialTheme.typography.labelMedium)
            LabelPreviewBox(widthMm = widthMm, heightMm = heightMm) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_preview),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        val imageDescription = stringResource(R.string.tool_image)
        Button(
            onClick = { pendingZpl?.let { onPrint(it, imageDescription) } },
            enabled = !isPrinting && pendingZpl != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (isPrinting) stringResource(R.string.printing) else stringResource(R.string.action_print)) }

        PrintResultText(lastPrintOk, printerErrorMessage)
    }

    pendingUri?.let { uri ->
        PhotoCropDialog(
            uri = uri,
            onConfirm = { cropped ->
                croppedBitmap = cropped
                pendingUri = null
            },
            onCancel = { pendingUri = null },
        )
    }
}

@Composable
private fun QrQuickPrintTab(
    widthMm: Float,
    heightMm: Float,
    dpi: Int,
    printSettings: PrintSettings,
    printerLanguage: PrinterLanguage,
    isPrinting: Boolean,
    lastPrintOk: Boolean?,
    printerErrorMessage: String?,
    onPrint: (String, String) -> Unit,
) {
    var data by rememberSaveable { mutableStateOf("") }
    var qrScale by rememberSaveable { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.qp_qr_hint, widthMm.toInt(), heightMm.toInt()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = data,
            onValueChange = { data = it },
            label = { Text(stringResource(R.string.qr_content)) },
            modifier = Modifier.fillMaxWidth(),
        )

        Text(stringResource(R.string.qp_qr_size, (qrScale * 100).toInt()))
        Slider(value = qrScale, onValueChange = { qrScale = it }, valueRange = 0.2f..1f)

        Text(stringResource(R.string.label_preview), style = MaterialTheme.typography.labelMedium)
        LabelPreviewBox(widthMm = widthMm, heightMm = heightMm) {
            if (data.isNotBlank()) {
                val qrPreview = remember(data) { runCatching { generateQrPreview(data) }.getOrNull() }
                qrPreview?.let { bitmap ->
                    val qrSize = minOf(maxWidth, maxHeight) * 0.7f * qrScale
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_qr_preview),
                        modifier = Modifier.size(qrSize),
                    )
                }
            }
        }

        Button(
            onClick = {
                val command = LabelCommandGenerator.buildQrLabel(data, widthMm, heightMm, dpi, printSettings, printerLanguage, qrScale)
                onPrint(command, data.take(40).ifBlank { "QR" })
            },
            enabled = !isPrinting && data.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (isPrinting) stringResource(R.string.printing) else stringResource(R.string.action_print)) }

        PrintResultText(lastPrintOk, printerErrorMessage)
    }
}

/** Simula el papel: rectángulo blanco con la proporción real de la etiqueta, para previsualizar antes de imprimir. */
@Composable
private fun LabelPreviewBox(
    widthMm: Float,
    heightMm: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(widthMm / heightMm)
            .clipToBounds()
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun PrintResultText(lastPrintOk: Boolean?, printerErrorMessage: String?) {
    lastPrintOk?.let { ok ->
        Text(
            if (ok) stringResource(R.string.print_sent) else (printerErrorMessage ?: stringResource(R.string.print_error)),
            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
    }
}

private fun generateQrPreview(data: String, sizePx: Int = 300): Bitmap {
    val matrix = QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, sizePx, sizePx)
    return BarcodeEncoder().createBitmap(matrix)
}
