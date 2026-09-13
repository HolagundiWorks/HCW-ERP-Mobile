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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.PaymentVoucher
import com.example.ui.ErpViewModel
import com.example.ui.components.CarbonPrimaryButton
import com.example.ui.components.CarbonSecondaryButton
import com.example.ui.components.CarbonSectionHeader
import com.example.ui.components.CarbonTag
import com.example.ui.components.CarbonTagType
import com.example.ui.components.CarbonTile
import com.example.ui.theme.CarbonBlue60
import com.example.ui.theme.CarbonBlue70
import com.example.ui.theme.CarbonGray10
import com.example.ui.theme.CarbonGray100
import com.example.ui.theme.CarbonGray20
import com.example.ui.theme.CarbonGray60
import com.example.ui.theme.CarbonGreen50
import com.example.ui.theme.CarbonOrange40
import com.example.ui.theme.CarbonRed60
import com.example.ui.theme.CarbonWhite

@Composable
fun PartiesScreen(
    viewModel: ErpViewModel,
    modifier: Modifier = Modifier
) {
    val parties by viewModel.allParties.collectAsState()
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    var partyForVoucher by remember { mutableStateOf<Party?>(null) }
    var showAddPartyDialog by remember { mutableStateOf(false) }

    val filteredParties = parties.filter { p ->
        val matchesTab = when (selectedTabIndex) {
            1 -> p.partyType == "CUSTOMER"
            2 -> p.partyType == "SUPPLIER"
            else -> true
        }
        val matchesSearch = p.name.contains(searchQuery, ignoreCase = true) ||
                p.phone.contains(searchQuery, ignoreCase = true) ||
                p.gstin.contains(searchQuery, ignoreCase = true)
        matchesTab && matchesSearch
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CarbonGray10,
        floatingActionButton = {
            Box(
                modifier = Modifier
                    .background(CarbonBlue60, RectangleShape)
                    .clickable { showAddPartyDialog = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = "Add Party", tint = CarbonWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ADD PARTY", color = CarbonWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.5.sp)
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

            CarbonSectionHeader(
                title = "Wholesale Bahi Khata & Ledger",
                subtitle = "Sundry Debtors (Retailers) & Sundry Creditors (Millers)"
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Search input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search party by firm name, phone, or GSTIN...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarbonGray60) },
                singleLine = true,
                shape = RectangleShape
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Carbon Content Switcher (Segmented Tabs)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, CarbonGray20), RectangleShape)
                    .background(CarbonWhite, RectangleShape)
            ) {
                val tabs = listOf("ALL ACCOUNTS", "DEBTORS (KIRANA)", "CREDITORS (MILLS)")
                tabs.forEachIndexed { index, title ->
                    val isSelected = selectedTabIndex == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (isSelected) CarbonGray100 else CarbonWhite, RectangleShape)
                            .clickable { selectedTabIndex = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) CarbonWhite else CarbonGray60,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredParties, key = { it.id }) { party ->
                    CarbonPartyTile(
                        party = party,
                        onRecordPayment = { partyForVoucher = party }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }

    // Payment Voucher Dialog
    partyForVoucher?.let { party ->
        CarbonPaymentVoucherDialog(
            party = party,
            onDismiss = { partyForVoucher = null },
            onSave = { voucher ->
                viewModel.recordPaymentVoucher(voucher)
                partyForVoucher = null
            }
        )
    }

    // Add Party Dialog
    if (showAddPartyDialog) {
        CarbonAddPartyDialog(
            onDismiss = { showAddPartyDialog = false },
            onAdd = { newParty ->
                viewModel.addNewParty(newParty)
                showAddPartyDialog = false
            }
        )
    }
}

@Composable
fun CarbonPartyTile(
    party: Party,
    onRecordPayment: () -> Unit
) {
    val isCustomer = party.partyType == "CUSTOMER"
    val hasDues = if (isCustomer) party.outstandingBalance > 0 else party.outstandingBalance < 0

    CarbonTile(
        accentColor = if (hasDues) CarbonOrange40 else null
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CarbonTag(
                            text = if (isCustomer) "SUNDRY DEBTOR" else "SUNDRY CREDITOR",
                            type = if (isCustomer) CarbonTagType.BLUE else CarbonTagType.ORANGE
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = party.phone,
                            fontSize = 11.sp,
                            color = CarbonGray60,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = party.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = CarbonGray100
                    )
                    if (party.gstin.isNotEmpty()) {
                        Text(
                            text = "GSTIN: ${party.gstin} • STATE: ${party.stateCode}",
                            fontSize = 11.sp,
                            color = CarbonGray60,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                CarbonTag(
                    text = if (isCustomer) {
                        if (party.outstandingBalance > 0) "₹${"%,.0f".format(party.outstandingBalance)} DUE" else "SETTLED"
                    } else {
                        if (party.outstandingBalance < 0) "₹${"%,.0f".format(Math.abs(party.outstandingBalance))} PAYABLE" else "SETTLED"
                    },
                    type = if (hasDues) CarbonTagType.RED else CarbonTagType.GREEN
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CREDIT LIMIT: ₹${"%,.0f".format(party.creditLimit)}",
                    fontSize = 10.sp,
                    color = CarbonGray60,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                CarbonSecondaryButton(
                    text = if (isCustomer) "RECORD RECEIPT" else "RECORD PAYMENT",
                    onClick = onRecordPayment,
                    icon = Icons.Default.ReceiptLong
                )
            }
        }
    }
}

@Composable
fun CarbonPaymentVoucherDialog(
    party: Party,
    onDismiss: () -> Unit,
    onSave: (PaymentVoucher) -> Unit
) {
    val isCustomer = party.partyType == "CUSTOMER"
    var amountText by remember {
        mutableStateOf(
            if (party.outstandingBalance != 0.0) Math.abs(party.outstandingBalance).toString() else "5000"
        )
    }
    var paymentMode by remember { mutableStateOf("UPI") }
    var refNo by remember { mutableStateOf("UTR-${System.currentTimeMillis() % 10000}") }
    var notes by remember { mutableStateOf("Khata balance settlement") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = CarbonWhite,
        title = {
            Column {
                Text(
                    text = if (isCustomer) "RECEIVE CUSTOMER PAYMENT" else "SUPPLIER PAYMENT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CarbonGray60,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = party.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = CarbonGray100
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ledger Balance: ₹${"%,.0f".format(Math.abs(party.outstandingBalance))}",
                    fontSize = 12.sp,
                    color = CarbonGray60,
                    fontFamily = FontFamily.Monospace
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Voucher Amount (₹)") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("SETTLEMENT CHANNEL:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CarbonGray60)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("UPI", "CASH", "BANK", "CHEQUE").forEach { mode ->
                        val isSelected = paymentMode == mode
                        Box(
                            modifier = Modifier
                                .background(if (isSelected) CarbonGray100 else CarbonWhite, RectangleShape)
                                .border(BorderStroke(1.dp, if (isSelected) CarbonGray100 else CarbonGray20), RectangleShape)
                                .clickable { paymentMode = mode }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = mode,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) CarbonWhite else CarbonGray100
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = refNo,
                    onValueChange = { refNo = it },
                    label = { Text("UTR / Cheque Number") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Ledger Remark") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            CarbonPrimaryButton(
                text = "RECORD VOUCHER",
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onSave(
                            PaymentVoucher(
                                voucherNumber = "VOUCH-${System.currentTimeMillis() % 10000}",
                                partyId = party.id,
                                partyName = party.name,
                                voucherType = if (isCustomer) "RECEIPT" else "PAYMENT",
                                amount = amt,
                                paymentMode = paymentMode,
                                referenceNo = refNo,
                                notes = notes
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

@Composable
fun CarbonAddPartyDialog(
    onDismiss: () -> Unit,
    onAdd: (Party) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var partyType by remember { mutableStateOf("CUSTOMER") }
    var phone by remember { mutableStateOf("+91 ") }
    var gstin by remember { mutableStateOf("") }
    var stateCode by remember { mutableStateOf("29") }
    var address by remember { mutableStateOf("") }
    var creditLimitText by remember { mutableStateOf("50000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = CarbonWhite,
        title = {
            Text("NEW WHOLESALE PARTY", fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.5.sp)
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (partyType == "CUSTOMER") CarbonBlue60 else CarbonWhite, RectangleShape)
                                .border(BorderStroke(1.dp, if (partyType == "CUSTOMER") CarbonBlue60 else CarbonGray20), RectangleShape)
                                .clickable { partyType = "CUSTOMER" }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("CUSTOMER (KIRANA)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (partyType == "CUSTOMER") CarbonWhite else CarbonGray100)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (partyType == "SUPPLIER") CarbonBlue60 else CarbonWhite, RectangleShape)
                                .border(BorderStroke(1.dp, if (partyType == "SUPPLIER") CarbonBlue60 else CarbonGray20), RectangleShape)
                                .clickable { partyType = "SUPPLIER" }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("SUPPLIER (MILL)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (partyType == "SUPPLIER") CarbonWhite else CarbonGray100)
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Firm / Trader Name") },
                        shape = RectangleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Contact Phone") },
                        shape = RectangleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gstin,
                            onValueChange = { gstin = it },
                            label = { Text("GSTIN") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = stateCode,
                            onValueChange = { stateCode = it },
                            label = { Text("State Code") },
                            shape = RectangleShape,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Bazaar / APMC Yard Address") },
                        shape = RectangleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = creditLimitText,
                        onValueChange = { creditLimitText = it },
                        label = { Text("Credit Limit (₹)") },
                        shape = RectangleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            CarbonPrimaryButton(
                text = "SAVE PARTY",
                onClick = {
                    if (name.isNotEmpty()) {
                        val limit = creditLimitText.toDoubleOrNull() ?: 50000.0
                        onAdd(
                            Party(
                                name = name,
                                partyType = partyType,
                                phone = phone,
                                gstin = gstin,
                                stateCode = stateCode,
                                address = address,
                                creditLimit = limit,
                                outstandingBalance = 0.0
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
