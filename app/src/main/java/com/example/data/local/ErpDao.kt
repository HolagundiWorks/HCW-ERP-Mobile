package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItem
import com.example.data.model.Party
import com.example.data.model.PaymentVoucher
import com.example.data.model.Product
import com.example.data.model.StockMovement
import com.example.data.model.SyncLog
import kotlinx.coroutines.flow.Flow

data class InvoiceWithItems(
    @androidx.room.Embedded val invoice: Invoice,
    @androidx.room.Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItem>
)

@Dao
interface ErpDao {

    // --- PRODUCTS ---
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): Product?

    @Query("SELECT * FROM products WHERE code = :code LIMIT 1")
    suspend fun getProductByCode(code: String): Product?

    @Query("SELECT * FROM products WHERE currentStock <= reorderLevel ORDER BY currentStock ASC")
    fun getLowStockProducts(): Flow<List<Product>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>)

    @Update
    suspend fun updateProduct(product: Product)

    @Query("UPDATE products SET currentStock = currentStock + :qtyDelta, lastUpdated = :now, syncVersion = syncVersion + 1 WHERE id = :productId")
    suspend fun adjustProductStock(productId: Long, qtyDelta: Double, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    @Query("SELECT COUNT(*) FROM products")
    suspend fun getProductCount(): Int

    // --- PARTIES (Sundry Debtors / Creditors) ---
    @Query("SELECT * FROM parties ORDER BY name ASC")
    fun getAllParties(): Flow<List<Party>>

    @Query("SELECT * FROM parties WHERE partyType = :type ORDER BY name ASC")
    fun getPartiesByType(type: String): Flow<List<Party>>

    @Query("SELECT * FROM parties WHERE id = :id")
    suspend fun getPartyById(id: Long): Party?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParty(party: Party): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParties(parties: List<Party>)

    @Update
    suspend fun updateParty(party: Party)

    @Query("UPDATE parties SET outstandingBalance = outstandingBalance + :balanceDelta, lastUpdated = :now WHERE id = :partyId")
    suspend fun updatePartyBalance(partyId: Long, balanceDelta: Double, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM parties WHERE id = :id")
    suspend fun deletePartyById(id: Long)

    // --- INVOICES ---
    @Query("SELECT * FROM invoices ORDER BY date DESC")
    fun getAllInvoices(): Flow<List<Invoice>>

    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getInvoiceById(id: Long): Invoice?

    @Transaction
    @Query("SELECT * FROM invoices ORDER BY date DESC")
    fun getInvoicesWithItems(): Flow<List<InvoiceWithItems>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getInvoiceWithItemsById(id: Long): InvoiceWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: Invoice): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoiceItems(items: List<InvoiceItem>)

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun getItemsForInvoice(invoiceId: Long): List<InvoiceItem>

    // --- STOCK MOVEMENTS ---
    @Query("SELECT * FROM stock_movements ORDER BY timestamp DESC LIMIT 100")
    fun getRecentStockMovements(): Flow<List<StockMovement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovement): Long

    // --- PAYMENT VOUCHERS ---
    @Query("SELECT * FROM payment_vouchers ORDER BY date DESC")
    fun getAllPaymentVouchers(): Flow<List<PaymentVoucher>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentVoucher(voucher: PaymentVoucher): Long

    // --- SYNC & AUDIT LOGS ---
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 50")
    fun getRecentSyncLogs(): Flow<List<SyncLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncLog(log: SyncLog): Long

    // --- SUMMARY STATS ---
    @Query("SELECT SUM(grandTotal) FROM invoices WHERE date >= :startOfDay")
    fun getTodaySalesTotal(startOfDay: Long): Flow<Double?>

    @Query("SELECT COUNT(*) FROM products WHERE currentStock <= reorderLevel")
    fun getLowStockCount(): Flow<Int>

    @Query("SELECT SUM(outstandingBalance) FROM parties WHERE partyType = 'CUSTOMER' AND outstandingBalance > 0")
    fun getTotalCustomerReceivables(): Flow<Double?>

    @Query("SELECT SUM(currentStock * wholesalePrice) FROM products")
    fun getTotalInventoryValuation(): Flow<Double?>
}
