package com.lucirte.admin.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

class ProductRepository(private val context: Context) {
    private var productsListener: ListenerRegistration? = null
    private var categoriesListener: ListenerRegistration? = null
    private var authStateListener: FirebaseAuth.AuthStateListener? = null

    private val _productsFlow = MutableStateFlow<List<Product>>(emptyList())
    val productsFlow: StateFlow<List<Product>> = _productsFlow.asStateFlow()

    private val _categoriesFlow = MutableStateFlow<List<Category>>(emptyList())
    val categoriesFlow: StateFlow<List<Category>> = _categoriesFlow.asStateFlow()

    private val _connectionFailed = MutableStateFlow(false)
    val connectionFailed: StateFlow<Boolean> = _connectionFailed.asStateFlow()

    @Volatile
    private var seededDefaultsAttempted = false
    @Volatile
    private var lastServerCategoriesEmpty = false

    companion object {
        private val DEFAULT_CATEGORIES = listOf(
            Category(id = "perfumes", name = "Perfumes", icon = "🌸"),
            Category(id = "body-mist", name = "Body Mist", icon = "✨"),
            Category(id = "maquillaje", name = "Maquillaje", icon = "💄"),
            Category(id = "labiales", name = "Labiales", icon = "💋"),
            Category(id = "combos", name = "Combos", icon = "🎁")
        )
    }

    init {
        startSync()
    }

