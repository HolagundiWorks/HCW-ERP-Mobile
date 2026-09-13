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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.ui.ErpViewModel
import com.example.ui.components.CarbonPrimaryButton
import com.example.ui.components.CarbonSectionHeader
import com.example.ui.components.CarbonTag
import com.example.ui.components.CarbonTagType
import com.example.ui.components.CarbonTile
import com.example.ui.theme.CarbonBlue10
import com.example.ui.theme.CarbonBlue60
import com.example.ui.theme.CarbonBlue70
import com.example.ui.theme.CarbonGray10
import com.example.ui.theme.CarbonGray100
import com.example.ui.theme.CarbonGray20
import com.example.ui.theme.CarbonGray50
import com.example.ui.theme.CarbonGray60
import com.example.ui.theme.CarbonGreen50
import com.example.ui.theme.CarbonRed60
import com.example.ui.theme.CarbonWhite

@Composable
fun BillingScreen(
    viewModel: ErpViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.allProducts.collectAsState()
    val parties by viewModel.allParties.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val selectedParty by viewModel.selectedParty.collectAsState()
    val isInterstate by viewModel.isInterstateSupply.collectAsState()
    val paymentMode by viewModel.paymentMode.collectAsState()

    var partyMenuExpanded by remember { mutableStateOf(false) }
    var productMenuExpanded by remember { mutableStateOf(false) }
    var selectedProductToAdd by remember { mutableStateOf<Product?>(null) }
    var addQtyText by remember { mutableStateOf("5") }

    var lastGeneratedInvoiceNo by remember { mutableStateOf<String?>(null) }

    val customerParties = parties.filter { it.partyType == "CUSTOMER" }

    // Tax Computations
    val taxableSubtotal = cartItems.sumOf { it.taxableAmount }
    val totalGst = cartItems.sumOf { it.gstAmount }
    val cgst = if (!isInterstate) totalGst / 2.0 else 0.0
    val sgst = if (!isInterstate) totalGst / 2.0 else 0.0
    val igst = if (isInterstate) totalGst else 0.0
    val rawGrandTotal = taxableSubtotal + cgst + sgst + igst
    val grandTotalRounded = Math.round(rawGrandTotal).toDouble()
    val roundOff = grandTotalRounded - rawGrandTotal

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            CarbonSectionHeader(
                title = "B2B Wholesale GST Billing POS",
                subtitle = "Fast terminal order entry with real-time stock deduction",
                action = {
                    if (cartItems.isNotEmpty()) {
                        TextButton(
                            onClick = { viewModel.clearCart() },
                            shape = RectangleShape
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = null, tint = CarbonRed60, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("CLEAR BILL", color = CarbonRed60, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )
        }

        // Party Selector Tile
        item {
            CarbonTile {
                Column {
                    Text(
                        text = "BILLED TO PARTY (SUNDRY DEBTOR):",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CarbonGray60,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CarbonGray10, RectangleShape)
                                .border(BorderStroke(1.dp, CarbonGray20), RectangleShape)
                                .clickable { partyMenuExpanded = true }
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = selectedParty?.name ?: "Walk-in Wholesale Cash Buyer",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CarbonGray100
                                    )
                                    Text(
                                        text = selectedParty?.let { "GSTIN: ${it.gstin.ifEmpty { "Unregistered" }} • State: ${it.stateCode}" }
                                            ?: "Direct Wholesale Cash Counter",
                                        fontSize = 11.sp,
                                        color = CarbonGray60,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = CarbonGray100)
                            }
                        }

                        DropdownMenu(
                            expanded = partyMenuExpanded,
                            onDismissRequest = { partyMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Walk-in Wholesale Cash Buyer") },
                                onClick = {
                                    viewModel.selectParty(null)
                                    partyMenuExpanded = false
                                }
                            )
                            customerParties.forEach { party ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(party.name, fontWeight = FontWeight.Bold)
                                            Text("GSTIN: ${party.gstin} • State: ${party.stateCode}", fontSize = 11.sp, color = CarbonGray60)
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectParty(party)
                                        partyMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Supply Type Toggle (Intra-state vs Inter-state)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TAX SUPPLY JURISDICTION:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CarbonGray60)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .background(if (!isInterstate) CarbonBlue60 else CarbonWhite, RectangleShape)
                                    .border(BorderStroke(1.dp, if (!isInterstate) CarbonBlue60 else CarbonGray20), RectangleShape)
                                    .clickable { viewModel.setInterstateSupply(false) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "INTRA (CGST+SGST)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isInterstate) CarbonWhite else CarbonGray100
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .background(if (isInterstate) CarbonBlue60 else CarbonWhite, RectangleShape)
                                    .border(BorderStroke(1.dp, if (isInterstate) CarbonBlue60 else CarbonGray20), RectangleShape)
                                    .clickable { viewModel.setInterstateSupply(true) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "INTER (IGST)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isInterstate) CarbonWhite else CarbonGray100
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Item Add Tile
        item {
            CarbonTile {
                Column {
                    Text(
                        text = "ADD PRODUCT FROM LIVE GODOWN:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CarbonGray60,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CarbonGray10, RectangleShape)
                                .border(BorderStroke(1.dp, CarbonGray20), RectangleShape)
                                .clickable { productMenuExpanded = true }
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedProductToAdd?.let {
                                        "${it.name} (₹${it.wholesalePrice}/${it.unit} • Godown Stock: ${it.currentStock})"
                                    } ?: "Select wholesale product...",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selectedProductToAdd != null) CarbonGray100 else CarbonGray50
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = CarbonGray100)
                            }
                        }

                        DropdownMenu(
                            expanded = productMenuExpanded,
                            onDismissRequest = { productMenuExpanded = false }
                        ) {
                            products.forEach { prod ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(prod.name, fontWeight = FontWeight.Bold)
                                            Text("Rate: ₹${prod.wholesalePrice}/${prod.unit} • Godown Stock: ${prod.currentStock} • GST: ${prod.gstRate}%", fontSize = 11.sp, color = CarbonGray60)
                                        }
                                    },
                                    onClick = {
                                        selectedProductToAdd = prod
                                        productMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = addQtyText,
                            onValueChange = { addQtyText = it },
                            label = { Text("Quantity (${selectedProductToAdd?.unit ?: "Units"})") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RectangleShape
                        )
                        CarbonPrimaryButton(
                            text = "+ ADD LINE",
                            onClick = {
                                val prod = selectedProductToAdd
                                val qty = addQtyText.toDoubleOrNull() ?: 1.0
                                if (prod != null && qty > 0.0) {
                                    viewModel.addItemToCart(prod, qty)
                                    selectedProductToAdd = null
                                    addQtyText = "5"
                                }
                            },
                            enabled = selectedProductToAdd != null,
                            icon = Icons.Default.Add
                        )
                    }
                }
            }
        }

        // Carbon Data Table: Line Items
        item {
            Text(
                text = "INVOICE LINE ITEMS (${cartItems.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = CarbonGray60,
                letterSpacing = 0.5.sp
            )
        }

        if (cartItems.isEmpty()) {
            item {
                CarbonTile {
                    Text(
                        text = "No line items added yet. Select a product above to add to wholesale invoice.",
                        fontSize = 12.sp,
                        color = CarbonGray60
                    )
                }
            }
        } else {
            itemsIndexed(cartItems) { index, item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonWhite, RectangleShape)
                        .border(BorderStroke(1.dp, CarbonGray20), RectangleShape)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.product.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = CarbonGray100
                            )
                            Text(
                                text = "HSN ${item.product.hsnCode} • ${item.quantity} ${item.product.unit} @ ₹${item.unitPrice}/${item.product.unit}",
                                fontSize = 12.sp,
                                color = CarbonGray60
                            )
                            Text(
                                text = "Taxable: ₹${"%.2f".format(item.taxableAmount)} | GST (${item.gstRate}%): ₹${"%.2f".format(item.gstAmount)}",
                                fontSize = 11.sp,
                                color = CarbonBlue70,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "₹${"%.2f".format(item.totalAmount)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = CarbonGray100,
                                fontFamily = FontFamily.Monospace
                            )
                            IconButton(onClick = { viewModel.removeCartItem(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = CarbonRed60, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Carbon GST Summary Calculation Tile
        if (cartItems.isNotEmpty()) {
            item {
                CarbonTile(accentColor = CarbonBlue60) {
                    Column {
                        Text(
                            text = "GST TAX CALCULATION BREAKDOWN",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = CarbonBlue70,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        CarbonSummaryRow("TAXABLE AMOUNT", "₹${"%.2f".format(taxableSubtotal)}")
                        if (!isInterstate) {
                            CarbonSummaryRow("CGST (CENTRAL TAX)", "₹${"%.2f".format(cgst)}")
                            CarbonSummaryRow("SGST (STATE TAX)", "₹${"%.2f".format(sgst)}")
                        } else {
                            CarbonSummaryRow("IGST (INTEGRATED TAX)", "₹${"%.2f".format(igst)}")
                        }
                        CarbonSummaryRow(
                            "ROUND OFF",
                            "${if (roundOff >= 0) "+₹" else "-₹"}${"%.2f".format(Math.abs(roundOff))}"
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = CarbonGray20)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("GRAND TOTAL", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CarbonGray100)
                            Text(
                                "₹${"%,.2f".format(grandTotalRounded)}",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = CarbonBlue60,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text("SETTLEMENT TERMS:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CarbonGray60)
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("CREDIT", "CASH", "UPI", "NEFT").forEach { mode ->
                                val isSelected = paymentMode == mode
                                Box(
                                    modifier = Modifier
                                        .background(if (isSelected) CarbonGray100 else CarbonWhite, RectangleShape)
                                        .border(BorderStroke(1.dp, if (isSelected) CarbonGray100 else CarbonGray20), RectangleShape)
                                        .clickable { viewModel.setPaymentMode(mode) }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = when (mode) {
                                            "CREDIT" -> "KHATA (UDHAAR)"
                                            "CASH" -> "CASH"
                                            "UPI" -> "UPI QR"
                                            else -> "NEFT/BANK"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) CarbonWhite else CarbonGray100
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        CarbonPrimaryButton(
                            text = "GENERATE & BROADCAST INVOICE",
                            onClick = {
                                viewModel.createWholesaleInvoice { invNo ->
                                    lastGeneratedInvoiceNo = invNo
                                }
                            },
                            icon = Icons.Default.Receipt,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    // Success Invoice Modal (Carbon Dialog)
    lastGeneratedInvoiceNo?.let { invNo ->
        AlertDialog(
            onDismissRequest = { lastGeneratedInvoiceNo = null },
            shape = RectangleShape,
            containerColor = CarbonWhite,
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CarbonGreen50, modifier = Modifier.size(36.dp)) },
            title = {
                Text(
                    text = "INVOICE #$invNo GENERATED",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 0.5.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Decremented inventory atomically from local Room database.")
                    Text("• Broadcasted in real-time across connected LAN terminals & PC browsers.")
                    Text("• Updated Sundry Debtor's Bahi Khata ledger balance.")
                }
            },
            confirmButton = {
                CarbonPrimaryButton(
                    text = "DISMISS",
                    onClick = { lastGeneratedInvoiceNo = null }
                )
            }
        )
    }
}

@Composable
fun CarbonSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = CarbonGray60)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CarbonGray100, fontFamily = FontFamily.Monospace)
    }
}
