package com.example.data

import androidx.room.withTransaction
import java.util.UUID
import kotlinx.coroutines.CancellationException

/**
 * Money and stock operations for the Marketplace, the POS till and supplier payments.
 *
 * Every operation runs in ONE Room transaction: either all of its writes are saved
 * (stock, order, cash entry, cart, notification, sync queue) or none of them is.
 * Loyalty points live in DataStore, outside Room: callers add them only after success.
 */
class CommerceOperations(private val database: BeautizyDatabase) {

    private val dao get() = database.dao()

    /**
     * Like runCatching, but a cancellation is not turned into an error: when the work is
     * cancelled (the app is closed mid-operation), it stops quietly and the Room transaction is
     * rolled back, instead of reporting a failure that shows an error message.
     */
    private inline fun <T> runCatchingKeepCancel(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    sealed class CommerceError(message: String) : Exception(message) {
        object EmptyCart : CommerceError("Panier vide")
        data class ProductUnavailable(val productId: String) : CommerceError("Produit indisponible : $productId")
        data class InsufficientStock(val productName: String, val available: Int, val requested: Int) :
            CommerceError("Stock insuffisant pour $productName : $available disponible(s), $requested demandé(s)")
        object InvalidAmount : CommerceError("Montant invalide")
        object SupplierNotFound : CommerceError("Fournisseur introuvable")
        object NothingDue : CommerceError("Aucun solde dû à ce fournisseur")
        object MixedShops : CommerceError("Le panier contient des produits de plusieurs boutiques")
        object OrderNotFound : CommerceError("Commande introuvable pour cette boutique")
        object OrderAlreadyCancelled : CommerceError("Commande déjà annulée")
    }

    data class MarketplaceOrderRequest(
        val customerName: String,
        val customerPhone: String,
        val wilayaCode: Int,
        val wilayaNameFr: String,
        val wilayaNameAr: String,
        val communeName: String,
        val deliveryFeeDzd: Int,
        val discountDzd: Int,
        val deliveryMode: String,
        val ownerUid: String
    )

    data class OrderOutcome(
        val orderCode: String,
        val subtotalDzd: Int,
        val totalDzd: Int,
        val loyaltyPoints: Int
    )

    data class SupplierPaymentOutcome(val paidDzd: Int, val newBalanceDzd: Int)

    /**
     * Checks the stock of every cart line against the database, then writes everything at once.
     * Nothing is written if one product is missing or short. Prices come from the database,
     * not from the screen.
     */
    suspend fun placeMarketplaceOrder(request: MarketplaceOrderRequest): Result<OrderOutcome> = runCatchingKeepCancel {
        database.withTransaction {
            val cart = dao.getCartItemsForOwnerNow(request.ownerUid).filter { it.quantity > 0 }
            if (cart.isEmpty()) throw CommerceError.EmptyCart

            val lines = cart.map { line ->
                val product = dao.getMerchantProductById(line.productId)
                    ?.takeIf { it.isActive }
                    ?: throw CommerceError.ProductUnavailable(line.productId)
                if (product.stockQuantity < line.quantity) {
                    throw CommerceError.InsufficientStock(product.nameFr, product.stockQuantity, line.quantity)
                }
                product to line.quantity
            }
            // One order belongs to one shop: a cart that mixes shops is refused, not split silently.
            val shops = lines.map { (product, _) -> product.shopId }.distinct()
            if (shops.size > 1) throw CommerceError.MixedShops
            val shopId = shops.single()

            val subtotal = lines.sumOf { (product, qty) -> product.salePriceDzd * qty }
            val discount = request.discountDzd.coerceIn(0, subtotal)
            val deliveryFee = request.deliveryFeeDzd.coerceAtLeast(0)
            val total = subtotal - discount + deliveryFee
            val points = (total / 100).coerceAtLeast(10)
            val orderCode = newOrderCode("ORD-DZ")
            val modeSuffix = if (request.deliveryMode == "STOP_DESK") " [Stop-Desk]" else ""

            lines.forEach { (product, qty) ->
                dao.updateProductStock(product.productId, product.stockQuantity - qty)
            }
            dao.insertOrder(
                OrderEntity(
                    orderCode = orderCode,
                    source = "MARKETPLACE",
                    customerName = request.customerName,
                    customerPhone = request.customerPhone,
                    wilayaCode = request.wilayaCode,
                    communeName = request.communeName,
                    itemsSummary = lines.joinToString(", ") { (p, q) -> "${q}x ${p.nameFr}" } + modeSuffix,
                    subtotalDzd = subtotal,
                    discountDzd = discount,
                    deliveryFeeDzd = deliveryFee,
                    totalDzd = total,
                    paymentMethod = "COD",
                    status = "PENDING",
                    loyaltyPointsEarned = points,
                    ownerUid = request.ownerUid,
                    shopId = shopId,
                    stockLines = encodeStockLines(lines)
                )
            )
            // Cash on delivery: no income is recorded yet. It is recorded when the shop
            // marks the order delivered (see updateOrderStatus).
            dao.clearCartForOwner(request.ownerUid)
            dao.insertNotification(
                NotificationEntity(
                    titleFr = "Commande Cosmétique #$orderCode",
                    titleAr = "طلب مستحضرات تجميل #$orderCode",
                    messageFr = "Commande de $total DA enregistrée vers ${request.wilayaNameFr} (Paiement à la livraison).",
                    messageAr = "تم تسجيل طلبك بقيمة $total د.ج للتوصيل إلى ولاية ${request.wilayaNameAr} (الدفع عند الاستلام).",
                    timeLabelFr = "À l'instant",
                    timeLabelAr = "الآن",
                    isRead = false,
                    type = "ORDER",
                    ownerUid = request.ownerUid
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "orders",
                recordUuid = orderCode,
                operationType = "CREATE_MARKETPLACE_ORDER",
                actorRole = "CUSTOMER",
                payloadSummary = "$orderCode ($total DA - Wilaya ${request.wilayaCode})",
                ownerUid = request.ownerUid
            )
            OrderOutcome(orderCode, subtotal, total, points)
        }
    }

    /**
     * Till sale. A line asking for more than the stock on hand refuses the whole sale, with the
     * product and the quantity available, and nothing is written. Only the shop's own products sell.
     */
    suspend fun recordPosSale(
        basket: Map<String, Int>,
        customerName: String,
        customerPhone: String,
        discountDzd: Int,
        wilayaCode: Int,
        communeName: String,
        ownerUid: String,
        shopId: String = ""
    ): Result<OrderOutcome> = runCatchingKeepCancel {
        database.withTransaction {
            val lines = basket.mapNotNull { (productId, qty) ->
                if (qty <= 0) return@mapNotNull null
                val product = dao.getMerchantProductById(productId)
                    ?.takeIf { it.isActive && it.belongsTo(ownerUid, shopId) }
                    ?: throw CommerceError.ProductUnavailable(productId)
                if (product.stockQuantity < qty) {
                    throw CommerceError.InsufficientStock(product.nameFr, product.stockQuantity, qty)
                }
                product to qty
            }
            val subtotal = lines.sumOf { (p, q) -> p.salePriceDzd * q }
            if (subtotal <= 0) throw CommerceError.EmptyCart

            val discount = discountDzd.coerceIn(0, subtotal)
            val total = subtotal - discount
            val points = (total / 100).coerceAtLeast(5)
            val orderCode = newOrderCode("POS")
            val summary = lines.joinToString(", ") { (p, q) -> "${q}x ${p.nameFr}" }

            lines.forEach { (p, q) -> dao.updateProductStock(p.productId, p.stockQuantity - q) }
            dao.insertOrder(
                OrderEntity(
                    orderCode = orderCode,
                    source = "POS",
                    customerName = customerName.ifBlank { "Client Comptoir" },
                    customerPhone = customerPhone.ifBlank { "+213 550 00 00 00" },
                    wilayaCode = wilayaCode,
                    communeName = communeName,
                    itemsSummary = summary,
                    subtotalDzd = subtotal,
                    discountDzd = discount,
                    deliveryFeeDzd = 0,
                    totalDzd = total,
                    paymentMethod = "CASH_POS",
                    status = "DELIVERED",
                    loyaltyPointsEarned = points,
                    ownerUid = ownerUid,
                    shopId = shopId,
                    stockLines = encodeStockLines(lines)
                )
            )
            dao.insertMerchantTransaction(
                MerchantTransactionEntity(
                    type = "REVENUE",
                    category = "Caisse POS",
                    description = "Ticket $orderCode ($summary)",
                    amountDzd = total,
                    referenceCode = orderCode,
                    ownerUid = ownerUid,
                    shopId = shopId
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "orders",
                recordUuid = orderCode,
                operationType = "CREATE_POS_SALE",
                actorRole = "MERCHANT",
                payloadSummary = "$orderCode ($total DA)",
                ownerUid = ownerUid
            )
            OrderOutcome(orderCode, subtotal, total, points)
        }
    }

    /**
     * Pays a supplier. The amount recorded is never more than what is owed,
     * and the amount typed is recorded as is (no minimum).
     */
    suspend fun paySupplier(
        supplierId: Int,
        requestedDzd: Int,
        ownerUid: String = "",
        shopId: String = ""
    ): Result<SupplierPaymentOutcome> = runCatchingKeepCancel {
        if (requestedDzd <= 0) throw CommerceError.InvalidAmount
        database.withTransaction {
            val supplier = dao.getSupplierById(supplierId)
                ?.takeIf { it.ownerUid == ownerUid && (it.shopId == shopId || it.shopId.isEmpty()) }
                ?: throw CommerceError.SupplierNotFound
            if (supplier.balanceDzd <= 0) throw CommerceError.NothingDue
            val paid = requestedDzd.coerceAtMost(supplier.balanceDzd)
            val newBalance = supplier.balanceDzd - paid
            dao.updateSupplierBalance(supplier.id, newBalance)
            dao.insertMerchantTransaction(
                MerchantTransactionEntity(
                    type = "EXPENSE",
                    category = "Règlement Fournisseur",
                    description = "Paiement ${supplier.name}",
                    amountDzd = paid,
                    referenceCode = "SUP-${supplier.id}-${UUID.randomUUID().toString().take(8).uppercase()}",
                    ownerUid = ownerUid,
                    shopId = shopId
                )
            )
            SupplierPaymentOutcome(paid, newBalance)
        }
    }

    /**
     * Changes an order's status for the shop that handles it.
     * DELIVERED records the income once (a cash-on-delivery order is only paid then).
     * CANCELLED after delivery records the refund once, so the cash book stays right.
     * CANCELLED before delivery puts the ordered quantities back in stock (goods never left).
     * A cancelled order stays cancelled: reopening it would sell stock that was put back.
     */
    suspend fun updateOrderStatus(
        orderId: Int,
        newStatus: String,
        ownerUid: String,
        shopId: String
    ): Result<Unit> = runCatchingKeepCancel {
        database.withTransaction {
            val order = dao.getOrderById(orderId)
                ?.takeIf { it.shopId == shopId || it.shopId.isEmpty() }
                ?.takeIf { it.source == "MARKETPLACE" || it.ownerUid == ownerUid }
                ?: throw CommerceError.OrderNotFound
            if (order.status == newStatus) return@withTransaction
            if (order.status == "CANCELLED") throw CommerceError.OrderAlreadyCancelled
            dao.updateOrderStatus(order.id, newStatus)
            if (newStatus == "CANCELLED" && order.status != "DELIVERED") {
                decodeStockLines(order.stockLines).forEach { (productId, qty) ->
                    val product = dao.getMerchantProductById(productId) ?: return@forEach
                    dao.updateProductStock(product.productId, product.stockQuantity + qty)
                }
            }
            val incomeRecorded = dao.countTransactions(order.orderCode, "REVENUE") > 0
            when {
                newStatus == "DELIVERED" && !incomeRecorded -> dao.insertMerchantTransaction(
                    MerchantTransactionEntity(
                        type = "REVENUE",
                        category = if (order.source == "POS") "Caisse POS" else "Commande Marketplace",
                        description = "Commande ${order.orderCode} livrée et payée",
                        amountDzd = order.totalDzd,
                        referenceCode = order.orderCode,
                        ownerUid = ownerUid,
                        shopId = shopId
                    )
                )
                newStatus == "CANCELLED" && incomeRecorded &&
                    dao.countTransactions(order.orderCode, "EXPENSE") == 0 -> dao.insertMerchantTransaction(
                    MerchantTransactionEntity(
                        type = "EXPENSE",
                        category = "Remboursement",
                        description = "Annulation de la commande ${order.orderCode}",
                        amountDzd = order.totalDzd,
                        referenceCode = order.orderCode,
                        ownerUid = ownerUid,
                        shopId = shopId
                    )
                )
            }
        }
    }

    private fun encodeStockLines(lines: List<Pair<MerchantProductEntity, Int>>): String =
        lines.joinToString(";") { (product, qty) -> "${product.productId}=$qty" }

    private fun decodeStockLines(encoded: String): List<Pair<String, Int>> =
        encoded.split(";").mapNotNull { part ->
            val productId = part.substringBeforeLast("=", "")
            val qty = part.substringAfterLast("=", "").toIntOrNull()
            if (productId.isEmpty() || qty == null || qty <= 0) null else productId to qty
        }

    private fun MerchantProductEntity.belongsTo(ownerUid: String, shopId: String): Boolean =
        this.ownerUid == ownerUid && (this.shopId == shopId || this.shopId.isEmpty())

    private suspend fun newOrderCode(prefix: String): String {
        while (true) {
            val code = "$prefix-${UUID.randomUUID().toString().replace("-", "").take(8).uppercase()}"
            if (dao.countOrdersWithCode(code) == 0) return code
        }
    }
}