    // Inicia o reinicia la sincronización en tiempo real con Firestore
    fun startSync() {
        _connectionFailed.value = false
        stopSync()

        val firestore = FirebaseConfigManager.getFirestore(context)
        if (firestore == null) {
            Log.e("ProductRepository", "Error: Firestore no inicializado.")
            _connectionFailed.value = true
            return
        }

        Log.d("ProductRepository", "Iniciando escuchadores en tiempo real con Firestore...")

        // Escuchar productos en tiempo real
        productsListener = firestore.collection("products")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ProductRepository", "Error en listener de Firestore (productos): ${error.message}")
                    _connectionFailed.value = true
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val list = snapshot.documents.map { doc ->
                        Product.fromMap(doc.id, doc.data ?: emptyMap())
                    }
                    _productsFlow.value = list
                    Log.d("ProductRepository", "Sincronizados ${list.size} ${if (list.size == 1) "producto" else "productos"} en tiempo real.")
                }
            }

        // Escuchar categorías en tiempo real
        categoriesListener = firestore.collection("categories")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ProductRepository", "Error en listener de Firestore (categorías): ${error.message}")
                    _connectionFailed.value = true
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val list = snapshot.documents.map { doc ->
                        Category.fromMap(doc.id, doc.data ?: emptyMap())
                    }
                    _categoriesFlow.value = list
                    Log.d("ProductRepository", "Sincronizadas ${list.size} ${if (list.size == 1) "categoría" else "categorías"} en tiempo real.")

                    if (!snapshot.metadata.isFromCache) {
                        lastServerCategoriesEmpty = list.isEmpty()
                        if (list.isEmpty()) {
                            seedDefaultCategoriesIfReady()
                        } else {
                            seededDefaultsAttempted = true
                        }
                    }
                }
            }

        // Si el snapshot del servidor llegó antes de terminar el login silencioso,
        // sembramos las categorías por defecto apenas se autentica el admin.
        runCatching {
            val auth = FirebaseAuth.getInstance()
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                if (firebaseAuth.currentUser != null && lastServerCategoriesEmpty) {
                    seedDefaultCategoriesIfReady()
                }
            }
            auth.addAuthStateListener(listener)
            authStateListener = listener
        }
    }

    /**
     * Siembra las categorías iniciales de Lucirte una sola vez en un batch atómico,
     * únicamente cuando el servidor confirmó colección vacía y el admin ya está autenticado.
     */
    private fun seedDefaultCategoriesIfReady() {
        if (seededDefaultsAttempted || !lastServerCategoriesEmpty) return
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return
        val firestore = FirebaseConfigManager.getFirestore(context) ?: return

        seededDefaultsAttempted = true
        Log.d("ProductRepository", "Sembrando categorías iniciales de Lucirte para ${currentUser.uid}...")
        val batch = firestore.batch()
        for (cat in DEFAULT_CATEGORIES) {
            batch.set(firestore.collection("categories").document(cat.id), cat.toMap())
        }
        batch.commit()
            .addOnSuccessListener {
                Log.d("ProductRepository", "Categorías iniciales creadas correctamente.")
            }
            .addOnFailureListener { e ->
                Log.e("ProductRepository", "No se pudieron crear las categorías iniciales: ${e.message}")
            }
    }

    // Detiene los escuchadores activos
    fun stopSync() {
        productsListener?.remove()
        productsListener = null
        categoriesListener?.remove()
        categoriesListener = null
        authStateListener?.let { listener ->
            runCatching { FirebaseAuth.getInstance().removeAuthStateListener(listener) }
        }
        authStateListener = null
    }

    // Guarda o actualiza un producto directamente en Firestore
    suspend fun saveProduct(product: Product): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val firestore = FirebaseConfigManager.getFirestore(context)
                ?: throw Exception("Firestore no inicializado.")

            val collection = firestore.collection("products")
            val docId = if (product.id.isBlank()) {
                collection.document().id
            } else {
                product.id
            }

            val finalCategory = product.category.lowercase().trim()
            val finalProduct = product.copy(id = docId, category = finalCategory)

            val task = collection.document(docId).set(finalProduct.toMap())
            Tasks.await(task)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error al guardar el producto en Firestore: ${e.message}", e)
            _connectionFailed.value = true
            Result.failure(e)
        }
    }

    // Elimina un producto directamente en Firestore
    suspend fun deleteProduct(product: Product): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val firestore = FirebaseConfigManager.getFirestore(context)
                ?: throw Exception("Firestore no inicializado.")

            val task = firestore.collection("products").document(product.id).delete()
            Tasks.await(task)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error al eliminar producto de Firestore: ${e.message}", e)
            _connectionFailed.value = true
            Result.failure(e)
        }
    }

    // Guarda una categoría directamente en Firestore
    suspend fun saveCategory(category: Category): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val firestore = FirebaseConfigManager.getFirestore(context)
                ?: throw Exception("Firestore no inicializado.")

            val collection = firestore.collection("categories")
            val lowerId = category.name.lowercase().trim()
            val docId = if (category.id.isBlank()) {
                lowerId.ifBlank { collection.document().id }
            } else {
                category.id
            }

            val finalCategory = category.copy(id = docId, name = category.name.trim())
            val task = collection.document(docId).set(finalCategory.toMap())
            Tasks.await(task)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error al guardar categoría en Firestore: ${e.message}", e)
            _connectionFailed.value = true
            Result.failure(e)
        }
    }

    // Elimina una categoría directamente en Firestore
    suspend fun deleteCategory(category: Category): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val firestore = FirebaseConfigManager.getFirestore(context)
                ?: throw Exception("Firestore no inicializado.")

            val task = firestore.collection("categories").document(category.id).delete()
            Tasks.await(task)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error al eliminar categoría de Firestore: ${e.message}", e)
            _connectionFailed.value = true
            Result.failure(e)
        }
    }

    // Sube una imagen al repo público de fotos en GitHub
    suspend fun uploadProductImage(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val url = GitHubImageStore.uploadNew(toWebJpeg(uri), "product-${UUID.randomUUID()}")
            Result.success(url)
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error al subir la imagen: ${e.message}", e)
            Result.failure(e)
        }
    }

    // Pasa a GitHub las fotos que siguen en ImgBB; devuelve cuántas movió
    suspend fun migrateLegacyImages(products: List<Product>): Int = withContext(Dispatchers.IO) {
        try {
            GitHubImageStore.migrateLegacy(products)
        } catch (e: Exception) {
            Log.e("ProductRepository", "Migración de fotos pendiente: ${e.message}", e)
            0
        }
    }

    // Convierte cualquier foto del teléfono (HEIC, PNG, 12 MP...) a un JPEG liviano
    private fun toWebJpeg(uri: Uri, maxSide: Int = 1600): ByteArray {
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                val scale = maxSide.toFloat() / maxOf(info.size.width, info.size.height)
                if (scale < 1f) decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: throw Exception("No se pudo leer la imagen")
        }
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }
}
