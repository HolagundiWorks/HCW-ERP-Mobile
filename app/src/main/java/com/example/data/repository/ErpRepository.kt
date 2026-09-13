package com.example.data.repository

import com.example.data.local.ErpDao
import com.example.data.local.InvoiceWithItems
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItem
import com.example.data.model.Party
import com.example.data.model.PaymentVoucher
import com.example.data.model.Product
import com.example.data.model.StockMovement
import com.example.data.model.SyncLog
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class ErpRepository(private val dao: ErpDao) {

    val allProducts: Flow<List<Product>> = dao.getAllProducts()
    val lowStockProducts: Flow<List<Product>> = dao.getLowStockProducts()
    val allParties: Flow<List<Party>> = dao.getAllParties()
    val allInvoices: Flow<List<Invoice>> = dao.getAllInvoices()
    val invoicesWithItems: Flow<List<InvoiceWithItems>> = dao.getInvoicesWithItems()
    val stockMovements: Flow<List<StockMovement>> = dao.getRecentStockMovements()
    val paymentVouchers: Flow<List<PaymentVoucher>> = dao.getAllPaymentVouchers()
    val syncLogs: Flow<List<SyncLog>> = dao.getRecentSyncLogs()

    // Aggregates
    val lowStockCount: Flow<Int> = dao.getLowStockCount()
    val totalCustomerReceivables: Flow<Double?> = dao.getTotalCustomerReceivables()
    val totalInventoryValuation: Flow<Double?> = dao.getTotalInventoryValuation()

    fun getTodaySalesTotal(): Flow<Double?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return dao.getTodaySalesTotal(cal.timeInMillis)
    }

    suspend fun getProductById(id: Long): Product? = dao.getProductById(id)

    suspend fun insertProduct(product: Product): Long = dao.insertProduct(product)

    suspend fun updateProduct(product: Product) = dao.updateProduct(product)

    suspend fun deleteProduct(id: Long) = dao.deleteProductById(id)

    suspend fun insertParty(party: Party): Long = dao.insertParty(party)

    suspend fun updateParty(party: Party) = dao.updateParty(party)

    suspend fun deleteParty(id: Long) = dao.deletePartyById(id)

    suspend fun logSyncEvent(deviceName: String, ipAddress: String, action: String, details: String) {
        dao.insertSyncLog(
            SyncLog(
                deviceName = deviceName,
                ipAddress = ipAddress,
                action = action,
                details = details
            )
        )
    }

    /**
     * Real-time Stock Adjustment with audit trail
     */
    suspend fun adjustStock(
        productId: Long,
        qtyDelta: Double,
        reason: String,
        deviceName: String = "Host Mobile"
    ): Boolean {
        val product = dao.getProductById(productId) ?: return false
        val newBalance = product.currentStock + qtyDelta
        dao.adjustProductStock(productId, qtyDelta)

        val movementType = when {
            qtyDelta > 0 && reason.contains("PURCHASE", true) -> "PURCHASE_RECEIPT"
            qtyDelta > 0 -> "STOCK_IN"
            reason.contains("DAMAGE", true) || reason.contains("SPOILAGE", true) -> "DAMAGE_OUT"
            else -> "ADJUSTMENT"
        }

        dao.insertStockMovement(
            StockMovement(
                productId = productId,
                productName = product.name,
                movementType = movementType,
                quantity = qtyDelta,
                balanceAfter = newBalance,
                reference = reason,
                loggedByDevice = deviceName
            )
        )

        dao.insertSyncLog(
            SyncLog(
                deviceName = deviceName,
                ipAddress = "LAN",
                action = "STOCK_ADJUSTED",
                details = "${product.name}: ${if (qtyDelta >= 0) "+$qtyDelta" else "$qtyDelta"} ${product.unit} (Reason: $reason)"
            )
        )
        return true
    }

    /**
     * Complete B2B Wholesale GST Invoice creation with automatic stock decrement,
     * party ledger update, and real-time movement recording.
     */
    suspend fun createInvoice(
        invoice: Invoice,
        items: List<InvoiceItem>,
        deviceSource: String = "Host Mobile"
    ): Long {
        val invoiceId = dao.insertInvoice(invoice)
        val itemsWithId = items.map { it.copy(invoiceId = invoiceId) }
        dao.insertInvoiceItems(itemsWithId)

        // Deduct inventory in real-time and log stock movements
        for (item in items) {
            val product = dao.getProductById(item.productId)
            val currentBal = product?.currentStock ?: 0.0
            val newBal = currentBal - item.quantity

            dao.adjustProductStock(item.productId, -item.quantity)

            dao.insertStockMovement(
                StockMovement(
                    productId = item.productId,
                    productName = item.productName,
                    movementType = "SALE_INVOICE",
                    quantity = -item.quantity,
                    balanceAfter = newBal,
                    reference = invoice.invoiceNumber,
                    loggedByDevice = deviceSource
                )
            )
        }

        // Update Party Khata / Ledger balance if Credit or Partial
        val unpaidAmount = invoice.grandTotal - invoice.amountPaid
        if (unpaidAmount > 0) {
            dao.updatePartyBalance(invoice.partyId, unpaidAmount)
        }

        dao.insertSyncLog(
            SyncLog(
                deviceName = deviceSource,
                ipAddress = "LAN",
                action = "INVOICE_CREATED",
                details = "Inv #${invoice.invoiceNumber} for ${invoice.partyName} - ₹${"%.2f".format(invoice.grandTotal)} (${items.size} items)"
            )
        )

        return invoiceId
    }

    /**
     * Bahi Khata Payment Voucher (Receipt from Customer or Payment to Supplier)
     */
    suspend fun recordPaymentVoucher(voucher: PaymentVoucher): Long {
        val id = dao.insertPaymentVoucher(voucher)
        if (voucher.voucherType == "RECEIPT") {
            // Customer paid us -> reduce customer receivable balance
            dao.updatePartyBalance(voucher.partyId, -voucher.amount)
        } else {
            // We paid supplier -> increase (less negative) supplier payable balance
            dao.updatePartyBalance(voucher.partyId, voucher.amount)
        }

        dao.insertSyncLog(
            SyncLog(
                deviceName = "Host Mobile",
                ipAddress = "LAN",
                action = "PAYMENT_RECORDED",
                details = "${voucher.voucherType}: ₹${"%.2f".format(voucher.amount)} from/to ${voucher.partyName} via ${voucher.paymentMode}"
            )
        )
        return id
    }
}
