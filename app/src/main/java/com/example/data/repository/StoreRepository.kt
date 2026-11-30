package com.example.data.repository

import com.example.data.local.CartItemEntity
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.OrderEntity
import com.example.data.local.StoreDao
import com.example.data.model.MealComboPack
import com.example.data.model.ProduceCatalog
import com.example.data.model.ProduceItem
import com.example.data.model.WeightPricing
import com.example.data.payment.RazorpayPaymentGateway
import com.example.util.MarathiFormatters
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Base64
import com.example.R
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CartLineItem(
    val produce: ProduceItem,
    val quantity: Int,
    val weightGrams: Int,
    val combo: MealComboPack? = null,
    val storedCartLineId: String? = null
) {
    val cartLineId: String get() = storedCartLineId ?: "${produce.id}-${weightGrams}"
    val lineTotalRupees: Double get() = combo?.priceRupees?.times(quantity) ?: if (produce.isPieceBased) produce.priceRupees * quantity else (WeightPricing.priceInPaiseForGrams(produce.priceRupees, weightGrams) * quantity) / 100.0
}

class StoreRepository(private val storeDao: StoreDao) {

    @Volatile var latestTrackingToken: String? = null
        private set

    // Re-map persisted cart rows whenever either Room rows or the Firebase product catalog changes.
    // This prevents a restored cart from appearing empty while products are still loading at app startup.
    val cartLineItems: Flow<List<CartLineItem>> = combine(
        storeDao.observeCartItems(),
        ProduceCatalog.itemsFlow
    ) { entities, products ->
        // Build one catalog lookup per catalog emission instead of scanning the full
        // product list once for every cart row when the cart screen is opened/refreshed.
        val productsById = products.associateBy { it.id }
        entities.mapNotNull { entity ->
            val combo = entity.comboDataJson?.let { MealComboPack.fromJson(it) }
            if (combo != null && entity.quantity > 0) {
                val produce = ProduceItem(
                    id = entity.produceId,
                    marathiName = combo.nameMr,
                    englishKeywords = combo.nameEn,
                    category = com.example.data.model.ProduceCategory.COMBO_PACKS,
                    priceRupees = combo.priceRupees,
                    unitMarathi = "१ कॉम्बो",
                    badgeMarathi = "कॉम्बो",
                    descriptionMarathi = "रेसिपीनुसार भाज्यांचा कॉम्बो",
                    imageRes = 0,
                    imageUrl = combo.imageUrl.takeIf { it.isNotBlank() },
                    isPieceBased = true,
                    hindiName = combo.nameHi,
                    englishName = combo.nameEn,
                    stockQuantity = 999.0
                )
                CartLineItem(produce = produce, quantity = entity.quantity, weightGrams = 0, combo = combo, storedCartLineId = entity.cartLineId)
            } else {
                val produce = productsById[entity.produceId]
                if (produce != null && entity.quantity > 0 && !produce.isOutOfStock) {
                    CartLineItem(produce = produce, quantity = entity.quantity, weightGrams = entity.weightGrams)
                } else null
            }
        }
    }

    val customerProfile: Flow<CustomerProfileEntity?> = storeDao.observeCustomerProfile()

    val recentOrders: Flow<List<OrderEntity>> = storeDao.observeAllOrders()

    suspend fun incrementItem(produceId: String, weightGrams: Int = 1000) {
        val cartLineId = "$produceId-$weightGrams"
        val current = storeDao.getCartItem(cartLineId)
        val nextQty = (current?.quantity ?: 0) + 1
        storeDao.upsertCartItem(
            CartItemEntity(
                cartLineId = cartLineId,
                produceId = produceId,
                quantity = nextQty,
                weightGrams = weightGrams,
                addedAtMillis = current?.addedAtMillis ?: System.currentTimeMillis()
            )
        )
    }

