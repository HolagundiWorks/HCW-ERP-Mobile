package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItem
import com.example.data.model.Party
import com.example.data.model.PaymentVoucher
import com.example.data.model.Product
import com.example.data.model.StockMovement
import com.example.data.model.SyncLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Product::class,
        Party::class,
        Invoice::class,
        InvoiceItem::class,
        StockMovement::class,
        PaymentVoucher::class,
        SyncLog::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ErpDatabase : RoomDatabase() {
    abstract fun erpDao(): ErpDao

    companion object {
        @Volatile
        private var INSTANCE: ErpDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): ErpDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ErpDatabase::class.java,
                    "dolierp_wholesale.db"
                )
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialData(database.erpDao())
                    }
                }
            }

            private suspend fun populateInitialData(dao: ErpDao) {
                // Sample Indian Wholesale Godown Inventory
                val initialProducts = listOf(
                    Product(
                        code = "RICE-ROYAL-25KG",
                        name = "Royal Heritage Basmati Rice (25kg Bag)",
                        hsnCode = "1006",
                        category = "Grains & Pulses",
                        unit = "Bags",
                        packWeightKg = 25.0,
                        purchasePrice = 1850.0,
                        wholesalePrice = 2100.0,
                        mrp = 2450.0,
                        gstRate = 5.0,
                        currentStock = 120.0,
                        reorderLevel = 25.0,
                        godownLocation = "Godown-A / Bay 1"
                    ),
                    Product(
                        code = "ATTA-SHARBATI-50KG",
                        name = "Chakki Fresh Sharbati MP Atta (50kg Bag)",
                        hsnCode = "1101",
                        category = "Flour & Atta",
                        unit = "Bags",
                        packWeightKg = 50.0,
                        purchasePrice = 1580.0,
                        wholesalePrice = 1750.0,
                        mrp = 2000.0,
                        gstRate = 0.0, // 0% on unbranded / loose wholesale
                        currentStock = 85.0,
                        reorderLevel = 20.0,
                        godownLocation = "Godown-A / Bay 3"
                    ),
                    Product(
                        code = "DAL-TOOR-FATKA-30KG",
                        name = "Latur Desi Toor Dal Fatka (30kg Bag)",
                        hsnCode = "0713",
                        category = "Grains & Pulses",
                        unit = "Bags",
                        packWeightKg = 30.0,
                        purchasePrice = 4100.0,
                        wholesalePrice = 4500.0,
                        mrp = 5100.0,
                        gstRate = 5.0,
                        currentStock = 18.0, // Low stock demo!
                        reorderLevel = 20.0,
                        godownLocation = "Godown-B / Rack 2"
                    ),
                    Product(
                        code = "OIL-MUSTARD-15L",
                        name = "Shri Hari Kachi Ghani Mustard Oil (15L Tin)",
                        hsnCode = "1514",
                        category = "Edible Oils",
                        unit = "Tins",
                        packWeightKg = 15.0,
                        purchasePrice = 1720.0,
                        wholesalePrice = 1910.0,
                        mrp = 2200.0,
                        gstRate = 5.0,
                        currentStock = 95.0,
                        reorderLevel = 15.0,
                        godownLocation = "Godown-C / Pallet 4"
                    ),
                    Product(
                        code = "SUGAR-M30-50KG",
                        name = "Crystal Refined White Sugar M-30 (50kg Bag)",
                        hsnCode = "1701",
                        category = "Sugar & Jaggery",
                        unit = "Bags",
                        packWeightKg = 50.0,
                        purchasePrice = 1920.0,
                        wholesalePrice = 2080.0,
                        mrp = 2300.0,
                        gstRate = 5.0,
                        currentStock = 150.0,
                        reorderLevel = 30.0,
                        godownLocation = "Godown-A / Bay 5"
                    ),
                    Product(
                        code = "SPICE-HALDI-SALEM-20KG",
                        name = "Salem Polished Pure Turmeric (20kg Bag)",
                        hsnCode = "0910",
                        category = "Spices & Condiments",
                        unit = "Bags",
                        packWeightKg = 20.0,
                        purchasePrice = 3300.0,
                        wholesalePrice = 3750.0,
                        mrp = 4400.0,
                        gstRate = 5.0,
                        currentStock = 35.0,
                        reorderLevel = 10.0,
                        godownLocation = "Godown-B / Rack 6"
                    ),
                    Product(
                        code = "OIL-SUNFLOWER-15L",
                        name = "Surya Gold Refined Sunflower Oil (15L Tin)",
                        hsnCode = "1512",
                        category = "Edible Oils",
                        unit = "Tins",
                        packWeightKg = 15.0,
                        purchasePrice = 1680.0,
                        wholesalePrice = 1860.0,
                        mrp = 2150.0,
                        gstRate = 5.0,
                        currentStock = 60.0,
                        reorderLevel = 15.0,
                        godownLocation = "Godown-C / Pallet 2"
                    )
                )
                dao.insertProducts(initialProducts)

                // Sample B2B Parties (Debtors & Creditors)
                val initialParties = listOf(
                    Party(
                        name = "Sri Venkateshwara Provision Stores",
                        partyType = "CUSTOMER",
                        phone = "+91 98450 12345",
                        gstin = "29AABCS1429B1Z1",
                        stateCode = "29",
                        address = "42, Main Bazaar, Chickpet, Bangalore",
                        creditLimit = 150000.0,
                        outstandingBalance = 38500.0
                    ),
                    Party(
                        name = "Patel & Sons Kirana Mart",
                        partyType = "CUSTOMER",
                        phone = "+91 97230 45678",
                        gstin = "27AAGCP9872C1Z4",
                        stateCode = "27", // Interstate (Maharashtra)
                        address = "18 Market Yard, Gultekdi, Pune",
                        creditLimit = 200000.0,
                        outstandingBalance = 72400.0
                    ),
                    Party(
                        name = "Om Shanti Super Bazaar",
                        partyType = "CUSTOMER",
                        phone = "+91 94481 99887",
                        gstin = "29AAHCO5543D1ZR",
                        stateCode = "29",
                        address = "Shop 12, APMC Yard, Mysore",
                        creditLimit = 100000.0,
                        outstandingBalance = 0.0
                    ),
                    Party(
                        name = "Shri Balaji Agro Rice Mills",
                        partyType = "SUPPLIER",
                        phone = "+91 98260 77112",
                        gstin = "23AABFA1001A1Z9",
                        stateCode = "23",
                        address = "Industrial Area, Dewas Road, Indore",
                        creditLimit = 500000.0,
                        outstandingBalance = -125000.0 // Payable to supplier
                    ),
                    Party(
                        name = "Deccan Oil Refineries Corp",
                        partyType = "SUPPLIER",
                        phone = "+91 99890 33221",
                        gstin = "36AABCD9910E1Z2",
                        stateCode = "36",
                        address = "Katedan Industrial Estate, Hyderabad",
                        creditLimit = 400000.0,
                        outstandingBalance = 0.0
                    )
                )
                dao.insertParties(initialParties)

                // Initial Sync Log
                dao.insertSyncLog(
                    SyncLog(
                        deviceName = "DoliERP Master Hub",
                        ipAddress = "127.0.0.1",
                        action = "SYSTEM_INITIALIZED",
                        details = "Wholesale database seeded with Indian HSN product catalog and wholesale parties."
                    )
                )
            }
        }
    }
}
