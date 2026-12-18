package com.fabian.mifz150.ui.garage

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.BuildConfigInfo
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.repository.ThemeMode
import com.fabian.mifz150.domain.DocumentType
import com.fabian.mifz150.domain.ExpiryState
import com.fabian.mifz150.domain.ExpiryStatus
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.SectionCard
import com.fabian.mifz150.ui.components.StatusPill
import com.fabian.mifz150.ui.components.expiryColor
import com.fabian.mifz150.ui.theme.MiFzTheme
import com.fabian.mifz150.util.Format

@Composable
fun GarageScreen(
    contentPadding: PaddingValues,
    onEditRider: () -> Unit,
    onEditMoto: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onAddDocument: (DocumentType) -> Unit,
    onOpenIntervals: () -> Unit,
) {
    val vm = appViewModel { c, _ -> GarageViewModel(c.garage, c.settings, c.reminderScheduler, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setNotifications(granted)
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text("Garaje", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 4.dp)) }

        item { TransitCard(state.moto, onEditMoto) }

        item {
            SectionCard(
                "Papeles",
                icon = Icons.Rounded.Description,
            ) {
                DocumentType.entries.filter { it.expires }.forEach { type ->
                    val docs = state.documents.filter { it.document.type == type }
                    if (docs.isEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().clickable { onAddDocument(type) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(type.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.Add, "Agregar ${type.label}", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    docs.forEach { DocumentRow(it.document.type.label, it.document.expiresOn?.let(Format::date), it.status) { onOpenDocument(it.document.id) } }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                state.documents.filter { !it.document.type.expires }.forEach {
                    DocumentRow(it.document.number ?: it.document.type.label, it.document.notes, it.status) { onOpenDocument(it.document.id) }
                }
                state.licenseStatus?.let { status ->
                    DocumentRow("Licencia de conducción", state.rider?.licenseExpiresOn?.let(Format::date), status, onEditRider)
                }
                TextButton(onClick = { onAddDocument(DocumentType.OTHER) }) {
                    Icon(Icons.Rounded.Add, null)
                    Text(" Otro documento")
                }
            }
        }

        item {
            SectionCard(
                "Yo",
                icon = Icons.Rounded.Person,
                action = { IconButton(onClick = onEditRider) { Icon(Icons.Rounded.Edit, "Editar mis datos") } },
            ) {
                val rider = state.rider
                if (rider != null) {
                    InfoLine("Nombre", rider.name)
                    InfoLine("Cédula", rider.documentId)
                    InfoLine("Celular", rider.phone)
                    InfoLine("RH", rider.bloodType)
                    InfoLine("Licencia", listOfNotNull(rider.licenseNumber, rider.licenseCategory).joinToString(" · ").ifEmpty { null })
                    InfoLine("Emergencia", listOfNotNull(rider.emergencyContactName, rider.emergencyContactPhone).joinToString(" · ").ifEmpty { null })
                }
            }
        }

        item { BackupSection() }

        item {
            SectionCard("Ajustes", icon = Icons.Rounded.DarkMode) {
                Text("Tema", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { i, mode ->
                        SegmentedButton(
                            selected = state.settings.themeMode == mode,
                            onClick = { vm.setTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        ) { Text(mode.label) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Notifications, null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Avisos", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Mantenimientos, papeles y kilometraje",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !com.fabian.mifz150.notifications.NotificationHelper.canNotify(context)
                            ) {
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.setNotifications(enabled)
                            }
                        },
                    )
                }
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onOpenIntervals).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Cada cuánto toca cada cosa", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Aceite, cadena, bujía… ajusta los kilómetros y los días",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
                }
                Text(
                    "Mi FZ ${BuildConfigInfo.versionName(context)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
    }
}

@Composable
private fun DocumentRow(title: String, subtitle: String?, status: ExpiryStatus, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            subtitle?.let {
                Text(
                    if (status.state == ExpiryState.NO_DATE) it else "Vence: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val days = status.daysLeft
        val label = when (status.state) {
            ExpiryState.VALID -> "Vigente"
            ExpiryState.EXPIRING_SOON -> "Vence ${Format.relativeDays(days ?: 0)}"
            ExpiryState.EXPIRED -> "Vencido"
            ExpiryState.NO_DATE -> null
        }
        label?.let { StatusPill(it, expiryColor(status.state)) }
    }
}

/** La licencia de tránsito (tarjeta de propiedad) dibujada como la tarjeta física. */
@Composable
private fun TransitCard(moto: MotorcycleEntity?, onEdit: () -> Unit) {
    val colors = MiFzTheme.moto
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(colors.outlineStart.copy(alpha = 0.28f), colors.outlineEnd.copy(alpha = 0.22f))),
                MaterialTheme.shapes.large,
            )
            .border(1.dp, colors.outlineStart.copy(alpha = 0.5f), MaterialTheme.shapes.large)
            .clickable(onClick = onEdit)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("LICENCIA DE TRÁNSITO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(moto?.transitLicenseNumber ?: "Toca para llenarla", style = MaterialTheme.typography.titleMedium)
            }
            PlateBadge(moto?.plate)
        }
        if (moto != null) {
            CardGrid(
                listOf(
                    "Marca" to moto.brand,
                    "Línea" to moto.line,
                    "Modelo" to moto.modelYear.toString(),
                    "Cilindrada" to "${moto.displacementCc} cc",
                    "Color" to moto.color,
                    "Servicio" to moto.serviceType,
                    "Clase" to moto.vehicleClass,
                    "Combustible" to moto.fuel,
                    "No. motor" to moto.engineNumber,
                    "No. chasis" to moto.chassisNumber,
                    "VIN" to moto.vin,
                    "Matrícula" to moto.registeredOn?.let(Format::date),
                    "Expedición" to moto.licenseIssuedOn?.let(Format::date),
                    "Tránsito" to moto.transitAuthority,
                    "Propietario" to moto.ownerName,
                    "Identificación" to moto.ownerDocument,
                ),
            )
        }
    }
}

@Composable
private fun PlateBadge(plate: String?) {
    val text = plate?.let { if (it.length > 3) it.substring(0, 3) + " " + it.substring(3) else it } ?: "— — —"
    Text(
        text,
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
        color = androidx.compose.ui.graphics.Color.Black,
        modifier = Modifier
            .background(androidx.compose.ui.graphics.Color(0xFFFFD400), MaterialTheme.shapes.small)
            .border(2.dp, androidx.compose.ui.graphics.Color.Black, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
private fun CardGrid(entries: List<Pair<String, String?>>) {
    entries.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { (label, value) ->
                Column(Modifier.weight(1f)) {
                    Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value ?: "—", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (row.size == 1) Column(Modifier.weight(1f)) {}
        }
    }
}