    suspend fun incrementCombo(combo: MealComboPack) {
        val id = "combo-${combo.id}"
        val cartLineId = "$id-${combo.servings}"
        val current = storeDao.getCartItem(cartLineId)
        storeDao.upsertCartItem(
            CartItemEntity(
                cartLineId = cartLineId,
                produceId = id,
                quantity = (current?.quantity ?: 0) + 1,
                weightGrams = 0,
                addedAtMillis = current?.addedAtMillis ?: System.currentTimeMillis(),
                comboDataJson = combo.toJson(),
                comboPriceRupees = combo.priceRupees
            )
        )
    }

    suspend fun incrementQuantity(cartLineId: String) {
        val current = storeDao.getCartItem(cartLineId) ?: return
        storeDao.upsertCartItem(current.copy(quantity = current.quantity + 1))
    }

    suspend fun decrementItem(cartLineId: String) {
        val current = storeDao.getCartItem(cartLineId) ?: return
        val nextQty = current.quantity - 1
        if (nextQty <= 0) {
            storeDao.deleteCartItem(cartLineId)
        } else {
            storeDao.upsertCartItem(current.copy(quantity = nextQty))
        }
    }

    suspend fun decrementLatestItemForProduce(produceId: String) {
        val current = storeDao.getLatestCartItemForProduce(produceId) ?: return
        decrementItem(current.cartLineId)
    }

    suspend fun removeItem(cartLineId: String) {
        storeDao.deleteCartItem(cartLineId)
    }

    suspend fun clearCart() {
        storeDao.clearCart()
    }

    suspend fun saveCustomerProfile(name: String, mobile: String, address: String) {
        storeDao.saveCustomerProfile(
            CustomerProfileEntity(
                id = 1,
                customerName = name,
                mobileNumber = mobile,
                deliveryAddress = address
            )
        )
    }

