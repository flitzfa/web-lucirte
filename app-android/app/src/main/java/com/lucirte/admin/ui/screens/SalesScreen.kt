package com.lucirte.admin.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lucirte.admin.data.Sale
import com.lucirte.admin.data.SaleStatus
import com.lucirte.admin.ui.theme.GlassCardShape
import com.lucirte.admin.ui.theme.InkEspresso
import com.lucirte.admin.ui.theme.LineDivider
import com.lucirte.admin.ui.theme.PetalSurfaceVariant
import com.lucirte.admin.ui.theme.PillShape
import com.lucirte.admin.ui.theme.PorcelainBackground
import com.lucirte.admin.ui.theme.RosewoodDark
import com.lucirte.admin.ui.theme.RosewoodPrimary
import com.lucirte.admin.ui.theme.SoftInkPlum
import com.lucirte.admin.ui.theme.SuccessSage
import com.lucirte.admin.ui.theme.WhatsAppGreen
import com.lucirte.admin.ui.theme.glassBackground
import com.lucirte.admin.ui.theme.pressScale
import com.lucirte.admin.ui.viewmodel.SaleViewModel
import java.text.Normalizer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val saleWholeCurrency: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "AR")).apply {
    maximumFractionDigits = 0
}
private val saleDecimalCurrency: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "AR")).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}

internal fun formatSaleCurrency(amount: Double): String =
    if (amount % 1.0 == 0.0) saleWholeCurrency.format(amount) else saleDecimalCurrency.format(amount)

private val saleDateFormat = SimpleDateFormat("dd/MM HH:mm", Locale("es", "AR"))
private val monthLabelFormat = SimpleDateFormat("MMM yyyy", Locale("es", "AR"))

private enum class SaleFilter(val label: String) {
    PENDING("Pendientes"),
    MONTH("Este mes"),
    ALL("Todas"),
    DELIVERED("Entregadas")
}

