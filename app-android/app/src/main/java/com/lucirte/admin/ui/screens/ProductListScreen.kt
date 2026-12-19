package com.lucirte.admin.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.lucirte.admin.data.FirebaseConfigManager
import com.lucirte.admin.data.GitHubImageStore
import com.lucirte.admin.data.Product
import com.lucirte.admin.ui.theme.GlassCardShape
import com.lucirte.admin.ui.theme.InkEspresso
import com.lucirte.admin.ui.theme.LineDivider
import com.lucirte.admin.ui.theme.PillShape
import com.lucirte.admin.ui.theme.RosewoodPrimary
import com.lucirte.admin.ui.theme.SoftInkPlum
import com.lucirte.admin.ui.theme.glassBackground
import com.lucirte.admin.ui.theme.pressScale
import com.lucirte.admin.ui.viewmodel.ProductViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.text.NumberFormat
import java.util.Locale

private val wholeCurrencyFormatter: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "AR")).apply {
    maximumFractionDigits = 0
}
private val decimalCurrencyFormatter: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "AR")).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}

private fun formatArsPrice(price: Double): String =
    if (price % 1.0 == 0.0) wholeCurrencyFormatter.format(price) else decimalCurrencyFormatter.format(price)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(
    viewModel: ProductViewModel,
    onAddProduct: () -> Unit,
    onEditProduct: (String) -> Unit,
    bottomBar: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categoriesList by viewModel.categories.collectAsStateWithLifecycle()
    val operationMessage by viewModel.operationMessage.collectAsStateWithLifecycle()
    val connectionFailed by viewModel.connectionFailed.collectAsStateWithLifecycle()

    var showCategoryDialog by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var selectedSort by remember { mutableStateOf(ProductSortOption.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var productToDelete by remember { mutableStateOf<Product?>(null) }
    var productForQuickPrice by remember { mutableStateOf<Product?>(null) }
    var quickPriceText by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var isInitialLoading by remember { mutableStateOf(true) }

    LaunchedEffect(products) {
        if (products.isNotEmpty()) {
            isInitialLoading = false
        } else {
            delay(1200)
            isInitialLoading = false
        }
    }

    val pausedCount = remember(products) { products.count { it.paused } }

    val categories = remember(categoriesList, products, pausedCount) {
        val sortedCategoryNames = categoriesList
            .map { it.name }
            .distinct()
            .sortedWith(
                compareBy<String> { name ->
                    if (products.any { it.category.equals(name, ignoreCase = true) }) 0 else 1
                }.thenByDescending { name ->
                    products.count { it.category.equals(name, ignoreCase = true) }
                }
            )
        buildList {
            add("Todos")
            if (pausedCount > 0 || selectedCategory == PAUSED_FILTER_KEY) {
                add(PAUSED_FILTER_KEY)
            }
            addAll(sortedCategoryNames)
        }
    }

    val filteredProducts by remember {
        derivedStateOf {
            filterAndSortProducts(
                products = products,
                selectedCategory = selectedCategory,
                searchQuery = searchQuery,
                sortOption = selectedSort
            )
        }
    }

    LaunchedEffect(operationMessage) {
        operationMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearOperationMessage()
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lucirte",
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = InkEspresso
                    )
                    Text(
                        text = run {
                            val prodWord = if (products.size == 1) "producto" else "productos"
                            if (pausedCount > 0) {
                                "${products.size} $prodWord · $pausedCount pausado${if (pausedCount == 1) "" else "s"}"
                            } else {
                                "${products.size} $prodWord en el catálogo"
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftInkPlum.copy(alpha = 0.85f)
                    )
                }
                FilledTonalIconButton(
                    onClick = { showCategoryDialog = true },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.85f),
                        contentColor = RosewoodPrimary
                    ),
                    modifier = Modifier.size(48.dp).testTag("categories_button")
                ) {
                    Icon(Icons.Default.List, contentDescription = "Categorías")
                }
            }
        },
        bottomBar = bottomBar,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddProduct,
                containerColor = RosewoodPrimary,
                contentColor = Color.White,
                shape = PillShape,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Agregar", fontWeight = FontWeight.Bold) },
                modifier = Modifier
                    .padding(8.dp)
                    .testTag("add_product_fab")
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AnimatedVisibility(
                visible = connectionFailed,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                        Column(modifier = Modifier.weight(1f)) {
                            val notConfigured = !FirebaseConfigManager.isConfigured
                            Text(
                                if (notConfigured) "Falta configurar Firebase" else "Sin conexión con la nube",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                if (notConfigured) FirebaseConfigManager.configurationHint else "Asegurate de tener internet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = { viewModel.reconnect() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("reconnect_button")
                        ) {
                            Text("Reconectar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Buscar perfume, tono o código...",
                            color = InkEspresso.copy(alpha = 0.5f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Buscar", tint = RosewoodPrimary.copy(alpha = 0.85f))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = RosewoodPrimary)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = InkEspresso,
                        unfocusedTextColor = InkEspresso,
                        focusedBorderColor = RosewoodPrimary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.White.copy(alpha = 0.94f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.78f)
                    ),
                    shape = PillShape
                )

                Box {
                    Surface(
                        onClick = { showSortMenu = true },
                        shape = PillShape,
                        color = if (selectedSort != ProductSortOption.NEWEST) RosewoodPrimary else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.height(52.dp).testTag("sort_products_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = selectedSort.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedSort != ProductSortOption.NEWEST) Color.White else InkEspresso
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Ordenar",
                                tint = if (selectedSort != ProductSortOption.NEWEST) Color.White else RosewoodPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        ProductSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (option == selectedSort) FontWeight.Bold else FontWeight.Normal,
                                        color = if (option == selectedSort) RosewoodPrimary else InkEspresso
                                    )
                                },
                                trailingIcon = {
                                    if (option == selectedSort) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = RosewoodPrimary, modifier = Modifier.size(16.dp))
                                    }
                                },
                                onClick = {
                                    selectedSort = option
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories, key = { it }) { category ->
                    val isSelected = selectedCategory == category
                    val categoryObj = categoriesList.find { it.name.equals(category, ignoreCase = true) }
                    val count = remember(products, category) {
                        when (category) {
                            "Todos" -> products.size
                            PAUSED_FILTER_KEY -> products.count { it.paused }
                            else -> products.count { it.category.equals(category, ignoreCase = true) }
                        }
                    }
                    val displayLabel = when {
                        category == PAUSED_FILTER_KEY -> "⏸️ PAUSADOS ($count)"
                        categoryObj != null -> "${categoryObj.icon} ${category.uppercase()} ($count)"
                        else -> "${category.uppercase()} ($count)"
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                displayLabel,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RosewoodPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.8f),
                            labelColor = SoftInkPlum
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = Color.Transparent,
                            selectedBorderColor = RosewoodPrimary,
                            borderWidth = 1.dp
                        ),
                        shape = PillShape
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    coroutineScope.launch {
                        isRefreshing = true
                        viewModel.reconnect()
                        delay(1200)
                        isRefreshing = false
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                if (isInitialLoading && !connectionFailed) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(4) { ShimmerProductCard() }
                    }
                } else if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Face,
                                contentDescription = "Sin productos",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = if (products.isEmpty()) "Catálogo vacío" else "Sin resultados con ese filtro",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredProducts, key = { it.id }) { product ->
                            val currentOnEdit by rememberUpdatedState(onEditProduct)
                            val onDeleteClick = remember { { p: Product -> productToDelete = p } }
                            val onQuickPriceClick = remember {
                                { p: Product ->
                                    productForQuickPrice = p
                                    quickPriceText = if (p.price % 1 == 0.0) p.price.toInt().toString() else p.price.toString()
                                }
                            }
                            val onTogglePauseClick = remember { { p: Product -> viewModel.toggleProductPaused(p) } }

                            ProductItemCard(
                                product = product,
                                onEdit = { currentOnEdit(it) },
                                onDelete = onDeleteClick,
                                onQuickPriceEdit = onQuickPriceClick,
                                onTogglePause = onTogglePauseClick
                            )
                        }
                    }
                }
            }
        }

        if (showCategoryDialog) {
            CategoryManagerDialog(viewModel = viewModel, onDismiss = { showCategoryDialog = false })
        }

        productToDelete?.let { product ->
            AlertDialog(
                onDismissRequest = { productToDelete = null },
                title = { Text("¿Eliminar producto?", fontWeight = FontWeight.Bold, color = InkEspresso) },
                text = { Text("¿Eliminar '${product.name}' definitivamente de la nube?", color = SoftInkPlum) },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = { viewModel.deleteProduct(product); productToDelete = null }
                    ) { Text("Eliminar", color = Color.White) }
                },
                dismissButton = { TextButton(onClick = { productToDelete = null }) { Text("Cancelar", color = SoftInkPlum) } },
                containerColor = Color.White,
                shape = GlassCardShape
            )
        }

        productForQuickPrice?.let { product ->
            val parsedPrice = quickPriceText.toDoubleOrNull()
            val isPriceValid = parsedPrice != null && parsedPrice > 0.0
            val confirmQuickPrice = {
                if (parsedPrice != null && parsedPrice > 0.0) {
                    viewModel.updateProductPrice(product, parsedPrice) {
                        productForQuickPrice = null
                    }
                }
            }

            AlertDialog(
                onDismissRequest = { productForQuickPrice = null },
                title = {
                    Text(
                        text = "Cambiar precio",
                        fontWeight = FontWeight.Bold,
                        color = InkEspresso
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftInkPlum,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedTextField(
                            value = quickPriceText,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    quickPriceText = input
                                }
                            },
                            label = { Text("Nuevo precio") },
                            prefix = { Text("$ ", color = InkEspresso, fontWeight = FontWeight.Bold) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { confirmQuickPrice() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = InkEspresso,
                                unfocusedTextColor = InkEspresso,
                                focusedBorderColor = RosewoodPrimary,
                                unfocusedBorderColor = RosewoodPrimary.copy(alpha = 0.4f),
                                focusedLabelColor = RosewoodPrimary,
                                unfocusedLabelColor = SoftInkPlum
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_price_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = confirmQuickPrice,
                        enabled = isPriceValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RosewoodPrimary,
                            contentColor = Color.White
                        )
                    ) { Text("Guardar", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { productForQuickPrice = null }) {
                        Text("Cancelar", color = SoftInkPlum)
                    }
                },
                containerColor = Color.White,
                shape = GlassCardShape
            )
        }
    }
}

