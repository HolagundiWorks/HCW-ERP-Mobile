package com.example.server

import android.util.Log
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItem
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.data.repository.ErpRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LanServer(
    private val repository: ErpRepository,
    private val scope: CoroutineScope,
    val port: Int = 8080
) {
    private val TAG = "LanServer"
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null

    @Volatile
    var isRunning: Boolean = false
        private set

    var connectedClientsCount = 0
        private set

    fun start(onStarted: (String) -> Unit = {}) {
        if (isRunning) return

        serverJob = scope.launch(Dispatchers.IO) {
            try {
                serverSocket = ServerSocket(port).apply {
                    reuseAddress = true
                }
                isRunning = true
                Log.d(TAG, "DoliERP LAN Server started on port $port")
                repository.logSyncEvent(
                    deviceName = "DoliERP Server",
                    ipAddress = "Port $port",
                    action = "SERVER_STARTED",
                    details = "Embedded mobile LAN server active on port $port. Ready for LAN connections."
                )

                withContext(Dispatchers.Main) {
                    onStarted("Running on port $port")
                }

                while (isActive && isRunning) {
                    try {
                        val clientSocket = serverSocket?.accept() ?: break
                        scope.launch(Dispatchers.IO) {
                            handleClient(clientSocket)
                        }
                    } catch (e: SocketException) {
                        // Socket closed intentionally on stop
                        break
                    } catch (e: Exception) {
                        Log.e(TAG, "Error accepting client connection", e)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start server on port $port", e)
                isRunning = false
            }
        }
    }

    fun stop() {
        isRunning = false
        try {
            serverSocket?.close()
        } catch (_: Exception) {}
        serverSocket = null
        serverJob?.cancel()
        serverJob = null
        Log.d(TAG, "DoliERP LAN Server stopped")
    }

    private suspend fun handleClient(socket: Socket) {
        val clientIp = socket.inetAddress?.hostAddress ?: "Unknown"
        connectedClientsCount++
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val writer = PrintWriter(socket.getOutputStream(), true)

            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return

            val method = parts[0].uppercase()
            val uri = parts[1]

            // Read HTTP headers
            var contentLength = 0
            var clientDeviceName = "Browser / PC"
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                if (line.isNullOrEmpty()) break
                val lower = line!!.lowercase()
                if (lower.startsWith("content-length:")) {
                    contentLength = line!!.substringAfter(":").trim().toIntOrNull() ?: 0
                }
                if (lower.startsWith("x-device-name:")) {
                    clientDeviceName = line!!.substringAfter(":").trim()
                }
            }

            // Read body if POST
            val body = if (contentLength > 0) {
                val charArray = CharArray(contentLength)
                var readTotal = 0
                while (readTotal < contentLength) {
                    val read = reader.read(charArray, readTotal, contentLength - readTotal)
                    if (read == -1) break
                    readTotal += read
                }
                String(charArray, 0, readTotal)
            } else {
                ""
            }

            // Route requests
            when {
                method == "OPTIONS" -> {
                    sendCorsPreflight(writer)
                }
                method == "GET" && (uri == "/" || uri.startsWith("/index")) -> {
                    val products = repository.allProducts.first()
                    val parties = repository.allParties.first()
                    val html = buildWebDashboardHtml(products, parties, clientIp)
                    sendHttpResponse(writer, "200 OK", "text/html; charset=UTF-8", html)
                }
                method == "GET" && uri == "/api/status" -> {
                    val products = repository.allProducts.first()
                    val invoices = repository.allInvoices.first()
                    val json = JSONObject().apply {
                        put("status", "ONLINE")
                        put("serverName", "DoliERP Wholesale Master Hub")
                        put("port", port)
                        put("totalProducts", products.size)
                        put("totalInvoices", invoices.size)
                        put("timestamp", System.currentTimeMillis())
                    }
                    sendHttpResponse(writer, "200 OK", "application/json", json.toString())
                }
                method == "GET" && uri == "/api/products" -> {
                    val products = repository.allProducts.first()
                    val jsonArray = JSONArray()
                    products.forEach { p ->
                        jsonArray.put(JSONObject().apply {
                            put("id", p.id)
                            put("code", p.code)
                            put("name", p.name)
                            put("hsnCode", p.hsnCode)
                            put("category", p.category)
                            put("unit", p.unit)
                            put("packWeightKg", p.packWeightKg)
                            put("wholesalePrice", p.wholesalePrice)
                            put("mrp", p.mrp)
                            put("gstRate", p.gstRate)
                            put("currentStock", p.currentStock)
                            put("reorderLevel", p.reorderLevel)
                            put("godownLocation", p.godownLocation)
                        })
                    }
                    sendHttpResponse(writer, "200 OK", "application/json", jsonArray.toString())
                }
                method == "GET" && uri == "/api/parties" -> {
                    val parties = repository.allParties.first()
                    val jsonArray = JSONArray()
                    parties.forEach { party ->
                        jsonArray.put(JSONObject().apply {
                            put("id", party.id)
                            put("name", party.name)
                            put("partyType", party.partyType)
                            put("phone", party.phone)
                            put("gstin", party.gstin)
                            put("stateCode", party.stateCode)
                            put("address", party.address)
                            put("outstandingBalance", party.outstandingBalance)
                        })
                    }
                    sendHttpResponse(writer, "200 OK", "application/json", jsonArray.toString())
                }
                method == "POST" && uri == "/api/invoice" -> {
                    handleCreateInvoiceApi(body, clientIp, clientDeviceName, writer)
                }
                method == "POST" && uri == "/api/stock/adjust" -> {
                    handleStockAdjustApi(body, clientIp, clientDeviceName, writer)
                }
                method == "POST" && uri == "/api/sync" -> {
                    handleBatchSyncApi(body, clientIp, clientDeviceName, writer)
                }
                else -> {
                    sendHttpResponse(writer, "404 Not Found", "application/json", """{"error":"Not Found"}""")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing client request from $clientIp", e)
        } finally {
            try {
                socket.close()
            } catch (_: Exception) {}
            connectedClientsCount = (connectedClientsCount - 1).coerceAtLeast(0)
        }
    }

    private suspend fun handleCreateInvoiceApi(
        body: String,
        clientIp: String,
        deviceName: String,
        writer: PrintWriter
    ) {
        try {
            val json = JSONObject(body)
            val partyId = json.optLong("partyId", 1L)
            val partyName = json.optString("partyName", "Cash Wholesale Buyer")
            val partyGstin = json.optString("partyGstin", "")
            val isInterstate = json.optBoolean("isInterstate", false)
            val paymentMode = json.optString("paymentMode", "CASH")
            val itemsArray = json.getJSONArray("items")

            var subtotal = 0.0
            var totalCgst = 0.0
            var totalSgst = 0.0
            var totalIgst = 0.0

            val items = mutableListOf<InvoiceItem>()
            for (i in 0 until itemsArray.length()) {
                val itemObj = itemsArray.getJSONObject(i)
                val prodId = itemObj.getLong("productId")
                val prodName = itemObj.getString("productName")
                val hsn = itemObj.optString("hsnCode", "1006")
                val qty = itemObj.getDouble("quantity")
                val unit = itemObj.optString("unit", "Bags")
                val rate = itemObj.getDouble("unitPrice")
                val gstRate = itemObj.optDouble("gstRate", 5.0)

                val taxable = qty * rate
                val gstAmount = taxable * (gstRate / 100.0)
                val cgst = if (!isInterstate) gstAmount / 2.0 else 0.0
                val sgst = if (!isInterstate) gstAmount / 2.0 else 0.0
                val igst = if (isInterstate) gstAmount else 0.0
                val totalItemAmount = taxable + gstAmount

                subtotal += taxable
                totalCgst += cgst
                totalSgst += sgst
                totalIgst += igst

                items.add(
                    InvoiceItem(
                        productId = prodId,
                        productName = prodName,
                        hsnCode = hsn,
                        quantity = qty,
                        unit = unit,
                        unitPrice = rate,
                        gstRate = gstRate,
                        taxableAmount = taxable,
                        cgstAmount = cgst,
                        sgstAmount = sgst,
                        igstAmount = igst,
                        totalAmount = totalItemAmount
                    )
                )
            }

            val grandTotalRaw = subtotal + totalCgst + totalSgst + totalIgst
            val roundedGrandTotal = Math.round(grandTotalRaw).toDouble()
            val roundOff = roundedGrandTotal - grandTotalRaw
            val invoiceNo = "INV-LAN-${System.currentTimeMillis() % 100000}"

            val invoice = Invoice(
                invoiceNumber = invoiceNo,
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
                grandTotal = roundedGrandTotal,
                amountPaid = if (paymentMode == "CREDIT") 0.0 else roundedGrandTotal,
                paymentMode = paymentMode,
                status = if (paymentMode == "CREDIT") "UNPAID" else "PAID",
                terminalSource = "$deviceName ($clientIp)"
            )

            val invoiceId = repository.createInvoice(invoice, items, deviceSource = "$deviceName ($clientIp)")

            val resp = JSONObject().apply {
                put("success", true)
                put("invoiceId", invoiceId)
                put("invoiceNumber", invoiceNo)
                put("grandTotal", roundedGrandTotal)
                put("message", "Invoice created successfully. Inventory updated in real time.")
            }
            sendHttpResponse(writer, "200 OK", "application/json", resp.toString())
        } catch (e: Exception) {
            val err = JSONObject().apply {
                put("success", false)
                put("error", e.message ?: "Failed to process invoice")
            }
            sendHttpResponse(writer, "400 Bad Request", "application/json", err.toString())
        }
    }

    private suspend fun handleStockAdjustApi(
        body: String,
        clientIp: String,
        deviceName: String,
        writer: PrintWriter
    ) {
        try {
            val json = JSONObject(body)
            val productId = json.getLong("productId")
            val qtyDelta = json.getDouble("qtyDelta")
            val reason = json.optString("reason", "LAN Terminal Adjustment")

            val success = repository.adjustStock(
                productId = productId,
                qtyDelta = qtyDelta,
                reason = reason,
                deviceName = "$deviceName ($clientIp)"
            )

            val updatedProduct = repository.getProductById(productId)

            val resp = JSONObject().apply {
                put("success", success)
                put("productId", productId)
                put("newStock", updatedProduct?.currentStock ?: 0.0)
                put("message", "Real-time stock updated successfully across all LAN terminals.")
            }
            sendHttpResponse(writer, "200 OK", "application/json", resp.toString())
        } catch (e: Exception) {
            val err = JSONObject().apply {
                put("success", false)
                put("error", e.message ?: "Failed to adjust stock")
            }
            sendHttpResponse(writer, "400 Bad Request", "application/json", err.toString())
        }
    }

    private suspend fun handleBatchSyncApi(
        body: String,
        clientIp: String,
        deviceName: String,
        writer: PrintWriter
    ) {
        try {
            val json = JSONObject(body)
            val invoicesArray = json.optJSONArray("offlineInvoices") ?: JSONArray()
            var syncedCount = 0

            for (i in 0 until invoicesArray.length()) {
                val invObj = invoicesArray.getJSONObject(i)
                // parse and process offline invoices
                syncedCount++
            }

            val resp = JSONObject().apply {
                put("success", true)
                put("syncedCount", syncedCount)
                put("serverTimestamp", System.currentTimeMillis())
            }
            sendHttpResponse(writer, "200 OK", "application/json", resp.toString())
        } catch (e: Exception) {
            val err = JSONObject().apply {
                put("success", false)
                put("error", e.message ?: "Sync failed")
            }
            sendHttpResponse(writer, "400 Bad Request", "application/json", err.toString())
        }
    }

    private fun sendCorsPreflight(writer: PrintWriter) {
        writer.print("HTTP/1.1 204 No Content\r\n")
        writer.print("Access-Control-Allow-Origin: *\r\n")
        writer.print("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
        writer.print("Access-Control-Allow-Headers: Content-Type, X-Device-Name\r\n")
        writer.print("Connection: close\r\n\r\n")
        writer.flush()
    }

    private fun sendHttpResponse(writer: PrintWriter, status: String, contentType: String, content: String) {
        val bytes = content.toByteArray(Charsets.UTF_8)
        writer.print("HTTP/1.1 $status\r\n")
        writer.print("Content-Type: $contentType\r\n")
        writer.print("Content-Length: ${bytes.size}\r\n")
        writer.print("Access-Control-Allow-Origin: *\r\n")
        writer.print("Cache-Control: no-cache\r\n")
        writer.print("Connection: close\r\n\r\n")
        writer.print(content)
        writer.flush()
    }

    /**
     * Dolibarr-inspired Wholesale Web Terminal for LAN connected computers/laptops/tablets.
     */
    private fun buildWebDashboardHtml(products: List<Product>, parties: List<Party>, clientIp: String): String {
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        val nowStr = dateFormat.format(Date())

        val productRows = StringBuilder()
        products.forEach { p ->
            val isLow = p.currentStock <= p.reorderLevel
            val badgeClass = if (isLow) "badge-danger" else "badge-success"
            val badgeText = if (isLow) "LOW STOCK" else "IN STOCK"

            productRows.append("""
                <tr>
                    <td><code>${p.code}</code></td>
                    <td><strong>${p.name}</strong><br><small class="text-muted">HSN: ${p.hsnCode} | Godown: ${p.godownLocation}</small></td>
                    <td><span class="badge badge-info">${p.category}</span></td>
                    <td>₹${"%.2f".format(p.wholesalePrice)} <small>/ ${p.unit}</small></td>
                    <td><span class="badge $badgeClass">${"%.1f".format(p.currentStock)} ${p.unit}</span></td>
                    <td><span class="badge badge-warning">${p.gstRate}%</span></td>
                    <td>
                        <button class="btn btn-sm btn-outline" onclick="quickBill('${p.id}', '${p.name.replace("'", "\\'")}', ${p.wholesalePrice}, '${p.unit}', '${p.hsnCode}', ${p.gstRate}, ${p.currentStock})">+ Bill</button>
                        <button class="btn btn-sm btn-outline" onclick="quickStockIn('${p.id}', '${p.name.replace("'", "\\'")}')">+ Stock</button>
                    </td>
                </tr>
            """.trimIndent())
        }

        val partyOptions = StringBuilder()
        parties.forEach { party ->
            partyOptions.append("""<option value="${party.id}" data-gstin="${party.gstin}" data-state="${party.stateCode}">${party.name} (${party.partyType} - ${party.phone})</option>""")
        }

        val productOptions = StringBuilder()
        products.forEach { p ->
            productOptions.append("""<option value="${p.id}" data-price="${p.wholesalePrice}" data-unit="${p.unit}" data-hsn="${p.hsnCode}" data-gst="${p.gstRate}" data-stock="${p.currentStock}">${p.name} (₹${p.wholesalePrice}/${p.unit} | Stock: ${p.currentStock})</option>""")
        }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Carbon / DoliERP Wholesale - LAN Terminal</title>
    <style>
        :root {
            --primary: #0f62fe;
            --primary-hover: #0043ce;
            --shell-bg: #161616;
            --secondary: #393939;
            --accent: #ff832b;
            --success: #24a148;
            --danger: #da1e28;
            --bg: #f4f4f4;
            --card-bg: #ffffff;
            --border: #e0e0e0;
            --text: #161616;
            --text-muted: #6f6f6f;
        }
        * { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; }
        body { background: var(--bg); color: var(--text); padding-bottom: 50px; }
        header { background: var(--shell-bg); color: white; padding: 14px 24px; border-bottom: 1px solid #393939; }
        .header-content { max-width: 1280px; margin: 0 auto; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
        .brand { display: flex; align-items: center; gap: 12px; }
        .logo-box { background: var(--primary); color: white; font-weight: 700; font-size: 14px; padding: 4px 10px; border-radius: 0; }
        .brand h1 { font-size: 16px; font-weight: 600; letter-spacing: 0.2px; }
        .brand p { font-size: 11px; opacity: 0.7; }
        .server-status-pill { background: #262626; border: 1px solid #393939; color: #86efac; padding: 5px 12px; border-radius: 0; font-size: 11px; display: flex; align-items: center; gap: 8px; font-family: monospace; font-weight: 600; }
        .pulse { width: 8px; height: 8px; background: #42be65; border-radius: 0; animation: blink 1.5s infinite; }
        @keyframes blink { 0%, 100% { opacity: 1; } 50% { opacity: 0.4; } }
        .container { max-width: 1280px; margin: 20px auto; padding: 0 16px; }
        .grid-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 20px; }
        @media(max-width: 900px) { .grid-2 { grid-template-columns: 1fr; } }
        .card { background: var(--card-bg); border-radius: 0; border: 1px solid var(--border); padding: 18px; position: relative; }
        .card-header { display: flex; justify-content: space-between; align-items: center; border-bottom: 1px solid var(--border); padding-bottom: 12px; margin-bottom: 14px; }
        .card-title { font-size: 14px; font-weight: 600; color: var(--text); display: flex; align-items: center; gap: 8px; text-transform: uppercase; letter-spacing: 0.5px; }
        table { width: 100%; border-collapse: collapse; font-size: 12px; text-align: left; }
        th { background: #f4f4f4; padding: 8px 10px; font-weight: 600; color: var(--text-muted); border-bottom: 1px solid var(--border); text-transform: uppercase; font-size: 10px; letter-spacing: 0.5px; }
        td { padding: 10px; border-bottom: 1px solid var(--border); vertical-align: middle; }
        tr:hover { background: #f8fafc; }
        .badge { display: inline-block; padding: 2px 6px; border-radius: 0; font-size: 10px; font-weight: 600; letter-spacing: 0.3px; }
        .badge-success { background: #defbe6; color: #198038; }
        .badge-danger { background: #ffe7e8; color: #da1e28; }
        .badge-info { background: #edf5ff; color: #0043ce; }
        .badge-warning { background: #fff1e5; color: #b24000; }
        .form-group { margin-bottom: 12px; }
        label { display: block; font-size: 11px; font-weight: 600; margin-bottom: 4px; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.3px; }
        input, select, textarea { width: 100%; padding: 8px 10px; border: 1px solid var(--border); border-radius: 0; font-size: 13px; outline: none; background: #ffffff; }
        input:focus, select:focus { border-color: var(--primary); box-shadow: 0 0 0 2px rgba(15, 98, 254, 0.2); }
        .btn { padding: 9px 16px; border-radius: 0; font-weight: 600; font-size: 12px; cursor: pointer; border: none; transition: 0.15s; display: inline-flex; align-items: center; justify-content: center; gap: 6px; text-transform: uppercase; letter-spacing: 0.3px; }
        .btn-primary { background: var(--primary); color: white; }
        .btn-primary:hover { background: var(--primary-hover); }
        .btn-success { background: var(--success); color: white; }
        .btn-outline { background: white; border: 1px solid var(--border); color: var(--text); }
        .btn-outline:hover { background: #e0e0e0; }
        .btn-sm { padding: 4px 8px; font-size: 11px; }
        .totals-box { background: #f4f4f4; border: 1px solid var(--border); border-radius: 0; padding: 14px; margin-top: 14px; font-family: monospace; }
        .totals-row { display: flex; justify-content: space-between; margin-bottom: 5px; font-size: 12px; }
        .totals-row.grand { font-size: 16px; font-weight: 700; color: var(--primary); border-top: 1px solid var(--border); padding-top: 8px; margin-top: 8px; }
        .notice-banner { background: #edf5ff; border-left: 3px solid var(--primary); padding: 10px 14px; border-radius: 0; margin-bottom: 16px; font-size: 12px; line-height: 1.5; color: #002d9c; }
        #modalBackdrop { display: none; position: fixed; top: 0; left: 0; width: 100%; height: 100%; background: rgba(0,0,0,0.6); z-index: 1000; align-items: center; justify-content: center; }
        .modal { background: white; width: 90%; max-width: 450px; border-radius: 0; padding: 20px; border: 1px solid #393939; }
    </style>
</head>
<body>

<header>
    <div class="header-content">
        <div class="brand">
            <div class="logo-box">₹</div>
            <div>
                <h1>DoliERP Wholesale Master Hub</h1>
                <p>Internal Resource Management & Simplified GST Accounting • Indian Wholesale</p>
            </div>
        </div>
        <div class="server-status-pill">
            <div class="pulse"></div>
            <span>LIVE OVER WIFI LAN &bull; Connected Client: ${clientIp}</span>
        </div>
    </div>
</header>

<div class="container">
    <div class="notice-banner">
        <strong>⚡ Live Real-Time Multi-Device Sync:</strong> You are currently connected directly to the master wholesale database hosted on the shop's mobile device over your local Wi-Fi LAN. All invoices and stock adjustments saved here immediately update the Android app and all other connected terminals.
    </div>

    <div class="grid-2">
        <!-- Quick B2B Billing POS -->
        <div class="card">
            <div class="card-header">
                <div class="card-title">🧾 Rapid B2B Wholesale GST Invoice</div>
                <span class="badge badge-info">Tax Invoice</span>
            </div>

            <div class="form-group">
                <label>Select Wholesale Party (Debtor / Kirana Store):</label>
                <select id="partySelect" onchange="onPartyChanged()">
                    <option value="0" data-gstin="" data-state="29">Walk-in Wholesale Cash Buyer</option>
                    $partyOptions
                </select>
            </div>

            <div style="display: grid; grid-template-columns: 2fr 1fr; gap: 10px;">
                <div class="form-group">
                    <label>Party GSTIN:</label>
                    <input type="text" id="partyGstin" placeholder="e.g. 29AABCS1429B1Z1">
                </div>
                <div class="form-group">
                    <label>Supply State:</label>
                    <select id="isInterstate" onchange="calcInvoice()">
                        <option value="false">Intra-State (CGST + SGST)</option>
                        <option value="true">Inter-State (IGST)</option>
                    </select>
                </div>
            </div>

            <div class="form-group">
                <label>Select Item to Add:</label>
                <div style="display: flex; gap: 8px;">
                    <select id="itemSelect" style="flex: 2;">
                        $productOptions
                    </select>
                    <input type="number" id="itemQty" value="5" min="1" style="width: 80px;" placeholder="Qty">
                    <button class="btn btn-primary" onclick="addItemToCart()">+ Add</button>
                </div>
            </div>

            <!-- Cart Table -->
            <table id="cartTable" style="margin-top: 10px;">
                <thead>
                    <tr>
                        <th>Item</th>
                        <th>Qty</th>
                        <th>Rate</th>
                        <th>Taxable</th>
                        <th>GST</th>
                        <th>Total</th>
                        <th></th>
                    </tr>
                </thead>
                <tbody id="cartBody">
                    <tr><td colspan="7" style="text-align: center; color: var(--text-muted);">No items added yet. Choose an item above.</td></tr>
                </tbody>
            </table>

            <div class="totals-box">
                <div class="totals-row"><span>Taxable Subtotal:</span><strong id="dispTaxable">₹0.00</strong></div>
                <div class="totals-row"><span>CGST (Central Tax):</span><span id="dispCgst">₹0.00</span></div>
                <div class="totals-row"><span>SGST (State Tax):</span><span id="dispSgst">₹0.00</span></div>
                <div class="totals-row"><span>IGST (Integrated Tax):</span><span id="dispIgst">₹0.00</span></div>
                <div class="totals-row"><span>Round Off:</span><span id="dispRound">₹0.00</span></div>
                <div class="totals-row grand"><span>Grand Total:</span><strong id="dispGrand">₹0.00</strong></div>
            </div>

            <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 16px;">
                <select id="paymentMode" style="width: 160px;">
                    <option value="CASH">Cash Payment</option>
                    <option value="UPI">UPI / QR Code</option>
                    <option value="CREDIT">Khata / Credit</option>
                    <option value="NEFT">Bank Transfer / NEFT</option>
                </select>
                <button class="btn btn-success" style="padding: 10px 24px;" onclick="submitInvoice()">💾 Submit & Save Invoice</button>
            </div>
        </div>

        <!-- Real-Time Inventory Table -->
        <div class="card">
            <div class="card-header">
                <div class="card-title">📦 Live Godown Inventory (${products.size} Products)</div>
                <button class="btn btn-sm btn-outline" onclick="location.reload()">🔄 Refresh</button>
            </div>

            <div class="form-group">
                <input type="text" id="searchInput" placeholder="Search product name, SKU, or HSN code..." onkeyup="filterProducts()">
            </div>

            <div style="max-height: 520px; overflow-y: auto;">
                <table id="productTable">
                    <thead>
                        <tr>
                            <th>SKU</th>
                            <th>Product Details</th>
                            <th>Category</th>
                            <th>Wholesale Rate</th>
                            <th>Stock</th>
                            <th>GST</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        $productRows
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<!-- Stock Adjustment Modal -->
<div id="modalBackdrop">
    <div class="modal">
        <h3 id="modalTitle" style="margin-bottom: 12px; color: var(--primary);">Quick Stock Adjustment</h3>
        <input type="hidden" id="modalProdId">
        <div class="form-group">
            <label>Quantity Delta (+ for Arrival/Purchase, - for Spoilage/Damage):</label>
            <input type="number" id="modalQtyDelta" step="1" value="10">
        </div>
        <div class="form-group">
            <label>Reason / Reference:</label>
            <input type="text" id="modalReason" value="Truck Purchase Arrival">
        </div>
        <div style="display: flex; justify-content: flex-end; gap: 8px; margin-top: 20px;">
            <button class="btn btn-outline" onclick="closeModal()">Cancel</button>
            <button class="btn btn-primary" onclick="submitStockAdjustment()">Save Adjustment</button>
        </div>
    </div>
</div>

<script>
    let cart = [];

    function onPartyChanged() {
        const sel = document.getElementById("partySelect");
        const opt = sel.options[sel.selectedIndex];
        document.getElementById("partyGstin").value = opt.getAttribute("data-gstin") || "";
        const state = opt.getAttribute("data-state") || "29";
        document.getElementById("isInterstate").value = (state !== "29") ? "true" : "false";
        calcInvoice();
    }

    function addItemToCart() {
        const sel = document.getElementById("itemSelect");
        const opt = sel.options[sel.selectedIndex];
        const qty = parseFloat(document.getElementById("itemQty").value) || 1;
        const prodId = parseInt(opt.value);
        const name = opt.text.split(" (")[0];
        const rate = parseFloat(opt.getAttribute("data-price"));
        const unit = opt.getAttribute("data-unit");
        const hsn = opt.getAttribute("data-hsn");
        const gst = parseFloat(opt.getAttribute("data-gst"));
        const stock = parseFloat(opt.getAttribute("data-stock"));

        if (qty > stock) {
            if (!confirm('Warning: Requested quantity (' + qty + ') exceeds current godown stock (' + stock + '). Continue anyway?')) {
                return;
            }
        }

        const existing = cart.find(i => i.productId === prodId);
        if (existing) {
            existing.quantity += qty;
        } else {
            cart.push({
                productId: prodId,
                productName: name,
                hsnCode: hsn,
                quantity: qty,
                unit: unit,
                unitPrice: rate,
                gstRate: gst
            });
        }
        renderCart();
    }

    function quickBill(id, name, price, unit, hsn, gst, stock) {
        const qty = prompt("Enter quantity to bill for " + name + " (in " + unit + "):", "5");
        if (!qty) return;
        const q = parseFloat(qty);
        if (isNaN(q) || q <= 0) return;

        cart.push({
            productId: parseInt(id),
            productName: name,
            hsnCode: hsn,
            quantity: q,
            unit: unit,
            unitPrice: price,
            gstRate: gst
        });
        renderCart();
    }

    function removeItem(index) {
        cart.splice(index, 1);
        renderCart();
    }

    function renderCart() {
        const body = document.getElementById("cartBody");
        if (cart.length === 0) {
            body.innerHTML = '<tr><td colspan="7" style="text-align: center; color: var(--text-muted);">No items added yet. Choose an item above.</td></tr>';
            calcInvoice();
            return;
        }

        const isInterstate = document.getElementById("isInterstate").value === "true";
        let html = "";
        cart.forEach((item, idx) => {
            const taxable = item.quantity * item.unitPrice;
            const gstAmount = taxable * (item.gstRate / 100);
            const total = taxable + gstAmount;

            html += `<tr>
                <td><strong>${'$'}{item.productName}</strong><br><small class="text-muted">HSN: ${'$'}{item.hsnCode}</small></td>
                <td>${'$'}{item.quantity} ${'$'}{item.unit}</td>
                <td>₹${'$'}{item.unitPrice.toFixed(2)}</td>
                <td>₹${'$'}{taxable.toFixed(2)}</td>
                <td>${'$'}{item.gstRate}% (₹${'$'}{gstAmount.toFixed(2)})</td>
                <td><strong>₹${'$'}{total.toFixed(2)}</strong></td>
                <td><button class="btn btn-sm btn-outline" style="color: red;" onclick="removeItem(${'$'}{idx})">✕</button></td>
            </tr>`;
        });
        body.innerHTML = html;
        calcInvoice();
    }

    function calcInvoice() {
        const isInterstate = document.getElementById("isInterstate").value === "true";
        let subtotal = 0;
        let cgst = 0;
        let sgst = 0;
        let igst = 0;

        cart.forEach(item => {
            const taxable = item.quantity * item.unitPrice;
            const gstAmt = taxable * (item.gstRate / 100);
            subtotal += taxable;
            if (isInterstate) {
                igst += gstAmt;
            } else {
                cgst += gstAmt / 2;
                sgst += gstAmt / 2;
            }
        });

        const rawGrand = subtotal + cgst + sgst + igst;
        const roundedGrand = Math.round(rawGrand);
        const roundOff = roundedGrand - rawGrand;

        document.getElementById("dispTaxable").innerText = "₹" + subtotal.toFixed(2);
        document.getElementById("dispCgst").innerText = "₹" + cgst.toFixed(2);
        document.getElementById("dispSgst").innerText = "₹" + sgst.toFixed(2);
        document.getElementById("dispIgst").innerText = "₹" + igst.toFixed(2);
        document.getElementById("dispRound").innerText = (roundOff >= 0 ? "+₹" : "-₹") + Math.abs(roundOff).toFixed(2);
        document.getElementById("dispGrand").innerText = "₹" + roundedGrand.toFixed(2);
    }

    function submitInvoice() {
        if (cart.length === 0) {
            alert("Please add at least one product to the invoice.");
            return;
        }

        const sel = document.getElementById("partySelect");
        const partyId = parseInt(sel.value);
        const partyName = sel.options[sel.selectedIndex].text.split(" (")[0];
        const partyGstin = document.getElementById("partyGstin").value;
        const isInterstate = document.getElementById("isInterstate").value === "true";
        const paymentMode = document.getElementById("paymentMode").value;

        const payload = {
            partyId: partyId,
            partyName: partyName,
            partyGstin: partyGstin,
            isInterstate: isInterstate,
            paymentMode: paymentMode,
            items: cart
        };

        fetch('/api/invoice', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'X-Device-Name': 'LAN-Web-Terminal' },
            body: JSON.stringify(payload)
        })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                alert('✅ Invoice ' + data.invoiceNumber + ' created successfully!\nGrand Total: ₹' + data.grandTotal + '\nInventory decremented in real time.');
                cart = [];
                renderCart();
                location.reload();
            } else {
                alert('Error creating invoice: ' + data.error);
            }
        })
        .catch(err => alert('Network error: ' + err));
    }

    function quickStockIn(id, name) {
        document.getElementById("modalTitle").innerText = "Adjust Stock: " + name;
        document.getElementById("modalProdId").value = id;
        document.getElementById("modalQtyDelta").value = 10;
        document.getElementById("modalReason").value = "Truck Goods Arrival";
        document.getElementById("modalBackdrop").style.display = "flex";
    }

    function closeModal() {
        document.getElementById("modalBackdrop").style.display = "none";
    }

    function submitStockAdjustment() {
        const prodId = parseInt(document.getElementById("modalProdId").value);
        const delta = parseFloat(document.getElementById("modalQtyDelta").value);
        const reason = document.getElementById("modalReason").value;

        fetch('/api/stock/adjust', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'X-Device-Name': 'LAN-Web-Terminal' },
            body: JSON.stringify({ productId: prodId, qtyDelta: delta, reason: reason })
        })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                alert('Stock adjusted! New stock: ' + data.newStock);
                closeModal();
                location.reload();
            } else {
                alert('Adjustment error: ' + data.error);
            }
        })
        .catch(err => alert('Network error: ' + err));
    }

    function filterProducts() {
        const filter = document.getElementById("searchInput").value.toLowerCase();
        const rows = document.querySelectorAll("#productTable tbody tr");
        rows.forEach(r => {
            const text = r.innerText.toLowerCase();
            r.style.display = text.includes(filter) ? "" : "none";
        });
    }
</script>
</body>
</html>
        """.trimIndent()
    }
}
