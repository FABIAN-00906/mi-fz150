package com.fabian.mifz150.ui.photos

import android.net.Uri
import com.fabian.mifz150.data.local.AttachmentOwner
import com.fabian.mifz150.data.repository.AttachmentRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PhotosState(val files: List<String> = emptyList(), val importing: Boolean = false, val error: String? = null)

/**
 * Fotos de un formulario. Se editan en memoria y se guardan con [commit] cuando el
 * registro ya tiene id, así un formulario cancelado no deja fotos pegadas a nada.
 */
class FormPhotos(
    private val repository: AttachmentRepository,
    private val owner: AttachmentOwner,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PhotosState())
    val state: StateFlow<PhotosState> = _state.asStateFlow()

    fun file(name: String): File = repository.file(name)

    suspend fun load(ownerId: Long) {
        if (ownerId == 0L) return
        _state.update { it.copy(files = repository.getFor(owner, ownerId).map { a -> a.fileName }) }
    }

    fun add(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _state.update { it.copy(importing = true, error = null) }
        scope.launch {
            val imported = uris.mapNotNull { uri -> runCatching { repository.importImage(uri) }.getOrNull() }
            _state.update {
                it.copy(
                    files = it.files + imported,
                    importing = false,
                    error = if (imported.size < uris.size) "No se pudo leer alguna foto" else null,
                )
            }
        }
    }

    fun remove(name: String) = _state.update { it.copy(files = it.files - name) }

    suspend fun commit(ownerId: Long) = repository.sync(owner, ownerId, _state.value.files)

    suspend fun deleteAll(ownerId: Long) = repository.deleteAllFor(owner, ownerId)
}