@Composable
fun ProductItemCard(
    product: Product,
    onEdit: (String) -> Unit,
    onDelete: (Product) -> Unit,
    onQuickPriceEdit: (Product) -> Unit,
    onTogglePause: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(GlassCardShape)
            .glassBackground()
            .clickable(interactionSource = interaction, indication = null) { onEdit(product.id) }
            .testTag("product_card_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .alpha(if (product.paused) 0.55f else 1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)), RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (product.image.isNotBlank()) {
                    val context = LocalContext.current
                    var displayUrl by remember(product.image) { mutableStateOf(product.image) }
                    val imageRequest = remember(displayUrl) {
                        ImageRequest.Builder(context)
                            .data(displayUrl)
                            .crossfade(200)
                            .size(250)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .precision(Precision.INEXACT)
                            .build()
                    }

                    AsyncImage(
                        model = imageRequest,
                        contentDescription = "Imagen",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        onError = {
                            val raw = GitHubImageStore.fallbackRawUrl(displayUrl)
                            if (raw != null && raw != displayUrl) displayUrl = raw
                        }
                    )
                } else {
                    Icon(
                        Icons.Default.AddCircle,
                        contentDescription = "Sin imagen",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = Color.White.copy(alpha = 0.2f), shape = PillShape) {
                        Text(
                            text = product.category.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 9.sp
                        )
                    }
                    if (product.paused) {
                        Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f), shape = PillShape) {
                            Text(
                                text = "PAUSADO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 9.sp
                            )
                        }
                    }
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium.copy(shadow = TextShadow),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (product.sku.isNotBlank()) {
                    Text(
                        text = "Ref: ${product.sku}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                val formattedPrice = remember(product.price) {
                    formatArsPrice(product.price)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { onQuickPriceEdit(product) },
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("quick_price_${product.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = formattedPrice,
                                style = MaterialTheme.typography.bodyLarge.copy(shadow = TextShadow),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Cambiar precio",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { onTogglePause(product) },
                        color = if (product.paused) Color.White.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("toggle_pause_${product.id}")
                    ) {
                        Text(
                            text = if (product.paused) "Activar" else "Pausar",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (product.paused) RosewoodPrimary else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (product.hasCostPrice) {
                    val costFormatted = remember(product.costPrice) { formatArsPrice(product.costPrice) }
                    val profitFormatted = remember(product.price, product.costPrice) { formatArsPrice(product.unitProfit) }
                    Text(
                        text = "Costo $costFormatted · Ganancia $profitFormatted",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }

                if (product.variants.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        product.variants.forEach { variant ->
                            val isOutOfStock = product.outOfStockVariants.contains(variant)
                            Box(
                                modifier = Modifier.background(
                                    color = if (isOutOfStock) Color.Black.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.2f),
                                    shape = PillShape
                                )
                            ) {
                                Text(
                                    text = variant,
                                    fontSize = 10.sp,
                                    color = if (isOutOfStock) Color.White.copy(alpha = 0.6f) else Color.White,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (isOutOfStock) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            var showActionsMenu by remember { mutableStateOf(false) }
            Box(modifier = Modifier.align(Alignment.Top)) {
                val glassButton = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.22f),
                    contentColor = Color.White
                )
                FilledTonalIconButton(
                    onClick = { showActionsMenu = true },
                    colors = glassButton,
                    modifier = Modifier.size(38.dp).testTag("more_actions_${product.id}")
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Más acciones", modifier = Modifier.size(20.dp))
                }

                DropdownMenu(
                    expanded = showActionsMenu,
                    onDismissRequest = { showActionsMenu = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    DropdownMenuItem(
                        text = { Text("Editar producto", color = InkEspresso) },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = RosewoodPrimary, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            showActionsMenu = false
                            onEdit(product.id)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Cambiar precio", color = InkEspresso) },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = SoftInkPlum, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            showActionsMenu = false
                            onQuickPriceEdit(product)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (product.paused) "Activar en la web" else "Pausar en la web", color = InkEspresso) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (product.paused) Icons.Default.PlayArrow else Icons.Default.Lock,
                                contentDescription = null,
                                tint = RosewoodPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showActionsMenu = false
                            onTogglePause(product)
                        }
                    )
                    HorizontalDivider(color = LineDivider)
                    DropdownMenuItem(
                        text = { Text("Eliminar", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            showActionsMenu = false
                            onDelete(product)
                        }
                    )
                }
            }
        }
    }
}

private const val PAUSED_FILTER_KEY = "__PAUSADOS__"

internal enum class ProductSortOption(val label: String, val shortLabel: String) {
    NEWEST("Más nuevos primero", "Nuevos"),
    NAME_ASC("Nombre (A - Z)", "A - Z"),
    PRICE_ASC("Menor precio", "$ ↑"),
    PRICE_DESC("Mayor precio", "$ ↓"),
    MISSING_IMAGE("Sin foto primero", "Sin foto"),
    PAUSED_FIRST("Pausados primero", "Pausados")
}

internal fun filterAndSortProducts(
    products: List<Product>,
    selectedCategory: String,
    searchQuery: String,
    sortOption: ProductSortOption
): List<Product> {
    val categoryFiltered = when (selectedCategory) {
        "Todos" -> products
        PAUSED_FILTER_KEY -> products.filter { it.paused }
        else -> products.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    val searchFiltered = if (searchQuery.isBlank()) {
        categoryFiltered
    } else {
        val normalizedQuery = searchQuery.stripAccents()
        categoryFiltered.filter { product ->
            product.name.stripAccents().contains(normalizedQuery) ||
                product.sku.stripAccents().contains(normalizedQuery) ||
                product.variants.any { it.stripAccents().contains(normalizedQuery) }
        }
    }

    return when (sortOption) {
        ProductSortOption.NEWEST -> searchFiltered.sortedByDescending { it.createdAt }
        ProductSortOption.NAME_ASC -> searchFiltered.sortedBy { it.name.stripAccents() }
        ProductSortOption.PRICE_ASC -> searchFiltered.sortedBy { it.price }
        ProductSortOption.PRICE_DESC -> searchFiltered.sortedByDescending { it.price }
        ProductSortOption.MISSING_IMAGE -> searchFiltered.sortedWith(
            compareByDescending<Product> { it.image.isBlank() }.thenByDescending { it.createdAt }
        )
        ProductSortOption.PAUSED_FIRST -> searchFiltered.sortedWith(
            compareByDescending<Product> { it.paused }.thenByDescending { it.createdAt }
        )
    }
}

private val TextShadow = Shadow(color = Color.Black.copy(alpha = 0.28f), offset = Offset(0f, 2f), blurRadius = 4f)

private fun String.stripAccents(): String {
    val normalized = Normalizer.normalize(this, Normalizer.Form.NFD)
    return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").lowercase()
}

@Composable
fun ShimmerProductCard() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alphaAnim by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "alpha"
    )

    Box(modifier = Modifier.fillMaxWidth().alpha(alphaAnim).glassBackground()) {
        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(84.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.25f)))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.width(62.dp).height(13.dp).clip(PillShape).background(Color.White.copy(alpha = 0.3f)))
                Box(modifier = Modifier.fillMaxWidth(0.7f).height(17.dp).clip(PillShape).background(Color.White.copy(alpha = 0.4f)))
                Box(modifier = Modifier.width(76.dp).height(16.dp).clip(PillShape).background(Color.White.copy(alpha = 0.3f)))
            }
        }
    }
}
