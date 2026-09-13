package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DeviceRole
import com.example.ui.ErpViewModel
import com.example.ui.components.CarbonPrimaryButton
import com.example.ui.components.CarbonSecondaryButton
import com.example.ui.components.CarbonSectionHeader
import com.example.ui.components.CarbonTag
import com.example.ui.components.CarbonTagType
import com.example.ui.components.CarbonTile
import com.example.ui.theme.CarbonBlue60
import com.example.ui.theme.CarbonGray10
import com.example.ui.theme.CarbonGray100
import com.example.ui.theme.CarbonGray20
import com.example.ui.theme.CarbonGray50
import com.example.ui.theme.CarbonGray60
import com.example.ui.theme.CarbonGray80
import com.example.ui.theme.CarbonGray90
import com.example.ui.theme.CarbonGreen50
import com.example.ui.theme.CarbonRed60
import com.example.ui.theme.CarbonWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LanSyncScreen(
    viewModel: ErpViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val deviceRole by viewModel.deviceRole.collectAsState()
    val isServerRunning by viewModel.isServerRunning.collectAsState()
    val serverIp by viewModel.serverIp.collectAsState()
    val syncLogs by viewModel.syncLogs.collectAsState()
    val clientTargetHost by viewModel.clientTargetHost.collectAsState()
    val isClientConnected by viewModel.isClientConnected.collectAsState()

    var customHostInput by remember { mutableStateOf(clientTargetHost) }
    var copiedToClipboard by remember { mutableStateOf(false) }

    val fullServerUrl = "http://$serverIp:8080"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            CarbonSectionHeader(
                title = "Wi-Fi LAN Server & Device Sync Hub",
                subtitle = "Turn this phone into the shop's local server or connect terminal counters"
            )
        }

        // Carbon Device Role Segmented Switcher
        item {
            CarbonTile {
                Column {
                    Text(
                        text = "DEVICE ARCHITECTURE ROLE:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CarbonGray60,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (deviceRole == DeviceRole.MASTER_SERVER) CarbonGray100 else CarbonWhite, RectangleShape)
                                .border(BorderStroke(1.dp, if (deviceRole == DeviceRole.MASTER_SERVER) CarbonGray100 else CarbonGray20), RectangleShape)
                                .clickable { viewModel.setDeviceRole(DeviceRole.MASTER_SERVER) }
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Lan,
                                        contentDescription = null,
                                        tint = if (deviceRole == DeviceRole.MASTER_SERVER) CarbonWhite else CarbonGray100,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "MASTER SERVER",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (deviceRole == DeviceRole.MASTER_SERVER) CarbonWhite else CarbonGray100,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Runs HTTP & Room database",
                                    fontSize = 10.sp,
                                    color = if (deviceRole == DeviceRole.MASTER_SERVER) CarbonGray50 else CarbonGray60
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (deviceRole == DeviceRole.SATELLITE_CLIENT) CarbonGray100 else CarbonWhite, RectangleShape)
                                .border(BorderStroke(1.dp, if (deviceRole == DeviceRole.SATELLITE_CLIENT) CarbonGray100 else CarbonGray20), RectangleShape)
                                .clickable { viewModel.setDeviceRole(DeviceRole.SATELLITE_CLIENT) }
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Devices,
                                        contentDescription = null,
                                        tint = if (deviceRole == DeviceRole.SATELLITE_CLIENT) CarbonWhite else CarbonGray100,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "TERMINAL CLIENT",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (deviceRole == DeviceRole.SATELLITE_CLIENT) CarbonWhite else CarbonGray100,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Connects to Master host",
                                    fontSize = 10.sp,
                                    color = if (deviceRole == DeviceRole.SATELLITE_CLIENT) CarbonGray50 else CarbonGray60
                                )
                            }
                        }
                    }
                }
            }
        }

        // MASTER SERVER CONTROLS
        if (deviceRole == DeviceRole.MASTER_SERVER) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonGray100, RectangleShape)
                        .border(BorderStroke(1.dp, CarbonGray80), RectangleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(if (isServerRunning) CarbonGreen50 else CarbonRed60)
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
                                        .background(if (isServerRunning) CarbonGreen50 else CarbonRed60, RectangleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isServerRunning) "SERVER RUNNING ON MOBILE" else "SERVER STOPPED",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isServerRunning) CarbonGreen50 else Color(0xFFFA4D56),
                                    letterSpacing = 0.8.sp
                                )
                            }
                            IconButton(
                                onClick = { viewModel.refreshNetworkIp() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh IP", tint = CarbonWhite, modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // URL Display (Monospace block)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CarbonGray90, RectangleShape)
                                .border(BorderStroke(1.dp, CarbonGray80), RectangleShape)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("LOCAL WI-FI PORTAL ADDRESS:", fontSize = 9.sp, color = CarbonGray50, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = fullServerUrl,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CarbonWhite,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("Server URL", fullServerUrl)
                                        clipboard.setPrimaryClip(clip)
                                        copiedToClipboard = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (copiedToClipboard) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
                                        contentDescription = "Copy URL",
                                        tint = if (copiedToClipboard) CarbonGreen50 else CarbonWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isServerRunning) {
                                CarbonPrimaryButton(
                                    text = "STOP SERVER",
                                    onClick = { viewModel.stopLanServer() },
                                    danger = true,
                                    icon = Icons.Default.Stop,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                CarbonPrimaryButton(
                                    text = "START SERVER",
                                    onClick = { viewModel.startLanServer() },
                                    icon = Icons.Default.PlayArrow,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // PC / Browser Connection Guide
            item {
                CarbonTile {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Computer, contentDescription = null, tint = CarbonBlue60, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CONNECT FROM BILLING PC / LAPTOP",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = CarbonGray100,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text("1. Connect PC or billing laptop to this phone's Wi-Fi network (or phone hotspot).", fontSize = 12.sp, color = CarbonGray100)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("2. Open Google Chrome, Firefox, or Safari on the PC.", fontSize = 12.sp, color = CarbonGray100)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("3. Type: $fullServerUrl in the browser address bar.", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CarbonBlue60, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(6.dp))
                        CarbonTag(
                            text = "ZERO INSTALLATION REQUIRED ON PC",
                            type = CarbonTagType.GREEN
                        )
                    }
                }
            }
        } else {
            // SATELLITE CLIENT TERMINAL CONTROLS
            item {
                CarbonTile {
                    Column {
                        Text(
                            text = "CONNECT TO MASTER HUB:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CarbonGray60,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = customHostInput,
                            onValueChange = {
                                customHostInput = it
                                viewModel.updateClientTargetHost(it)
                            },
                            label = { Text("Master Phone Server URL") },
                            placeholder = { Text("e.g. http://192.168.1.35:8080") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RectangleShape
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        CarbonPrimaryButton(
                            text = "TEST CONNECTION & SYNC",
                            onClick = { viewModel.testClientConnection() },
                            icon = Icons.Default.Sync,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (isClientConnected) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CarbonTag(
                                text = "CONNECTED & SYNCED TO MASTER HUB",
                                type = CarbonTagType.GREEN,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Offline First Tile
            item {
                CarbonTile(accentColor = CarbonBlue60) {
                    Column {
                        Text(
                            text = "OFFLINE-FIRST RESILIENCE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = CarbonBlue60,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "If Wi-Fi drops while billing in the godown, this terminal continues generating invoices locally. The moment connection restores, all pending transactions push directly to the Master Hub.",
                            fontSize = 12.sp,
                            color = CarbonGray100,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // Live Real-Time Logs
        item {
            CarbonSectionHeader(
                title = "LAN Sync & Audit Log",
                subtitle = "Cryptographically timestamped peer events"
            )
        }

        if (syncLogs.isEmpty()) {
            item {
                CarbonTile {
                    Text(
                        text = "No sync audit transactions yet.",
                        fontSize = 12.sp,
                        color = CarbonGray60
                    )
                }
            }
        } else {
            items(syncLogs) { log ->
                val timeStr = SimpleDateFormat("dd MMM HH:mm:ss", Locale.ENGLISH).format(Date(log.timestamp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonWhite, RectangleShape)
                        .border(BorderStroke(1.dp, CarbonGray20), RectangleShape)
                        .padding(12.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                            Text(
                                text = timeStr,
                                fontSize = 10.sp,
                                color = CarbonGray50,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = log.details,
                            fontSize = 12.sp,
                            color = CarbonGray100
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
