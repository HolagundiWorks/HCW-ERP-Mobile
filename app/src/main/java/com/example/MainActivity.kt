package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTab
import com.example.ui.DeviceRole
import com.example.ui.ErpViewModel
import com.example.ui.components.CarbonTag
import com.example.ui.components.CarbonTagType
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LanSyncScreen
import com.example.ui.screens.PartiesScreen
import com.example.ui.theme.CarbonBlue10
import com.example.ui.theme.CarbonBlue60
import com.example.ui.theme.CarbonBlue70
import com.example.ui.theme.CarbonGray10
import com.example.ui.theme.CarbonGray100
import com.example.ui.theme.CarbonGray20
import com.example.ui.theme.CarbonGray50
import com.example.ui.theme.CarbonGray60
import com.example.ui.theme.CarbonGray70
import com.example.ui.theme.CarbonGray80
import com.example.ui.theme.CarbonGray90
import com.example.ui.theme.CarbonGreen50
import com.example.ui.theme.CarbonWhite
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ErpViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: ErpViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val isServerRunning by viewModel.isServerRunning.collectAsState()
    val serverIp by viewModel.serverIp.collectAsState()
    val deviceRole by viewModel.deviceRole.collectAsState()
    val userFeedback by viewModel.userFeedback.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userFeedback) {
        userFeedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CarbonGray10,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            // IBM Carbon UI Shell Header (#161616 Charcoal Dark with sharp 1px bottom divider)
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "CARBON",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CarbonWhite,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = " / ",
                            fontWeight = FontWeight.Light,
                            fontSize = 14.sp,
                            color = CarbonGray50
                        )
                        Text(
                            text = "DoliERP",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = CarbonWhite
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CarbonTag(
                            text = if (deviceRole == DeviceRole.MASTER_SERVER) "HOST HUB" else "CLIENT",
                            type = if (deviceRole == DeviceRole.MASTER_SERVER) CarbonTagType.BLUE else CarbonTagType.GRAY
                        )
                    }
                },
                actions = {
                    // Carbon LAN status badge in header
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .border(BorderStroke(1.dp, if (isServerRunning) CarbonGreen50 else CarbonGray70), RectangleShape)
                            .background(if (isServerRunning) CarbonGray90 else CarbonGray80)
                            .clickable { viewModel.selectTab(AppTab.LAN_SYNC) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (isServerRunning) CarbonGreen50 else CarbonGray50, RectangleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isServerRunning) "LAN :8080" else "LAN OFF",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isServerRunning) CarbonWhite else CarbonGray50,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CarbonGray100,
                    titleContentColor = CarbonWhite
                )
            )
        },
        bottomBar = {
            // IBM Carbon Shell Bottom Navigation Bar
            // Flat, rectangular, Carbon Gray 100 with 3px blue top indicator on active tab
            NavigationBar(
                containerColor = CarbonGray100,
                tonalElevation = 0.dp,
                modifier = Modifier.border(BorderStroke(1.dp, CarbonGray80), RectangleShape)
            ) {
                val navItems = listOf(
                    Triple(AppTab.DASHBOARD, Icons.Default.Dashboard, "Dashboard"),
                    Triple(AppTab.INVENTORY, Icons.Default.Inventory, "Inventory"),
                    Triple(AppTab.BILLING, Icons.Default.PointOfSale, "GST Billing"),
                    Triple(AppTab.PARTIES, Icons.Default.AccountBalanceWallet, "Khata"),
                    Triple(AppTab.LAN_SYNC, Icons.Default.Lan, "LAN Hub")
                )

                navItems.forEach { (tab, icon, label) ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(3.dp)
                                            .background(CarbonBlue60)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        label = {
                            Text(
                                text = label.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.5.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CarbonWhite,
                            selectedTextColor = CarbonWhite,
                            unselectedIconColor = CarbonGray50,
                            unselectedTextColor = CarbonGray50,
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarbonGray10)
        ) {
            when (selectedTab) {
                AppTab.DASHBOARD -> DashboardScreen(viewModel = viewModel)
                AppTab.INVENTORY -> InventoryScreen(viewModel = viewModel)
                AppTab.BILLING -> BillingScreen(viewModel = viewModel)
                AppTab.PARTIES -> PartiesScreen(viewModel = viewModel)
                AppTab.LAN_SYNC -> LanSyncScreen(viewModel = viewModel)
            }
        }
    }
}
