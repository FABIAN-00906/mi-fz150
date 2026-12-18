package com.fabian.mifz150.ui.garage

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.fabian.mifz150.data.repository.BackupRepository
import com.fabian.mifz150.data.repository.InvalidBackupException
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.SectionCard
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BackupUiState(val working: Boolean = false, val message: String? = null)

class BackupViewModel(
    private val backup: BackupRepository,
    private val resolver: ContentResolver,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    fun suggestedName() = "MiFZ-copia-${LocalDate.now(clock)}.zip"

    fun export(uri: Uri) = run("Copia guardada. Guárdala en Drive o pásala al computador.") {
        requireNotNull(resolver.openOutputStream(uri)) { "No se pudo abrir el archivo" }.use { backup.export(it) }
    }

    fun restore(uri: Uri) = run("Listo, se restauró la copia.") {
        requireNotNull(resolver.openInputStream(uri)) { "No se pudo abrir el archivo" }.use { backup.restore(it) }
    }

    fun dismissMessage() {
        _state.value = _state.value.copy(message = null)
    }

    private fun run(success: String, block: suspend () -> Unit) {
        if (_state.value.working) return
        _state.value = BackupUiState(working = true)
        viewModelScope.launch {
            val message = try {
                block()
                success
            } catch (e: InvalidBackupException) {
                e.message
            } catch (e: Exception) {
                "Algo falló: ${e.message ?: e::class.simpleName}"
            }
            _state.value = BackupUiState(working = false, message = message)
        }
    }
}

@Composable
fun BackupSection() {
    val vm = appViewModel { c, _ -> BackupViewModel(c.backup, c.appContext.contentResolver, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()
    var pendingRestore by rememberSaveable { mutableStateOf<String?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let(vm::export)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingRestore = uri?.toString()
    }

    SectionCard("Copia de seguridad", icon = Icons.Rounded.Backup) {
        Text(
            "Todo (moto, historial, compras, papeles y fotos) en un archivo .zip. Sirve para pasarlo a otro celular.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ActionRow(Icons.Rounded.CloudUpload, "Exportar copia", enabled = !state.working) { exporter.launch(vm.suggestedName()) }
        ActionRow(Icons.Rounded.CloudDownload, "Restaurar una copia", enabled = !state.working) {
            importer.launch(arrayOf("application/zip", "application/octet-stream"))
        }
        if (state.working) CircularProgressIndicator(Modifier.padding(4.dp))
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("¿Restaurar la copia?") },
            text = { Text("Se reemplaza todo lo que hay ahora en la app por lo que trae la copia.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.restore(uri.toUri())
                    pendingRestore = null
                }) { Text("Restaurar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancelar") } },
        )
    }
    state.message?.let { message ->
        AlertDialog(
            onDismissRequest = vm::dismissMessage,
            text = { Text(message) },
            confirmButton = { TextButton(onClick = vm::dismissMessage) { Text("Listo") } },
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.padding(start = 12.dp)) { Text(label, style = MaterialTheme.typography.titleSmall) }
    }
}
