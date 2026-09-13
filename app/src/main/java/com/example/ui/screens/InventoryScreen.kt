package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Product
import com.example.ui.AppTab
import com.example.ui.ErpViewModel
import com.example.ui.components.CarbonPrimaryButton
import com.example.ui.components.CarbonSecondaryButton
import com.example.ui.components.CarbonTag
import com.example.ui.components.CarbonTagType
import com.example.ui.components.CarbonTile
import com.example.ui.theme.CarbonBlue10
import com.example.ui.theme.CarbonBlue60
import com.example.ui.theme.CarbonGray10
import com.example.ui.theme.CarbonGray100
import com.example.ui.theme.CarbonGray20
import com.example.ui.theme.CarbonGray50
import com.example.ui.theme.CarbonGray60
import com.example.ui.theme.CarbonGray80
import com.example.ui.theme.CarbonGreen50
import com.example.ui.theme.CarbonRed60
import com.example.ui.theme.CarbonWhite

@Composable
fun InventoryScreen(
    viewModel: ErpViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.allProducts.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    var productToAdjust by remember { mutableStateOf<Product?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val categories = listOf("All", "Grains & Pulses", "Flour & Atta", "Edible Oils", "Spices & Condiments", "Sugar & Jaggery")

    val filteredProducts = products.filter { product ->
        val matchesSearch = product.name.contains(searchQuery, ignoreCase = true) ||
                product.code.contains(searchQuery, ignoreCase = true) ||
                product.hsnCode.contains(searchQuery, ignoreCase = true)
        val matchesCat = selectedCategory == "All" || product.category.equals(selectedCategory, ignoreCase = true)
        matchesSearch && matchesCat
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CarbonGray10,
        floatingActionButton = {
            // Carbon rectangular action button
            Box(
                modifier = Modifier
                    .background(CarbonBlue60, RectangleShape)
                    .clickable { showAddDialog = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = "New Product", tint = CarbonWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NEW PRODUCT",
                        color = CarbonWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Carbon Search Field (Square, Gray 10 background with 1px border)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search catalog by SKU, name, or HSN code...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarbonGray60) },
                singleLine = true,
                shape = RectangleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CarbonWhite,
                    unfocusedContainerColor = CarbonWhite,
                    focusedBorderColor = CarbonBlue60,
                    unfocusedBorderColor = CarbonGray20
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Carbon Category Filter Chips (Sharp rectangles)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { cat ->
                    val isSelected = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .background(if (isSelected) CarbonGray100 else CarbonWhite, RectangleShape)
                            .border(BorderStroke(1.dp, if (isSelected) CarbonGray100 else CarbonGray20), RectangleShape)
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cat.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) CarbonWhite else CarbonGray60,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CATALOG ITEMS (${filteredProducts.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CarbonGray60,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "REAL-TIME SYNC",
                    fontSize = 10.sp,
                    color = CarbonGreen50,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredProducts, key = { it.id }) { product ->
                    CarbonProductTile(
                        product = product,
                        onAdjustStock = { productToAdjust = product },
                        onAddToBill = {
                            viewModel.addItemToCart(product, 5.0)
                            viewModel.selectTab(AppTab.BILLING)
                        }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }

    // Adjust Stock Dialog
    productToAdjust?.let { prod ->
        CarbonStockAdjustDialog(
            product = prod,
            onDismiss = { productToAdjust = null },
            onConfirm = { delta, reason ->
                viewModel.adjustProductStock(prod.id, delta, reason)
                productToAdjust = null
            }
        )
    }

    // Add Product Dialog
    if (showAddDialog) {
        CarbonAddProductDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { newProd ->
                viewModel.addNewProduct(newProd)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun CarbonProductTile(
    product: Product,
    onAdjustStock: () -> Unit,
    onAddToBill: () -> Unit
) {
    val isLowStock = product.currentStock <= product.reorderLevel

    CarbonTile(
        accentColor = if (isLowStock) CarbonRed60 else null
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CarbonTag(text = product.code, type = CarbonTagType.GRAY)
                        Spacer(modifier = Modifier.width(6.dp))
                        CarbonTag(text = "HSN ${product.hsnCode}", type = CarbonTagType.PURPLE)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = product.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = CarbonGray100
                    )
                    Text(
                        text = "${product.category} • ${product.godownLocation}",
                        fontSize = 12.sp,
                        color = CarbonGray60
                    )
                }

                // Current stock status
                CarbonTag(
                    text = "${product.currentStock} ${product.unit.uppercase()}",
                    type = if (isLowStock) CarbonTagType.RED else CarbonTagType.GREEN
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pricing details data strip (Carbon Data Row)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarbonGray10, RectangleShape)
                    .border(BorderStroke(1.dp, CarbonGray20), RectangleShape)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("WHOLESALE RATE", fontSize = 9.sp, color = CarbonGray60, fontWeight = FontWeight.Bold)
                        Text("₹${"%.2f".format(product.wholesalePrice)} / ${product.unit}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CarbonGray100, fontFamily = FontFamily.Monospace)
                    }
                    Column {
                        Text("MRP", fontSize = 9.sp, color = CarbonGray60, fontWeight = FontWeight.Bold)
                        Text("₹${"%.2f".format(product.mrp)}", fontSize = 13.sp, color = CarbonGray100, fontFamily = FontFamily.Monospace)
                    }
                    Column {
                        Text("GST SLAB", fontSize = 9.sp, color = CarbonGray60, fontWeight = FontWeight.Bold)
                        Text("${product.gstRate}%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CarbonBlue60, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action buttons (Carbon primary & secondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CarbonSecondaryButton(
                    text = "Adjust Stock",
                    onClick = onAdjustStock,
                    icon = Icons.Default.Edit,
                    modifier = Modifier.weight(1f)
                )
                CarbonPrimaryButton(
                    text = "+ Add to Bill",
                    onClick = onAddToBill,
                    icon = Icons.Default.ShoppingCart,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CarbonStockAdjustDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var deltaText by remember { mutableStateOf("10") }
    var reason by remember { mutableStateOf("Truck Arrival / Mill Purchase") }
    var isAddition by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = CarbonWhite,
        title = {
            Column {
                Text(
                    text = "STOCK ADJUSTMENT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CarbonGray60,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = CarbonGray100
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current Godown Stock: ${product.currentStock} ${product.unit}",
                    fontSize = 12.sp,
                    color = CarbonGray60,
                    fontFamily = FontFamily.Monospace
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .background(if (isAddition) CarbonBlue60 else CarbonWhite, RectangleShape)
                            .border(BorderStroke(1.dp, if (isAddition) CarbonBlue60 else CarbonGray20), RectangleShape)
                            .clickable { isAddition = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+ STOCK IN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isAddition) CarbonWhite else CarbonGray100
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(if (!isAddition) CarbonRed60 else CarbonWhite, RectangleShape)
                            .border(BorderStroke(1.dp, if (!isAddition) CarbonRed60 else CarbonGray20), RectangleShape)
                            .clickable { isAddition = false }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "- STOCK OUT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isAddition) CarbonWhite else CarbonGray100
                        )
                    }
                }

                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { deltaText = it },
                    label = { Text("Quantity (${product.unit})") },
                    singleLine = true,
                    shape = RectangleShape,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Adjustment Reason / Source") },
                    singleLine = true,
                    shape = RectangleShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            CarbonPrimaryButton(
                text = "SAVE ADJUSTMENT",
                onClick = {
                    val qty = deltaText.toDoubleOrNull() ?: 0.0
                    val finalDelta = if (isAddition) qty else -qty
                    onConfirm(finalDelta, reason)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RectangleShape) {
                Text("Cancel", color = CarbonGray60)
            }
        }
    )
}

@Composable
fun CarbonAddProductDialog(
    onDismiss: () -> Unit,
    onAdd: (Product) -> Unit
) {
    var code by remember { mutableStateOf("SKU-${System.currentTimeMillis() % 1000}") }
    var name by remember { mutableStateOf("") }
    var hsnCode by remember { mutableStateOf("1006") }
    var category by remember { mutableStateOf("Grains & Pulses") }
    var unit by remember { mutableStateOf("Bags") }
    var wholesalePriceText by remember { mutableStateOf("") }
    var mrpText by remember { mutableStateOf("") }
    var gstRateText by remember { mutableStateOf("5") }
    var initialStockText by remember { mutableStateOf("50") }
    var godownLocation by remember { mutableStateOf("Godown-A") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = CarbonWhite,
        title = {
            Text("NEW WHOLESALE PRODUCT", fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.5.sp)
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Product Name") },
                        shape = RectangleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it },
                            label = { Text("SKU / Barcode") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = hsnCode,
                            onValueChange = { hsnCode = it },
                            label = { Text("HSN Code") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("Category") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wholesalePriceText,
                            onValueChange = { wholesalePriceText = it },
                            label = { Text("Rate (₹)") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mrpText,
                            onValueChange = { mrpText = it },
                            label = { Text("MRP (₹)") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gstRateText,
                            onValueChange = { gstRateText = it },
                            label = { Text("GST %") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = initialStockText,
                            onValueChange = { initialStockText = it },
                            label = { Text("Initial Stock") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = godownLocation,
                        onValueChange = { godownLocation = it },
                        label = { Text("Godown Location") },
                        shape = RectangleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            CarbonPrimaryButton(
                text = "ADD PRODUCT",
                onClick = {
                    if (name.isNotEmpty()) {
                        val rate = wholesalePriceText.toDoubleOrNull() ?: 1000.0
                        val mrp = mrpText.toDoubleOrNull() ?: (rate * 1.15)
                        val gst = gstRateText.toDoubleOrNull() ?: 5.0
                        val stock = initialStockText.toDoubleOrNull() ?: 0.0

                        onAdd(
                            Product(
                                code = code,
                                name = name,
                                hsnCode = hsnCode,
                                category = category,
                                unit = unit,
                                purchasePrice = rate * 0.9,
                                wholesalePrice = rate,
                                mrp = mrp,
                                gstRate = gst,
                                currentStock = stock,
                                godownLocation = godownLocation
                            )
                        )
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RectangleShape) {
                Text("Cancel", color = CarbonGray60)
            }
        }
    )
}
