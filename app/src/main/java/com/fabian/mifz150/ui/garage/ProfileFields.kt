package com.fabian.mifz150.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContactEmergency
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fabian.mifz150.ui.components.AppTextField
import com.fabian.mifz150.ui.components.DateField
import com.fabian.mifz150.ui.components.DropdownField
import com.fabian.mifz150.ui.components.NumberField

@Composable
fun FieldGroupTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
fun RiderFields(form: RiderForm, onChange: (RiderForm) -> Unit, showEmergency: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppTextField(
            form.name, { onChange(form.copy(name = it)) }, "Nombre completo *",
            icon = Icons.Rounded.Person, capitalization = KeyboardCapitalization.Words,
        )
        AppTextField(
            form.nickname, { onChange(form.copy(nickname = it)) }, "¿Cómo te digo?",
            icon = Icons.Rounded.Badge, supportingText = "Un apodo para saludarte",
            capitalization = KeyboardCapitalization.Words,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(
                form.documentId, { onChange(form.copy(documentId = it)) }, "Cédula",
                modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number,
            )
            DropdownField(
                "RH", BloodTypes, form.bloodType, { it }, { onChange(form.copy(bloodType = it)) },
                modifier = Modifier.weight(0.8f), icon = Icons.Rounded.Bloodtype, placeholder = "—",
            )
        }
        AppTextField(
            form.phone, { onChange(form.copy(phone = it)) }, "Celular",
            icon = Icons.Rounded.Phone, keyboardType = KeyboardType.Phone,
        )
        FieldGroupTitle("Licencia de conducción")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(
                form.licenseNumber, { onChange(form.copy(licenseNumber = it)) }, "Número",
                modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number,
            )
            DropdownField(
                "Categoría", LicenseCategories, form.licenseCategory, { it },
                { onChange(form.copy(licenseCategory = it)) }, modifier = Modifier.weight(0.8f),
            )
        }
        DateField(form.licenseExpiresOn, { onChange(form.copy(licenseExpiresOn = it)) }, "Vence")
        if (showEmergency) {
            FieldGroupTitle("Contacto de emergencia")
            AppTextField(
                form.emergencyContactName, { onChange(form.copy(emergencyContactName = it)) }, "Nombre",
                icon = Icons.Rounded.ContactEmergency, capitalization = KeyboardCapitalization.Words,
            )
            AppTextField(
                form.emergencyContactPhone, { onChange(form.copy(emergencyContactPhone = it)) }, "Teléfono",
                icon = Icons.Rounded.Phone, keyboardType = KeyboardType.Phone,
            )
        }
    }
}

/** Datos básicos de la moto (los de la bienvenida). */
@Composable
fun MotoBasicFields(form: MotoForm, onChange: (MotoForm) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(
                form.plate, { onChange(form.copy(plate = it.uppercase().take(7))) }, "Placa",
                modifier = Modifier.weight(1f), icon = Icons.Rounded.Pin,
                isError = form.plateError != null, supportingText = form.plateError,
                capitalization = KeyboardCapitalization.Characters,
            )
            AppTextField(
                form.color, { onChange(form.copy(color = it)) }, "Color",
                modifier = Modifier.weight(1f), icon = Icons.Rounded.ColorLens,
            )
        }
        NumberField(
            form.odometerKm, { onChange(form.copy(odometerKm = it)) }, "Kilometraje actual",
            icon = Icons.Rounded.Speed, suffix = "km", supportingText = "Lo que marca el tablero hoy", maxDigits = 7,
        )
        DateField(form.purchasedOn, { onChange(form.copy(purchasedOn = it)) }, "¿Cuándo la compraste?")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(
                form.line, { onChange(form.copy(line = it)) }, "Línea",
                modifier = Modifier.weight(1.4f), icon = Icons.Rounded.TwoWheeler,
            )
            AppTextField(
                form.modelYear, { onChange(form.copy(modelYear = it.filter(Char::isDigit).take(4))) }, "Modelo",
                modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number,
                isError = form.yearError != null,
            )
        }
    }
}

/** Datos de la licencia de tránsito (tarjeta de propiedad). */
@Composable
fun TransitLicenseFields(form: MotoForm, onChange: (MotoForm) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppTextField(
            form.transitLicenseNumber, { onChange(form.copy(transitLicenseNumber = it)) }, "No. licencia de tránsito",
            icon = Icons.Rounded.Numbers, capitalization = KeyboardCapitalization.Characters,
        )
        AppTextField(
            form.engineNumber, { onChange(form.copy(engineNumber = it)) }, "No. de motor",
            capitalization = KeyboardCapitalization.Characters,
        )
        AppTextField(
            form.chassisNumber, { onChange(form.copy(chassisNumber = it)) }, "No. de chasis",
            capitalization = KeyboardCapitalization.Characters,
        )
        AppTextField(
            form.vin, { onChange(form.copy(vin = it)) }, "VIN",
            capitalization = KeyboardCapitalization.Characters,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(form.registeredOn, { onChange(form.copy(registeredOn = it)) }, "Matrícula", Modifier.weight(1f))
            DateField(form.licenseIssuedOn, { onChange(form.copy(licenseIssuedOn = it)) }, "Expedición", Modifier.weight(1f))
        }
        AppTextField(
            form.transitAuthority, { onChange(form.copy(transitAuthority = it)) }, "Organismo de tránsito",
            capitalization = KeyboardCapitalization.Words,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(form.serviceType, { onChange(form.copy(serviceType = it)) }, "Servicio", Modifier.weight(1f))
            AppTextField(form.vehicleClass, { onChange(form.copy(vehicleClass = it)) }, "Clase", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(form.bodyType, { onChange(form.copy(bodyType = it)) }, "Carrocería", Modifier.weight(1f))
            AppTextField(form.fuel, { onChange(form.copy(fuel = it)) }, "Combustible", Modifier.weight(1f))
        }
        FieldGroupTitle("Propietario según la tarjeta")
        AppTextField(
            form.ownerName, { onChange(form.copy(ownerName = it)) }, "Nombre del propietario",
            capitalization = KeyboardCapitalization.Words,
        )
        AppTextField(
            form.ownerDocument, { onChange(form.copy(ownerDocument = it)) }, "Identificación",
            keyboardType = KeyboardType.Number,
        )
    }
}
