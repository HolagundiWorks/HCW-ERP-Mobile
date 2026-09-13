package com.example.server

import android.util.Log
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItem
import com.example.data.model.Party
import com.example.data.model.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class LanClient {
    private val TAG = "LanClient"
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    var serverBaseUrl: String = "http://192.168.1.100:8080"

    suspend fun pingServer(hostUrl: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = hostUrl.trimEnd('/') + "/api/status"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "Ping failed for $hostUrl", e)
            false
        }
    }

    suspend fun fetchProducts(hostUrl: String): List<Product> = withContext(Dispatchers.IO) {
        try {
            val url = hostUrl.trimEnd('/') + "/api/products"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext emptyList()

            val body = response.body?.string() ?: return@withContext emptyList()
            val array = JSONArray(body)
            val list = mutableListOf<Product>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    Product(
                        id = obj.getLong("id"),
                        code = obj.getString("code"),
                        name = obj.getString("name"),
                        hsnCode = obj.optString("hsnCode", "1006"),
                        category = obj.optString("category", "General"),
                        unit = obj.optString("unit", "Bags"),
                        packWeightKg = obj.optDouble("packWeightKg", 1.0),
                        purchasePrice = 0.0,
                        wholesalePrice = obj.getDouble("wholesalePrice"),
                        mrp = obj.optDouble("mrp", obj.getDouble("wholesalePrice")),
                        gstRate = obj.optDouble("gstRate", 5.0),
                        currentStock = obj.getDouble("currentStock"),
                        reorderLevel = obj.optDouble("reorderLevel", 10.0),
                        godownLocation = obj.optString("godownLocation", "Godown A")
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching products from host", e)
            emptyList()
        }
    }

    suspend fun sendInvoiceToHost(
        hostUrl: String,
        invoice: Invoice,
        items: List<InvoiceItem>,
        terminalName: String = "Mobile Terminal Client"
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = hostUrl.trimEnd('/') + "/api/invoice"
            val payload = JSONObject().apply {
                put("partyId", invoice.partyId)
                put("partyName", invoice.partyName)
                put("partyGstin", invoice.partyGstin)
                put("isInterstate", invoice.isInterstate)
                put("paymentMode", invoice.paymentMode)

                val itemsArr = JSONArray()
                items.forEach { item ->
                    itemsArr.put(JSONObject().apply {
                        put("productId", item.productId)
                        put("productName", item.productName)
                        put("hsnCode", item.hsnCode)
                        put("quantity", item.quantity)
                        put("unit", item.unit)
                        put("unitPrice", item.unitPrice)
                        put("gstRate", item.gstRate)
                    })
                }
                put("items", itemsArr)
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = payload.toString().toRequestBody(mediaType)
            val request = Request.Builder()
                .url(url)
                .addHeader("X-Device-Name", terminalName)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send invoice to host", e)
            false
        }
    }
}
