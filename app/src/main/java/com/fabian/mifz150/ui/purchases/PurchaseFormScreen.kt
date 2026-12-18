package com.fabian.mifz150.ui.purchases

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.AppTextField
import com.fabian.mifz150.ui.components.DateField
import com.fabian.mifz150.ui.components.DropdownField
import com.fabian.mifz150.ui.components.FormScaffold
import com.fabian.mifz150.ui.components.MoneyField
import com.fabian.mifz150.ui.photos.PhotoAttachments

@Composable
fun PurchaseFormScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> PurchaseFormViewModel(h, c.shopping, c.attachments, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    val form = state.form

    FormScaffold(
        title = if (state.isEditing) "Editar compra" else "¿Qué compraste?",
        onBack = onDone,
        onSave = vm::save,
        saveEnabled = form.isValid,
        onDelete = if (state.isEditing) vm::delete else null,
    ) {
        AppTextField(form.name, { vm.update(form.copy(name = it)) }, "Qué compraste *", icon = Icons.Rounded.ShoppingBag)
        AppTextField(
            form.brand, { vm.update(form.copy(brand = it)) }, "Marca",
            icon = Icons.Rounded.Verified, capitalization = KeyboardCapitalization.Words,
        )
        MoneyField(form.price, { vm.update(form.copy(price = it)) }, "Precio *", icon = Icons.Rounded.Payments)
        DateField(form.date, { vm.update(form.copy(date = it)) }, "Fecha", allowClear = false)
        DropdownField(
            "Parte de la moto", MotoPart.entries, form.part, { it.label },
            { vm.update(form.copy(part = it)) }, icon = Icons.Rounded.Category,
        )
        AppTextField(
            form.store, { vm.update(form.copy(store = it)) }, "Dónde la compraste",
            icon = Icons.Rounded.Store, capitalization = KeyboardCapitalization.Words,
        )
        AppTextField(
            form.notes, { vm.update(form.copy(notes = it)) }, "Notas (referencia, medida, garantía…)",
            icon = Icons.AutoMirrored.Rounded.Notes, singleLine = false,
        )
        PhotoAttachments(vm.photos, "Fotos (factura, producto…)")
    }
}