    suspend fun placeOrder(
        customerName: String,
        mobileNumber: String,
        deliveryAddress: String,
        items: List<CartLineItem>,
        latitude: Double? = null,
        longitude: Double? = null,
        paymentMethod: String = "COD",
        transactionId: String = "",
        paymentOrderId: String = "",
        paymentSignature: String = "",
        deliveryChargeRupees: Int = 0,
        deliveryDistanceKm: Double? = null,
        deliveryTipRupees: Int = 0
    ): OrderEntity {
        require(
            latitude != null && longitude != null &&
                latitude.isFinite() && longitude.isFinite() &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0
        ) {
            "ग्राहकाचे अचूक GPS Location आवश्यक आहे. GPS शिवाय ऑर्डर नोंदवता येणार नाही."
        }
        val summaryLines = items.joinToString(separator = "\n") { line ->
            val quantityLabel = if (line.combo != null) {
                val comboWeight = if (line.combo.servings >= 1000 && line.combo.servings % 1000 == 0) {
                    "${line.combo.servings / 1000} किलो"
                } else {
                    "${MarathiFormatters.toMarathiNumber(line.combo.servings)} ग्रॅम"
                }
                "${MarathiFormatters.toMarathiNumber(line.quantity)} कॉम्बो • ${comboWeight}"
            } else if (line.produce.isPieceBased) {
                "${MarathiFormatters.toMarathiNumber(line.quantity)} ${line.produce.unitMarathi.removePrefix("१ ")}"
            } else {
                WeightPricing.formatWeightMarathi(line.weightGrams)
            }
            val comboComponents = line.combo?.ingredients?.joinToString(separator = "\n") { ingredient ->
                val componentQuantity = when (ingredient.unit) {
                    "nos" -> "${MarathiFormatters.toMarathiNumber(ingredient.quantityGrams)} नग"
                    "bunch" -> "${MarathiFormatters.toMarathiNumber(ingredient.quantityGrams)} जुडी"
                    else -> if (ingredient.quantityGrams >= 1000 && ingredient.quantityGrams % 1000 == 0) {
                        "${ingredient.quantityGrams / 1000} किलो"
                    } else {
                        "${MarathiFormatters.toMarathiNumber(ingredient.quantityGrams)} ग्रॅम"
                    }
                }
                "  • ${ingredient.nameMr}: ${componentQuantity}"
            }.orEmpty()
            "• ${line.produce.marathiName} ($quantityLabel) = ₹${MarathiFormatters.formatRupees(line.lineTotalRupees)}" +
                if (comboComponents.isNotBlank()) "\n$comboComponents" else ""
        }
        val serialized = items.joinToString(separator = ",") { line ->
            val combo = line.combo
            if (combo != null) {
                val encoded = Base64.encodeToString(combo.toJson().toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
                "combo~$encoded:${line.quantity}:1"
            } else "${line.produce.id}:${line.quantity}:${line.weightGrams}"
        }
        val totalQty = items.sumOf { it.quantity }
        val itemsTotal = items.sumOf { it.lineTotalRupees }
        val grandTotal = itemsTotal + deliveryChargeRupees + deliveryTipRupees
        val tipSummary = if (deliveryTipRupees > 0) "\n• डिलिव्हरी पार्टनर टिप = ₹${MarathiFormatters.toMarathiNumber(deliveryTipRupees)}" else ""
        val completeSummary = summaryLines + "\n• डिलिव्हरी चार्ज = ₹${MarathiFormatters.toMarathiNumber(deliveryChargeRupees)}" + tipSummary
        val now = System.currentTimeMillis()

        val draftOrder = OrderEntity(
            customerName = customerName.trim(),
            mobileNumber = mobileNumber.trim(),
            deliveryAddress = deliveryAddress.trim(),
            itemsSummaryMarathi = completeSummary,
            serializedItems = serialized,
            totalItemsCount = totalQty,
            totalAmountRupees = grandTotal.roundToInt(),
            totalAmountRupeesDecimal = grandTotal,
            createdAtMillis = now
        )
        // A random token exposes status only, never customer details.
        val firestore = FirebaseFirestore.getInstance()
        val remoteOrder = firestore.collection("orders").document()
        val trackingToken = UUID.randomUUID().toString()
        latestTrackingToken = trackingToken
        val remoteItems = items.map { line ->
            mutableMapOf<String, Any>(
                "productId" to line.produce.id,
                "name" to line.produce.displayName(),
                "nameMr" to line.produce.marathiName,
                "nameHi" to line.produce.hindiName,
                "nameEn" to line.produce.englishName,
                "weightGrams" to line.weightGrams,
                "quantity" to line.quantity,
                "pricePerKgRupees" to line.produce.priceRupees,
                "unit" to line.produce.unitMarathi,
                "isPieceBased" to line.produce.isPieceBased,
                "lineTotalRupees" to line.lineTotalRupees
            ).apply {
                line.combo?.let { combo ->
                    put("itemType", "combo")
                    put("comboId", combo.id)
                    put("comboPriceRupees", combo.priceRupees)
                    put("comboServings", combo.servings)
                    put("comboIngredients", combo.ingredients.map { ingredient ->
                        mapOf(
                            "productId" to ingredient.productId,
                            "nameMr" to ingredient.nameMr,
                            "nameHi" to ingredient.nameHi,
                            "nameEn" to ingredient.nameEn,
                            "quantityGrams" to ingredient.quantityGrams,
                            "unit" to ingredient.unit
                        )
                    })
                }
            }
        }
        val remoteOrderData = mutableMapOf<String, Any>(
                "orderId" to remoteOrder.id,
                "trackingToken" to trackingToken,
                "customerName" to customerName.trim(),
                "mobileNumber" to mobileNumber.trim(),
                "deliveryAddress" to deliveryAddress.trim(),
                "items" to remoteItems,
                "itemsSummaryMarathi" to completeSummary,
                "totalItemsCount" to totalQty,
                "itemsTotalRupees" to itemsTotal,
                "deliveryChargeRupees" to deliveryChargeRupees,
                "deliveryTipRupees" to deliveryTipRupees,
                "deliveryDistanceKm" to (deliveryDistanceKm ?: 0.0),
                "totalAmountRupees" to grandTotal,
                "status" to "new",
                "paymentMethod" to paymentMethod,
                "transactionId" to transactionId.trim(),
                "paymentStatus" to if (paymentMethod == "COD") "pending" else "paid",
                "paymentGateway" to if (paymentMethod == "COD") "cash_on_delivery" else "razorpay",
                "createdAt" to FieldValue.serverTimestamp(),
                "createdAtMillis" to now
            )
        if (latitude != null && longitude != null) {
            // Keep the destination in explicit customer fields for the Delivery app.
            // Coordinates are the customer's precise device GPS; the typed address is never a substitute.
            remoteOrderData["latitude"] = latitude
            remoteOrderData["longitude"] = longitude
            remoteOrderData["customerLatitude"] = latitude
            remoteOrderData["customerLongitude"] = longitude
            remoteOrderData["locationSource"] = "customer_location"
        }
        val trackingData = mutableMapOf<String, Any>(
            "status" to "new",
            "createdAtMillis" to now,
            "orderId" to remoteOrder.id
        )
        // Keep orderTracking's public-create payload limited to the fields
        // permitted by Firestore Rules. Customer GPS is already stored on orders.
        if (paymentMethod == "COD") {
            // Preserve the previously working COD flow: commit the order and tracking
            // record together through the existing Firebase client path. This avoids
            // depending on a Worker route that may not yet exist in production.
            val batch = firestore.batch()
            batch.set(remoteOrder, remoteOrderData)
            batch.set(firestore.collection("orderTracking").document(trackingToken), trackingData)
            suspendCancellableCoroutine<Unit> { continuation ->
                batch.commit()
                    .addOnSuccessListener { if (continuation.isActive) continuation.resume(Unit) }
                    .addOnFailureListener { error -> if (continuation.isActive) continuation.resumeWithException(error) }
            }
        } else {
            require(paymentOrderId.isNotBlank() && paymentSignature.isNotBlank() && transactionId.isNotBlank()) {
                "Verified Razorpay payment details are missing."
            }
            // Paid orders are written only by the trusted Worker after Razorpay capture verification.
            remoteOrderData.remove("createdAt")
            val saved = RazorpayPaymentGateway.submitPaidOrder(
                orderId = paymentOrderId,
                paymentId = transactionId,
                signature = paymentSignature,
                amountPaise = (grandTotal * 100.0).roundToInt().toLong(),
                order = remoteOrderData,
                tracking = trackingData
            )
            check(saved) { "Verified payment order could not be saved." }
        }

        val generatedId = storeDao.insertOrder(draftOrder)
        saveCustomerProfile(customerName.trim(), mobileNumber.trim(), deliveryAddress.trim())
        storeDao.clearCart()
        return draftOrder.copy(orderId = generatedId)
    }

    suspend fun reorderIntoCart(order: OrderEntity) {
        if (order.serializedItems.isBlank()) return
        val pairs = order.serializedItems.split(",")
        for (pair in pairs) {
            val parts = pair.split(":")
            if (parts.size >= 2) {
                val id = parts[0]
                val qty = parts[1].toIntOrNull() ?: 0
                val grams = parts.getOrNull(2)?.toIntOrNull() ?: 1000
                if (qty <= 0) continue
                if (id.startsWith("combo~")) {
                    val combo = runCatching {
                        val decoded = Base64.decode(id.removePrefix("combo~"), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
                        MealComboPack.fromJson(String(decoded, Charsets.UTF_8))
                    }.getOrNull()
                    if (combo != null) repeat(qty) { incrementCombo(combo) }
                } else if (ProduceCatalog.findById(id) != null) {
                    val cartLineId = "$id-$grams"
                    val existing = storeDao.getCartItem(cartLineId)
                    storeDao.upsertCartItem(
                        CartItemEntity(
                            cartLineId = cartLineId,
                            produceId = id,
                            quantity = (existing?.quantity ?: 0) + qty,
                            weightGrams = grams,
                            addedAtMillis = existing?.addedAtMillis ?: System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }
}
