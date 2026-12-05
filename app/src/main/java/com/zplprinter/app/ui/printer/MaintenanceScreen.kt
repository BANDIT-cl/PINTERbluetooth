package com.zplprinter.app.ui.printer

import com.zplprinter.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zplprinter.app.ui.components.ActionRow
import com.zplprinter.app.ui.components.ZplTopAppBar

/** Calibración de sensor y consulta de estado, como lista de acciones. Equivalente a parte de PagerSettingActivity. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceScreen(
    connected: Boolean,
    isCalibrating: Boolean,
    isQueryingStatus: Boolean,
    printerStatus: String?,
    errorMessage: String?,
    onBack: () -> Unit,
    onCalibrate: () -> Unit,
    onQueryStatus: () -> Unit,
) {
    Scaffold(
        topBar = { ZplTopAppBar(title = stringResource(R.string.maintenance_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            if (!connected) {
                Text(
                    stringResource(R.string.maint_connect_first),
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            ActionRow(
                title = if (isCalibrating) stringResource(R.string.maint_calibrating) else stringResource(R.string.maint_calibrate),
                subtitle = stringResource(R.string.maint_calibrate_sub),
                icon = Icons.Filled.Build,
                enabled = connected && !isCalibrating,
                onClick = onCalibrate,
            )

            ActionRow(
                title = if (isQueryingStatus) stringResource(R.string.maint_querying) else stringResource(R.string.maint_query),
                subtitle = "Host Status Return (~HS)",
                icon = Icons.Filled.Info,
                enabled = connected && !isQueryingStatus,
                onClick = onQueryStatus,
            )

            printerStatus?.let {
                Text(
                    stringResource(R.string.maint_response, it),
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            errorMessage?.let {
                Text(
                    stringResource(R.string.error_with_detail, it),
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
