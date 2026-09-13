package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ErpDatabase
import com.example.data.local.InvoiceWithItems
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItem
import com.example.data.model.Party
import com.example.data.model.PaymentVoucher
import com.example.data.model.Product
import com.example.data.model.StockMovement
import com.example.data.model.SyncLog
import com.example.data.repository.ErpRepository
import com.example.server.LanClient
import com.example.server.LanServer
import com.example.server.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val title: String) {
    DASHBOARD("Dashboard"),
    INVENTORY("Inventory"),
    BILLING("GST Billing"),
    PARTIES("Parties Khata"),
    LAN_SYNC("LAN Server")
}

enum class DeviceRole {
    MASTER_SERVER,
    SATELLITE_CLIENT
}

data class CartLineItem(
    val product: Product,
    val quantity: Double,
    val unitPrice: Double,
    val gstRate: Double
) {
    val taxableAmount: Double get() = quantity * unitPrice
    val gstAmount: Double get() = taxableAmount * (gstRate / 100.0)
    val totalAmount: Double get() = taxableAmount + gstAmount
}

class ErpViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ErpDatabase.getDatabase(application, viewModelScope)
    private val repository = ErpRepository(database.erpDao())

    val lanClient = LanClient()
    val lanServer = LanServer(repository, viewModelScope, port = 8080)

    // Observables from Room
    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<Product>> = repository.lowStockProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allParties: StateFlow<List<Party>> = repository.allParties
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInvoices: StateFlow<List<InvoiceWithItems>> = repository.invoicesWithItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockMovements: StateFlow<List<StockMovement>> = repository.stockMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentVouchers: StateFlow<List<PaymentVoucher>> = repository.paymentVouchers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncLogs: StateFlow<List<SyncLog>> = repository.syncLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySalesTotal: StateFlow<Double?> = repository.getTodaySalesTotal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val lowStockCount: StateFlow<Int> = repository.lowStockCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalCustomerReceivables: StateFlow<Double?> = repository.totalCustomerReceivables
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalInventoryValuation: StateFlow<Double?> = repository.totalInventoryValuation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // UI state
    private val _selectedTab = MutableStateFlow(AppTab.DASHBOARD)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _deviceRole = MutableStateFlow(DeviceRole.MASTER_SERVER)
    val deviceRole: StateFlow<DeviceRole> = _deviceRole.asStateFlow()

    private val _isServerRunning = MutableStateFlow(false)
    val isServerRunning: StateFlow<Boolean> = _isServerRunning.asStateFlow()

    private val _serverIp = MutableStateFlow("127.0.0.1")
    val serverIp: StateFlow<String> = _serverIp.asStateFlow()

    private val _userFeedback = MutableStateFlow<String?>(null)
    val userFeedback: StateFlow<String?> = _userFeedback.asStateFlow()

    // Active Billing Cart
    private val _cartItems = MutableStateFlow<List<CartLineItem>>(emptyList())
    val cartItems: StateFlow<List<CartLineItem>> = _cartItems.asStateFlow()

    private val _selectedParty = MutableStateFlow<Party?>(null)
    val selectedParty: StateFlow<Party?> = _selectedParty.asStateFlow()

    private val _isInterstateSupply = MutableStateFlow(false)
    val isInterstateSupply: StateFlow<Boolean> = _isInterstateSupply.asStateFlow()

    private val _paymentMode = MutableStateFlow("CREDIT")
    val paymentMode: StateFlow<String> = _paymentMode.asStateFlow()

    // Host URL for Client Terminal Mode
    private val _clientTargetHost = MutableStateFlow("http://192.168.1.100:8080")
    val clientTargetHost: StateFlow<String> = _clientTargetHost.asStateFlow()

    private val _isClientConnected = MutableStateFlow(false)
    val isClientConnected: StateFlow<Boolean> = _isClientConnected.asStateFlow()

    init {
        refreshNetworkIp()
        // Proactively start the LAN server on mobile so the wholesale shop works as a server out of the box!
        startLanServer()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun setDeviceRole(role: DeviceRole) {
        _deviceRole.value = role
        if (role == DeviceRole.SATELLITE_CLIENT) {
            lanServer.stop()
            _isServerRunning.value = false
        } else {
            startLanServer()
        }
    }

    fun refreshNetworkIp() {
        val ip = NetworkUtils.getLocalIpAddress(getApplication())
        _serverIp.value = ip
    }

    fun startLanServer() {
        refreshNetworkIp()
        lanServer.start {
            _isServerRunning.value = true
            _userFeedback.value = "LAN Server running at http://${_serverIp.value}:8080"
        }
        _isServerRunning.value = lanServer.isRunning
    }

    fun stopLanServer() {
        lanServer.stop()
        _isServerRunning.value = false
        _userFeedback.value = "LAN Server stopped"
    }

    fun clearFeedback() {
        _userFeedback.value = null
    }

    // --- CART / BILLING ACTIONS ---
    fun selectParty(party: Party?) {
        _selectedParty.value = party
        if (party != null) {
            // Karnataka is 29; if party state is different, suggest Interstate (IGST)
            _isInterstateSupply.value = party.stateCode.isNotEmpty() && party.stateCode != "29"
        }
    }

    fun setInterstateSupply(isInterstate: Boolean) {
        _isInterstateSupply.value = isInterstate
    }

    fun setPaymentMode(mode: String) {
        _paymentMode.value = mode
    }

    fun addItemToCart(product: Product, quantity: Double) {
        if (quantity <= 0.0) return
        val current = _cartItems.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.product.id == product.id }
        if (existingIndex >= 0) {
            val existing = current[existingIndex]
            current[existingIndex] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            current.add(
                CartLineItem(
                    product = product,
                    quantity = quantity,
                    unitPrice = product.wholesalePrice,
                    gstRate = product.gstRate
                )
            )
        }
        _cartItems.value = current
        _userFeedback.value = "Added $quantity ${product.unit} of ${product.name} to bill"
    }

    fun removeCartItem(index: Int) {
        val current = _cartItems.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _cartItems.value = current
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun createWholesaleInvoice(onSuccess: (String) -> Unit = {}) {
        val items = _cartItems.value
        if (items.isEmpty()) {
            _userFeedback.value = "Cannot create invoice with empty cart"
            return
        }

        viewModelScope.launch {
            val party = _selectedParty.value
            val partyId = party?.id ?: 1L
            val partyName = party?.name ?: "Cash Wholesale Buyer"
            val partyGstin = party?.gstin ?: ""
            val isInterstate = _isInterstateSupply.value
            val pMode = _paymentMode.value

            var subtotal = 0.0
            var totalCgst = 0.0
            var totalSgst = 0.0
            var totalIgst = 0.0

            val invoiceItems = items.map { line ->
                val taxable = line.taxableAmount
                val gst = line.gstAmount
                val cgst = if (!isInterstate) gst / 2.0 else 0.0
                val sgst = if (!isInterstate) gst / 2.0 else 0.0
                val igst = if (isInterstate) gst else 0.0

                subtotal += taxable
                totalCgst += cgst
                totalSgst += sgst
                totalIgst += igst

                InvoiceItem(
                    productId = line.product.id,
                    productName = line.product.name,
                    hsnCode = line.product.hsnCode,
                    quantity = line.quantity,
                    unit = line.product.unit,
                    unitPrice = line.unitPrice,
                    gstRate = line.gstRate,
                    taxableAmount = taxable,
                    cgstAmount = cgst,
                    sgstAmount = sgst,
                    igstAmount = igst,
                    totalAmount = line.totalAmount
                )
            }

            val rawTotal = subtotal + totalCgst + totalSgst + totalIgst
            val grandTotalRounded = Math.round(rawTotal).toDouble()
            val roundOff = grandTotalRounded - rawTotal

            val invNo = "INV-${System.currentTimeMillis() % 100000}"

            val invoice = Invoice(
                invoiceNumber = invNo,
                partyId = partyId,
                partyName = partyName,
                partyGstin = partyGstin,
                isInterstate = isInterstate,
                subtotal = subtotal,
                taxableAmount = subtotal,
                totalCgst = totalCgst,
                totalSgst = totalSgst,
                totalIgst = totalIgst,
                roundOff = roundOff,
                grandTotal = grandTotalRounded,
                amountPaid = if (pMode == "CREDIT") 0.0 else grandTotalRounded,
                paymentMode = pMode,
                status = if (pMode == "CREDIT") "UNPAID" else "PAID",
                terminalSource = if (_deviceRole.value == DeviceRole.MASTER_SERVER) "Mobile Host" else "Terminal Client"
            )

            if (_deviceRole.value == DeviceRole.MASTER_SERVER) {
                repository.createInvoice(invoice, invoiceItems, deviceSource = "Mobile Host")
                _userFeedback.value = "Invoice #$invNo generated! Inventory updated in real time."
            } else {
                // In client mode, send to host and also save locally for offline-first resilience
                val success = lanClient.sendInvoiceToHost(_clientTargetHost.value, invoice, invoiceItems)
                if (success) {
                    _userFeedback.value = "Invoice #$invNo synced directly to Master Server!"
                } else {
                    _userFeedback.value = "Offline mode: Invoice #$invNo queued locally."
                }
                repository.createInvoice(invoice.copy(syncStatus = if (success) "SYNCED" else "LOCAL_PENDING"), invoiceItems)
            }

            clearCart()
            onSuccess(invNo)
        }
    }

    // --- INVENTORY ADJUSTMENTS ---
    fun adjustProductStock(productId: Long, delta: Double, reason: String) {
        viewModelScope.launch {
            repository.adjustStock(productId, delta, reason)
            _userFeedback.value = "Stock updated (${if (delta > 0) "+$delta" else "$delta"}). Synced in real time."
        }
    }

    fun addNewProduct(product: Product) {
        viewModelScope.launch {
            repository.insertProduct(product)
            repository.logSyncEvent("Mobile Host", "LAN", "PRODUCT_ADDED", "Added ${product.name} (Code: ${product.code})")
            _userFeedback.value = "Product '${product.name}' added to wholesale catalog"
        }
    }

    fun addNewParty(party: Party) {
        viewModelScope.launch {
            repository.insertParty(party)
            _userFeedback.value = "Wholesale party '${party.name}' added"
        }
    }

    fun recordPaymentVoucher(voucher: PaymentVoucher) {
        viewModelScope.launch {
            repository.recordPaymentVoucher(voucher)
            _userFeedback.value = "Payment of ₹${voucher.amount} recorded for ${voucher.partyName}"
        }
    }

    // --- CLIENT TERMINAL DISCOVERY & SYNC ---
    fun updateClientTargetHost(host: String) {
        _clientTargetHost.value = host
    }

    fun testClientConnection() {
        viewModelScope.launch {
            val ok = lanClient.pingServer(_clientTargetHost.value)
            _isClientConnected.value = ok
            if (ok) {
                _userFeedback.value = "Successfully connected to Master Server at ${_clientTargetHost.value}!"
                // Sync catalog
                val prods = lanClient.fetchProducts(_clientTargetHost.value)
                if (prods.isNotEmpty()) {
                    database.erpDao().insertProducts(prods)
                    _userFeedback.value = "Synced ${prods.size} products from Master Server!"
                }
            } else {
                _userFeedback.value = "Could not reach Master Server. Verify phone is on same Wi-Fi LAN."
            }
        }
    }
}