@Composable
fun SalesScreen(
    saleViewModel: SaleViewModel,
    onAddSale: () -> Unit,
    onEditSale: (String) -> Unit,
    bottomBar: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sales by saleViewModel.sales.collectAsStateWithLifecycle()
    val operationMessage by saleViewModel.operationMessage.collectAsStateWithLifecycle()
    val permissionDenied by saleViewModel.permissionDenied.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf(SaleFilter.MONTH) }
    var searchQuery by remember { mutableStateOf("") }
    var showStats by remember { mutableStateOf(false) }
    var saleToDelete by remember { mutableStateOf<Sale?>(null) }
    var selectedCustomerForHistory by remember { mutableStateOf<String?>(null) }

    var monthOffset by remember { mutableIntStateOf(0) }

    val selectedCalendar = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val selectedYear = selectedCalendar.get(Calendar.YEAR)
    val selectedMonth = selectedCalendar.get(Calendar.MONTH)
    val monthLabel = remember(selectedYear, selectedMonth) {
        monthLabelFormat.format(selectedCalendar.time)
            .replaceFirstChar { it.uppercase(Locale("es", "AR")) }
    }

    val monthSales = remember(sales, selectedYear, selectedMonth) {
        val cal = Calendar.getInstance()
        sales.filter { sale ->
            cal.timeInMillis = sale.createdAt
            cal.get(Calendar.YEAR) == selectedYear && cal.get(Calendar.MONTH) == selectedMonth
        }
    }

    val todayTotal = remember(sales) {
        val today = Calendar.getInstance()
        val cal = Calendar.getInstance()
        sales.filter { sale ->
            cal.timeInMillis = sale.createdAt
            cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        }.sumOf { it.total }
    }

    val monthTotal = remember(monthSales) { monthSales.sumOf { it.total } }
    val monthSalesWithCost = remember(monthSales) { monthSales.filter { it.hasCostData } }
    val monthCost = remember(monthSalesWithCost) { monthSalesWithCost.sumOf { it.totalCost } }
    val monthProfit = remember(monthSalesWithCost) { monthSalesWithCost.sumOf { it.estimatedProfit } }
    val pendingSales = remember(sales) { sales.filter { it.status != SaleStatus.DELIVERED } }
    val pendingToCollect = remember(sales) { sales.sumOf { it.remainingAmount } }

    val paymentBreakdown = remember(monthSales) {
        monthSales.groupBy { it.paymentMethod.ifBlank { "Otro" } }
            .mapValues { (_, list) -> list.sumOf { it.total } }
            .entries
            .sortedByDescending { it.value }
    }

    val topProducts = remember(monthSales) {
        monthSales.flatMap { it.items }
            .groupBy { it.productName.ifBlank { "Producto" } }
            .map { (name, items) ->
                Triple(name, items.sumOf { it.quantity }, items.sumOf { it.subtotal })
            }
            .sortedByDescending { it.second }
            .take(5)
    }

    val filteredSales = remember(sales, monthSales, selectedFilter, searchQuery) {
        val base = when (selectedFilter) {
            SaleFilter.PENDING -> sales.filter { it.status != SaleStatus.DELIVERED }
            SaleFilter.MONTH -> monthSales
            SaleFilter.ALL -> sales
            SaleFilter.DELIVERED -> sales.filter { it.status == SaleStatus.DELIVERED }
        }
        val query = searchQuery.normalizeSaleSearch()
        if (query.isBlank()) {
            base
        } else {
            base.filter { sale ->
                sale.customerName.normalizeSaleSearch().contains(query) ||
                    sale.customerContact.normalizeSaleSearch().contains(query) ||
                    sale.notes.normalizeSaleSearch().contains(query) ||
                    sale.items.any {
                        it.productName.normalizeSaleSearch().contains(query) ||
                            it.variant.normalizeSaleSearch().contains(query)
                    }
            }
        }
    }

    LaunchedEffect(operationMessage) {
        operationMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            saleViewModel.clearOperationMessage()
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
                        text = "Ventas",
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = InkEspresso
                    )
                    Text(
                        text = "${monthSales.size} ${if (monthSales.size == 1) "venta" else "ventas"} en $monthLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftInkPlum.copy(alpha = 0.85f)
                    )
                }

                Surface(
                    shape = PillShape,
                    color = Color.White.copy(alpha = 0.88f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = { monthOffset -= 1 },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Mes anterior",
                                tint = RosewoodPrimary
                            )
                        }
                        Text(
                            text = monthLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkEspresso,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        IconButton(
                            onClick = { if (monthOffset < 0) monthOffset += 1 },
                            enabled = monthOffset < 0,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Mes siguiente",
                                tint = if (monthOffset < 0) RosewoodPrimary else SoftInkPlum.copy(alpha = 0.28f)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = bottomBar,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddSale,
                containerColor = RosewoodPrimary,
                contentColor = Color.White,
                shape = PillShape,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Venta", fontWeight = FontWeight.Bold) },
                modifier = Modifier
                    .padding(8.dp)
                    .testTag("add_sale_fab")
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (permissionDenied) {
                item(key = "permission_banner") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Falta habilitar 'sales' en Firebase",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Publicá las nuevas firestore.rules en la consola de Firebase y tocá Reintentar.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                )
                            }
                            TextButton(onClick = { saleViewModel.reconnect() }) {
                                Text("Reintentar", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item(key = "summary_card") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(GlassCardShape)
                        .glassBackground()
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "VENDIDO EN ${monthLabel.uppercase()}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.85f),
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = formatSaleCurrency(monthTotal),
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    style = MaterialTheme.typography.headlineMedium.copy(shadow = SaleTextShadow)
                                )
                                if (monthSalesWithCost.isNotEmpty()) {
                                    val coverageSuffix = if (monthSalesWithCost.size < monthSales.size) {
                                        " (${monthSalesWithCost.size}/${monthSales.size} con costo)"
                                    } else ""
                                    Text(
                                        text = "Tu ganancia: ${formatSaleCurrency(monthProfit)}$coverageSuffix",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.95f)
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "HOY",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatSaleCurrency(todayTotal),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { selectedFilter = SaleFilter.PENDING },
                                color = Color.Black.copy(alpha = 0.2f),
                                shape = PillShape
                            ) {
                                Text(
                                    text = if (pendingSales.isEmpty()) {
                                        "Sin pedidos pendientes"
                                    } else {
                                        "${pendingSales.size} pend. · ${formatSaleCurrency(pendingToCollect)} a cobrar"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Surface(
                                onClick = { showStats = !showStats },
                                color = Color.White.copy(alpha = 0.92f),
                                shape = PillShape,
                                modifier = Modifier.testTag("toggle_sales_stats")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (showStats) "Ocultar resumen" else "Estadísticas",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RosewoodPrimary
                                    )
                                    Icon(
                                        imageVector = if (showStats) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = RosewoodPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "stats_card") {
                AnimatedVisibility(
                    visible = showStats,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                        shape = GlassCardShape,
                        border = BorderStroke(1.dp, LineDivider)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (monthSalesWithCost.isNotEmpty()) {
                                Text(
                                    text = "GANANCIA DEL MES ($monthLabel)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RosewoodPrimary,
                                    letterSpacing = 0.8.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Costo mercadería", fontSize = 11.sp, color = SoftInkPlum)
                                        Text(formatSaleCurrency(monthCost), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkEspresso)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Ganancia neta", fontSize = 11.sp, color = SoftInkPlum)
                                        Text(
                                            text = formatSaleCurrency(monthProfit),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (monthProfit >= 0.0) SuccessSage else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                HorizontalDivider(color = LineDivider)
                            }

                            Text(
                                text = "POR MEDIO DE PAGO ($monthLabel)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = RosewoodPrimary,
                                letterSpacing = 0.8.sp
                            )
                            if (paymentBreakdown.isEmpty()) {
                                Text("Todavía no hay ventas en este mes.", fontSize = 13.sp, color = SoftInkPlum)
                            } else {
                                paymentBreakdown.forEach { (method, amount) ->
                                    val fraction = if (monthTotal > 0) (amount / monthTotal).toFloat().coerceIn(0f, 1f) else 0f
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(method, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = InkEspresso)
                                            Text(formatSaleCurrency(amount), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkEspresso)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(PillShape)
                                                .background(PetalSurfaceVariant)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(fraction)
                                                    .fillMaxHeight()
                                                    .clip(PillShape)
                                                    .background(RosewoodPrimary)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = LineDivider)

                            Text(
                                text = "MÁS VENDIDOS ($monthLabel)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = RosewoodPrimary,
                                letterSpacing = 0.8.sp
                            )
                            if (topProducts.isEmpty()) {
                                Text("Sin productos vendidos en este mes.", fontSize = 13.sp, color = SoftInkPlum)
                            } else {
                                topProducts.forEachIndexed { idx, (name, qty, revenue) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${idx + 1}. $name",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = InkEspresso,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Text(
                                            text = "${qty}u · ${formatSaleCurrency(revenue)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SoftInkPlum
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Buscar clienta, producto o nota...",
                            color = InkEspresso.copy(alpha = 0.5f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = RosewoodPrimary.copy(alpha = 0.85f)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = RosewoodPrimary)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sales_search_input"),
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
            }

            item(key = "filter_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SaleFilter.entries, key = { it.name }) { filter ->
                        val isSelected = selectedFilter == filter
                        val count = when (filter) {
                            SaleFilter.PENDING -> pendingSales.size
                            SaleFilter.MONTH -> monthSales.size
                            SaleFilter.ALL -> sales.size
                            SaleFilter.DELIVERED -> sales.count { it.status == SaleStatus.DELIVERED }
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = "${filter.label.uppercase()} ($count)",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp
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
            }

            if (filteredSales.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = RosewoodPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                text = if (sales.isEmpty()) "Todavía no registraste ventas" else "Sin ventas con ese filtro",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkEspresso
                            )
                            Text(
                                text = "Tocá + Venta para anotar una nueva o pegar un pedido de WhatsApp.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftInkPlum
                            )
                        }
                    }
                }
            } else {
                items(filteredSales, key = { it.id }) { sale ->
                    SaleCard(
                        sale = sale,
                        onEdit = { onEditSale(sale.id) },
                        onOpenCustomerHistory = {
                            if (sale.customerName.isNotBlank()) {
                                selectedCustomerForHistory = sale.customerName
                            }
                        },
                        onChangeStatus = { newStatus -> saleViewModel.updateSaleStatus(sale, newStatus) },
                        onDelete = { saleToDelete = sale },
                        onOpenWhatsApp = { openCustomerWhatsApp(context, sale.customerContact) }
                    )
                }
            }
        }

        saleToDelete?.let { sale ->
            AlertDialog(
                onDismissRequest = { saleToDelete = null },
                title = { Text("¿Eliminar venta?", fontWeight = FontWeight.Bold, color = InkEspresso) },
                text = {
                    Text(
                        "¿Eliminar la venta de ${sale.customerName.ifBlank { "Clienta" }} por ${formatSaleCurrency(sale.total)}?",
                        color = SoftInkPlum
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            saleViewModel.deleteSale(sale)
                            saleToDelete = null
                        }
                    ) { Text("Eliminar", color = Color.White) }
                },
                dismissButton = {
                    TextButton(onClick = { saleToDelete = null }) {
                        Text("Cancelar", color = SoftInkPlum)
                    }
                },
                containerColor = Color.White,
                shape = GlassCardShape
            )
        }

        selectedCustomerForHistory?.let { customerName ->
            val customerSales = remember(sales, customerName) {
                sales.filter { it.customerName.equals(customerName, ignoreCase = true) }
                    .sortedByDescending { it.createdAt }
            }
            CustomerHistoryDialog(
                customerName = customerName,
                customerSales = customerSales,
                onDismiss = { selectedCustomerForHistory = null },
                onSelectSale = { saleId ->
                    selectedCustomerForHistory = null
                    onEditSale(saleId)
                },
                onOpenWhatsApp = { contact -> openCustomerWhatsApp(context, contact) }
            )
        }
    }
}

@Composable
private fun SaleCard(
    sale: Sale,
    onEdit: () -> Unit,
    onOpenCustomerHistory: () -> Unit,
    onChangeStatus: (SaleStatus) -> Unit,
    onDelete: () -> Unit,
    onOpenWhatsApp: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    var showMenu by remember { mutableStateOf(false) }

    val statusLabel = when {
        sale.isDepositOnly -> "SEÑADO"
        sale.status == SaleStatus.PENDING -> "PENDIENTE"
        sale.status == SaleStatus.PAID -> "PAGADO"
        else -> "ENTREGADO"
    }
    val statusColor = when (sale.status) {
        SaleStatus.PENDING -> RosewoodDark
        SaleStatus.PAID -> RosewoodPrimary
        SaleStatus.DELIVERED -> SuccessSage
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null) { onEdit() }
            .testTag("sale_card_${sale.id}"),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.94f)),
        shape = GlassCardShape,
        border = BorderStroke(1.dp, LineDivider)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(color = statusColor.copy(alpha = 0.14f), shape = PillShape) {
                            Text(
                                text = statusLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = saleDateFormat.format(Date(sale.createdAt)),
                            fontSize = 11.sp,
                            color = SoftInkPlum.copy(alpha = 0.8f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = sale.customerName.ifBlank { "Clienta sin nombre" },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkEspresso,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(enabled = sale.customerName.isNotBlank()) {
                            onOpenCustomerHistory()
                        }
                    )
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Acciones", tint = SoftInkPlum)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar venta", color = InkEspresso) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = RosewoodPrimary, modifier = Modifier.size(18.dp)) },
                            onClick = { showMenu = false; onEdit() }
                        )
                        if (sale.customerName.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text("Historial de clienta", color = InkEspresso) },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = RosewoodPrimary, modifier = Modifier.size(18.dp)) },
                                onClick = { showMenu = false; onOpenCustomerHistory() }
                            )
                        }
                        if (sale.customerContact.any { it.isDigit() }) {
                            DropdownMenuItem(
                                text = { Text("Abrir WhatsApp", color = InkEspresso) },
                                leadingIcon = { Icon(Icons.Default.Send, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp)) },
                                onClick = { showMenu = false; onOpenWhatsApp() }
                            )
                        }
                        if (sale.status != SaleStatus.PENDING) {
                            DropdownMenuItem(
                                text = { Text("Volver a pendiente", color = InkEspresso) },
                                onClick = { showMenu = false; onChangeStatus(SaleStatus.PENDING) }
                            )
                        }
                        HorizontalDivider(color = LineDivider)
                        DropdownMenuItem(
                            text = { Text("Eliminar", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                            onClick = { showMenu = false; onDelete() }
                        )
                    }
                }
            }

            if (sale.items.isNotEmpty()) {
                val summaryText = sale.items.joinToString(" · ") { item ->
                    val variantPart = if (item.variant.isNotBlank()) " (${item.variant})" else ""
                    "${item.quantity}x ${item.productName}$variantPart"
                }
                Text(
                    text = summaryText,
                    fontSize = 13.sp,
                    color = SoftInkPlum,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (sale.deliveryMethod.isNotBlank() || sale.notes.isNotBlank()) {
                val noteLine = listOf(sale.deliveryMethod, sale.notes).filter { it.isNotBlank() }.joinToString(" · ")
                Text(
                    text = noteLine,
                    fontSize = 11.sp,
                    color = SoftInkPlum.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatSaleCurrency(sale.total),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkEspresso
                        )
                        Surface(color = PetalSurfaceVariant, shape = PillShape) {
                            Text(
                                text = sale.paymentMethod,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SoftInkPlum,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (sale.hasCostData) {
                        val profitColor = if (sale.estimatedProfit >= 0.0) SuccessSage else MaterialTheme.colorScheme.error
                        Text(
                            text = "Ganancia: ${formatSaleCurrency(sale.estimatedProfit)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = profitColor
                        )
                    }
                    if (sale.isDepositOnly) {
                        val paidPrefix = if (sale.isTwoInstallments) "1ra cuota" else "Seña"
                        Text(
                            text = "$paidPrefix ${formatSaleCurrency(sale.effectivePaidAmount)} · Resta ${formatSaleCurrency(sale.remainingAmount)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RosewoodDark
                        )
                    }
                    sale.installmentPlanStatus()?.let { planStatus ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = if (planStatus.isOverdue) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                            } else {
                                PetalSurfaceVariant
                            },
                            shape = PillShape
                        ) {
                            Text(
                                text = planStatus.badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (planStatus.isOverdue) MaterialTheme.colorScheme.error else RosewoodDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                when (sale.status) {
                    SaleStatus.PENDING -> {
                        Button(
                            onClick = { onChangeStatus(SaleStatus.PAID) },
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RosewoodPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Marcar pagado", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    SaleStatus.PAID -> {
                        Button(
                            onClick = { onChangeStatus(SaleStatus.DELIVERED) },
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SuccessSage,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Entregado", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    SaleStatus.DELIVERED -> Unit
                }
            }
        }
    }
}

@Composable
private fun CustomerHistoryDialog(
    customerName: String,
    customerSales: List<Sale>,
    onDismiss: () -> Unit,
    onSelectSale: (String) -> Unit,
    onOpenWhatsApp: (String) -> Unit
) {
    val totalSpent = customerSales.sumOf { it.total }
    val pendingBalance = customerSales.sumOf { it.remainingAmount }
    val latestContact = customerSales.firstOrNull { it.customerContact.isNotBlank() }?.customerContact.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(customerName, fontWeight = FontWeight.Bold, color = InkEspresso, fontSize = 19.sp)
                    if (latestContact.isNotBlank()) {
                        Text(latestContact, fontSize = 12.sp, color = SoftInkPlum)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = SoftInkPlum)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PetalSurfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("COMPRAS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RosewoodPrimary)
                            Text(
                                "${customerSales.size} ${if (customerSales.size == 1) "pedido" else "pedidos"}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkEspresso
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("TOTAL HISTÓRICO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RosewoodPrimary)
                            Text(formatSaleCurrency(totalSpent), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkEspresso)
                        }
                    }
                }

                if (pendingBalance > 0.0) {
                    Surface(
                        color = RosewoodPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Saldo pendiente: ${formatSaleCurrency(pendingBalance)}",
                            color = RosewoodDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    customerSales.forEach { sale ->
                        Surface(
                            onClick = { onSelectSale(sale.id) },
                            color = Color.White,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LineDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = saleDateFormat.format(Date(sale.createdAt)),
                                        fontSize = 11.sp,
                                        color = SoftInkPlum
                                    )
                                    Text(
                                        text = formatSaleCurrency(sale.total),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkEspresso
                                    )
                                }
                                Text(
                                    text = sale.items.joinToString(" · ") { "${it.quantity}x ${it.productName}" }.ifBlank { "Sin ítems" },
                                    fontSize = 12.sp,
                                    color = SoftInkPlum,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sale.status.label} · ${sale.paymentMethod}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RosewoodPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (latestContact.any { it.isDigit() }) {
                Button(
                    onClick = { onOpenWhatsApp(latestContact) },
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                    shape = PillShape
                ) {
                    Text("Abrir WhatsApp", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = SoftInkPlum)
            }
        },
        containerColor = PorcelainBackground,
        shape = GlassCardShape
    )
}

private fun openCustomerWhatsApp(context: Context, contact: String) {
    val digits = contact.filter { it.isDigit() }
    if (digits.isBlank()) {
        Toast.makeText(context, "Esta clienta no tiene teléfono cargado", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No se pudo abrir WhatsApp", Toast.LENGTH_SHORT).show()
    }
}

private val SaleTextShadow = Shadow(color = Color.Black.copy(alpha = 0.25f), offset = Offset(0f, 2f), blurRadius = 4f)

private fun String.normalizeSaleSearch(): String {
    val normalized = Normalizer.normalize(this, Normalizer.Form.NFD)
    return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").lowercase().trim()
}
