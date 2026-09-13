package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Product entity customized for Indian wholesale godowns/shops.
 * Supports HSN codes, GST slabs, wholesale pack units (Bags, Cases, Quintal, etc.).
 */
@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val code: String, // SKU or Barcode (e.g. "RICE-BAS-25KG")
    val name: String, // e.g. "Royal Heritage Basmati Rice (25kg Bag)"
    val hsnCode: String, // e.g. "1006"
    val category: String, // e.g. "Grains & Pulses", "Edible Oils", "Spices", "Sugar"
    val unit: String, // "Bags", "Cases", "Kg", "Quintal", "Boxes", "Pcs"
    val packWeightKg: Double = 1.0, // Weight or pieces per pack unit
    val purchasePrice: Double, // Cost per unit (₹ excl. GST)
    val wholesalePrice: Double, // Wholesale rate per unit (₹ excl. GST)
    val mrp: Double, // Maximum retail price per unit
    val gstRate: Double, // 0.0, 5.0, 12.0, 18.0, 28.0 %
    val currentStock: Double, // Current quantity in stock
    val reorderLevel: Double = 10.0, // Alert threshold
    val godownLocation: String = "Main Godown", // Rack / Bay location
    val lastUpdated: Long = System.currentTimeMillis(),
    val syncVersion: Long = 1
)

/**
 * Indian B2B Party (Sundry Debtors / Wholesale Retailers or Sundry Creditors / Millers / Suppliers)
 */
@Entity(tableName = "parties")
data class Party(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String, // e.g. "Sri Venkateshwara Provision Stores"
    val partyType: String, // "CUSTOMER" (Debtor) or "SUPPLIER" (Creditor)
    val phone: String,
    val gstin: String = "", // 15-digit Indian GSTIN
    val stateCode: String = "29", // Default state code (e.g. 29 for Karnataka, 27 for Maharashtra, etc.)
    val address: String = "",
    val creditLimit: Double = 50000.0,
    val outstandingBalance: Double = 0.0, // Positive = Customer owes us, Negative = We owe supplier
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * B2B Wholesale GST Invoice
 */
@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceNumber: String, // e.g. "INV-2026-0001"
    val date: Long = System.currentTimeMillis(),
    val partyId: Long,
    val partyName: String,
    val partyGstin: String = "",
    val isInterstate: Boolean = false, // If true, apply IGST; otherwise CGST + SGST
    val subtotal: Double = 0.0,
    val totalDiscount: Double = 0.0,
    val taxableAmount: Double = 0.0,
    val totalCgst: Double = 0.0,
    val totalSgst: Double = 0.0,
    val totalIgst: Double = 0.0,
    val roundOff: Double = 0.0,
    val grandTotal: Double = 0.0,
    val amountPaid: Double = 0.0,
    val paymentMode: String = "CREDIT", // "CASH", "UPI", "NEFT", "CHEQUE", "CREDIT"
    val status: String = "PAID", // "PAID", "PARTIAL", "UNPAID"
    val terminalSource: String = "Mobile-Host",
    val syncStatus: String = "SYNCED" // "LOCAL_PENDING", "SYNCED"
)

/**
 * Line items within an Invoice
 */
@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = Invoice::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId")]
)
data class InvoiceItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceId: Long = 0,
    val productId: Long,
    val productName: String,
    val hsnCode: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Double, // Excl. GST
    val gstRate: Double,
    val taxableAmount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalAmount: Double
)

/**
 * Stock Movement / Audit Log (Dolibarr-style real-time stock trail)
 */
@Entity(tableName = "stock_movements")
data class StockMovement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val productId: Long,
    val productName: String,
    val movementType: String, // "SALE_INVOICE", "PURCHASE_RECEIPT", "STOCK_IN", "DAMAGE_OUT", "ADJUSTMENT"
    val quantity: Double, // Positive for IN, Negative for OUT
    val balanceAfter: Double,
    val reference: String, // Invoice # or Supplier Bill #
    val timestamp: Long = System.currentTimeMillis(),
    val loggedByDevice: String = "Mobile Host"
)

/**
 * Payment Voucher / Bahi Khata settlement (Receipt from Customer or Payment to Supplier)
 */
@Entity(tableName = "payment_vouchers")
data class PaymentVoucher(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val voucherNumber: String, // "REC-2026-001"
    val partyId: Long,
    val partyName: String,
    val voucherType: String, // "RECEIPT" or "PAYMENT"
    val amount: Double,
    val paymentMode: String, // "CASH", "UPI", "BANK_TRANSFER", "CHEQUE"
    val referenceNo: String = "",
    val date: Long = System.currentTimeMillis(),
    val notes: String = ""
)

/**
 * Sync / LAN device log to show active terminals and events
 */
@Entity(tableName = "sync_logs")
data class SyncLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val deviceName: String,
    val ipAddress: String,
    val action: String, // "CONNECTED", "INVOICE_SYNCED", "STOCK_UPDATED", "CATALOG_DOWNLOAD"
    val details: String,
    val timestamp: Long = System.currentTimeMillis()
)
