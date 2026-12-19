package com.lucirte.admin.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.lucirte.admin.data.Category
import com.lucirte.admin.data.Product
import com.lucirte.admin.data.ProductRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProductViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProductRepository(application)

    // Observa el flujo directo de productos desde Firestore
    val products: StateFlow<List<Product>> = repository.productsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Observa el flujo directo de categorías desde Firestore
    val categories: StateFlow<List<Category>> = repository.categoriesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val connectionFailed: StateFlow<Boolean> = repository.connectionFailed

    val isFirebaseActive: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
    val hasFirebaseConfig: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    private val _isUploadingImage = MutableStateFlow(false)
    val isUploadingImage: StateFlow<Boolean> = _isUploadingImage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _operationMessage = MutableStateFlow<String?>(null)
    val operationMessage: StateFlow<String?> = _operationMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val list = repository.productsFlow.first { it.isNotEmpty() }
            while (FirebaseAuth.getInstance().currentUser == null) delay(1000)
            val moved = repository.migrateLegacyImages(list)
            if (moved > 0) {
                _operationMessage.value = if (moved == 1) {
                    "Se pasó 1 foto al nuevo servidor"
                } else {
                    "Se pasaron $moved fotos al nuevo servidor"
                }
            }
        }
    }

    fun clearOperationMessage() {
        _operationMessage.value = null
    }

    fun reconnect() {
        viewModelScope.launch {
            repository.startSync()
        }
    }

    fun uploadImage(uri: Uri, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            _isUploadingImage.value = true
            val result = repository.uploadProductImage(uri)
            _isUploadingImage.value = false
            result.onSuccess { path ->
                onSuccess(path)
                _operationMessage.value = "¡Imagen procesada con éxito!"
            }.onFailure { e ->
                _operationMessage.value = "Alerta de conexión: ${e.message}"
            }
        }
    }

    suspend fun uploadDirectly(uri: Uri): Result<String> {
        return repository.uploadProductImage(uri)
    }

    fun saveProduct(product: Product, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProduct(product)
            _isSaving.value = false
            result.onSuccess {
                _operationMessage.value = "¡Producto guardado exitosamente!"
                onComplete()
            }.onFailure { e ->
                _operationMessage.value = "Error al conectar o guardar el producto: ${e.message}"
            }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            val result = repository.deleteProduct(product)
            result.onSuccess {
                _operationMessage.value = "Producto eliminado permanentemente de la nube"
            }.onFailure { e ->
                _operationMessage.value = "Error de red al intentar eliminar: ${e.message}"
            }
        }
    }

    fun updateProductPrice(product: Product, newPrice: Double, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProduct(product.copy(price = newPrice))
            _isSaving.value = false
            result.onSuccess {
                _operationMessage.value = "Precio actualizado"
                onComplete()
            }.onFailure { e ->
                _operationMessage.value = "Error al actualizar precio: ${e.message}"
            }
        }
    }

    fun toggleProductPaused(product: Product) {
        viewModelScope.launch {
            val nextPaused = !product.paused
            val result = repository.saveProduct(product.copy(paused = nextPaused))
            result.onSuccess {
                _operationMessage.value = if (nextPaused) {
                    "Producto pausado (oculto en la web)"
                } else {
                    "Producto reactivado en la web"
                }
            }.onFailure { e ->
                _operationMessage.value = "Error al cambiar estado: ${e.message}"
            }
        }
    }

    fun saveCategory(category: Category, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveCategory(category)
            _isSaving.value = false
            result.onSuccess {
                _operationMessage.value = "¡Categoría guardada exitosamente!"
                onComplete()
            }.onFailure { e ->
                _operationMessage.value = "Error de conexión al guardar categoría: ${e.message}"
            }
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            val result = repository.deleteCategory(category)
            result.onSuccess {
                _operationMessage.value = "Categoría eliminada permanentemente"
            }.onFailure { e ->
                _operationMessage.value = "Error de red al eliminar categoría: ${e.message}"
            }
        }
    }
}
