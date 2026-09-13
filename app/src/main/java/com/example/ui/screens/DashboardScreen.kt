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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTab
import com.example.ui.ErpViewModel
import com.example.ui.components.CarbonMetricTile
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
import com.example.ui.theme.CarbonGray80
import com.example.ui.theme.CarbonGray90
import com.example.ui.theme.CarbonGreen50
import com.example.ui.theme.CarbonOrange40
import com.example.ui.theme.CarbonRed60
import com.example.ui.theme.CarbonWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: ErpViewModel,
    modifier: Modifier = Modifier
) {
    val todaySales by viewModel.todaySalesTotal.collectAsState()
    val lowStockCount by viewModel.lowStockCount.collectAsState()
    val totalReceivables by viewModel.totalCustomerReceivables.collectAsState()
    val inventoryValuation by viewModel.totalInventoryValuation.collectAsState()
    val serverRunning by viewModel.isServerRunning.collectAsState()
    val serverIp by viewModel.serverIp.collectAsState()
    val syncLogs by viewModel.syncLogs.collectAsState()
    val lowStockItems by viewModel.lowStockProducts.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Business Header Tile
        item {
            Spacer(modifier = Modifier.height(4.dp))
            CarbonTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SRI BALAJI WHOLESALE TRADERS",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CarbonGray100,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "GSTIN: 29AABCB1234F1Z9 • STATE CODE: 29 (KA)",
                            fontSize = 11.sp,
                            color = CarbonGray60,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    CarbonTag(
                        text = "GST B2B HUB",
                        type = CarbonTagType.BLUE
                    )
                }
            }
        }

        // Carbon LAN Server Status Hero Tile
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarbonGray100, RectangleShape)
                    .border(BorderStroke(1.dp, CarbonGray80), RectangleShape)
                    .clickable { viewModel.selectTab(AppTab.LAN_SYNC) }
            ) {
                // Carbon blue top accent line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(if (serverRunning) CarbonGreen50 else CarbonRed60)
                )

                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(if (serverRunning) CarbonGreen50 else CarbonRed60, RectangleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (serverRunning) "LAN SERVER ACTIVE" else "SERVER STOPPED",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (serverRunning) CarbonGreen50 else Color(0xFFFA4D56),
                                letterSpacing = 0.8.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(CarbonGray90, RectangleShape)
                                .border(BorderStroke(1.dp, CarbonGray80), RectangleShape)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "PORT :8080",
                                fontSize = 10.sp,
                                color = CarbonWhite,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (serverRunning) "http://$serverIp:8080" else "Tap to start local WiFi server",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = CarbonWhite,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Browser portal active for PC / Laptop terminals on this local Wi-Fi LAN.",
                        fontSize = 11.sp,
                        color = CarbonGray50
                    )
                }
            }
        }

        // Carbon KPI Metrics Grid (2x2)
        item {
            CarbonSectionHeader(
                title = "Wholesale Accounting & Daybook",
                subtitle = "Real-time ledger updates and valuation"
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CarbonMetricTile(
                    label = "Today's Sales",
                    value = "₹${"%,.0f".format(todaySales ?: 0.0)}",
                    subtitle = "Issued Invoices",
                    icon = Icons.Default.PointOfSale,
                    accentColor = CarbonBlue60,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(AppTab.BILLING) }
                )
                CarbonMetricTile(
                    label = "Customer Dues",
                    value = "₹${"%,.0f".format(totalReceivables ?: 0.0)}",
                    subtitle = "Sundry Debtors",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = CarbonOrange40,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(AppTab.PARTIES) }
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CarbonMetricTile(
                    label = "Stock Valuation",
                    value = "₹${"%,.0f".format(inventoryValuation ?: 0.0)}",
                    subtitle = "Godown Assets",
                    icon = Icons.Default.Store,
                    accentColor = CarbonGreen50,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(AppTab.INVENTORY) }
                )
                CarbonMetricTile(
                    label = "Reorder Alerts",
                    value = "$lowStockCount Items",
                    subtitle = if (lowStockCount > 0) "Below Safety Level" else "Stock Healthy",
                    icon = Icons.Default.Warning,
                    accentColor = if (lowStockCount > 0) CarbonRed60 else CarbonGreen50,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(AppTab.INVENTORY) }
                )
            }
        }

        // Reorder Warning if low stock items exist
        if (lowStockItems.isNotEmpty()) {
            item {
                CarbonTile(accentColor = CarbonRed60) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = CarbonRed60,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "LOW STOCK REORDER ATTENTION (${lowStockItems.size} ITEMS)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = CarbonRed60,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        lowStockItems.take(3).forEach { item ->
                            Text(
                                text = "• ${item.name}: only ${item.currentStock} ${item.unit} left (Reorder min: ${item.reorderLevel})",
                                fontSize = 12.sp,
                                color = CarbonGray100
                            )
                        }
                    }
                }
            }
        }

        // Real-Time LAN Activity Table
        item {
            CarbonSectionHeader(
                title = "LAN Multi-Device Sync Stream",
                subtitle = "Audited peer transactions over Wi-Fi",
                action = {
                    IconButton(
                        onClick = { viewModel.refreshNetworkIp() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = CarbonGray100,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            )
        }

        if (syncLogs.isEmpty()) {
            item {
                CarbonTile {
                    Text(
                        text = "No sync transactions recorded yet. Connect a client device or make an invoice to see live events.",
                        fontSize = 12.sp,
                        color = CarbonGray60
                    )
                }
            }
        } else {
            items(syncLogs.take(6)) { log ->
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.ENGLISH).format(Date(log.timestamp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonWhite, RectangleShape)
                        .border(BorderStroke(1.dp, CarbonGray20), RectangleShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = log.deviceName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CarbonGray100
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                CarbonTag(
                                    text = log.action,
                                    type = if (log.action.contains("INVOICE")) CarbonTagType.GREEN else CarbonTagType.BLUE
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = log.details,
                                fontSize = 12.sp,
                                color = CarbonGray60
                            )
                        }
                        Text(
                            text = timeStr,
                            fontSize = 11.sp,
                            color = CarbonGray50,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

/**
 * Backwards compatibility wrapper mapping to IBM CarbonMetricTile
 */
@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    CarbonMetricTile(
        label = title,
        value = value,
        icon = icon,
        accentColor = accentColor,
        modifier = modifier
    )
}
