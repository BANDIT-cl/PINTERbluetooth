package com.zplprinter.app.ui.home

import com.zplprinter.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zplprinter.app.ui.components.NavRow
import com.zplprinter.app.ui.components.ZplTopAppBar
import com.zplprinter.app.ui.printer.ConnectionState

/**
 * Pantalla principal: lista de navegación hacia las secciones de la app, al estilo
 * de la Home de com.print.label (tarjetas de ancho completo con ícono de acento).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    connectionState: ConnectionState,
    connectedDeviceLabel: String?,
    onOpenDesigner: () -> Unit,
    onOpenPrinter: () -> Unit,
    onOpenPrintSettings: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onOpenPdfImport: () -> Unit,
    onOpenSavedLabels: () -> Unit,
    onOpenPrintHistory: () -> Unit,
    onOpenQuickPrint: () -> Unit,
) {
    Scaffold(
        topBar = { ZplTopAppBar(title = stringResource(R.string.app_name)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            NavRow(
                title = stringResource(R.string.home_designer_title),
                subtitle = stringResource(R.string.home_designer_sub),
                icon = Icons.Filled.Edit,
                onClick = onOpenDesigner,
            )
            NavRow(
                title = stringResource(R.string.quick_print_title),
                subtitle = stringResource(R.string.home_quick_sub),
                icon = Icons.Filled.FlashOn,
                onClick = onOpenQuickPrint,
            )
            NavRow(
                title = stringResource(R.string.saved_labels_title),
                subtitle = stringResource(R.string.home_saved_sub),
                icon = Icons.Filled.Folder,
                onClick = onOpenSavedLabels,
            )
            NavRow(
                title = stringResource(R.string.printer_title),
                subtitle = connectionSubtitle(connectionState, connectedDeviceLabel),
                icon = Icons.Filled.Bluetooth,
                iconTint = if (connectionState == ConnectionState.CONNECTED) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                onClick = onOpenPrinter,
            )
            NavRow(
                title = stringResource(R.string.pdf_import_title),
                subtitle = stringResource(R.string.home_pdf_sub),
                icon = Icons.Filled.PictureAsPdf,
                onClick = onOpenPdfImport,
            )
            NavRow(
                title = stringResource(R.string.history_title),
                subtitle = stringResource(R.string.home_history_sub),
                icon = Icons.Filled.History,
                onClick = onOpenPrintHistory,
            )
            NavRow(
                title = stringResource(R.string.print_settings_title),
                subtitle = stringResource(R.string.home_settings_sub),
                icon = Icons.Filled.Settings,
                onClick = onOpenPrintSettings,
            )
            NavRow(
                title = stringResource(R.string.maintenance_title),
                subtitle = stringResource(R.string.home_maint_sub),
                icon = Icons.Filled.Build,
                onClick = onOpenMaintenance,
            )
        }
    }
}

@Composable
private fun connectionSubtitle(state: ConnectionState, deviceLabel: String?): String = when (state) {
    ConnectionState.CONNECTED -> stringResource(R.string.home_connected_to, deviceLabel ?: stringResource(R.string.home_printer_generic))
    ConnectionState.CONNECTING -> stringResource(R.string.connecting)
    ConnectionState.ERROR -> stringResource(R.string.connection_error)
    ConnectionState.DISCONNECTED -> stringResource(R.string.not_connected)
}
