package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.remote.dto.BatchDto
import com.example.mimeproductivity.data.remote.dto.BusinessDto
import com.example.mimeproductivity.data.remote.dto.ProductDto
import com.example.mimeproductivity.data.remote.dto.TransactionDto
import com.example.mimeproductivity.data.remote.dto.UserDto
import com.example.mimeproductivity.model.BusinessType
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.DailyUsage
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType
import com.example.mimeproductivity.model.UserProfile
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// The PRD counts business days in this zone.
val BUSINESS_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

private const val ISO_DATE_LENGTH = 10

private fun <T : Any> T?.required(field: String): T =
    this ?: throw ApiException("Missing field: $field")

// unit, label, photo and barcode are not part of the PRD's product.
fun ProductDto.toModel() = Product(
    id = id.required("id"),
    name = name.required("name"),
    label = "",
    categories = setOfNotNull(Category.entries.find { it.name.equals(category, ignoreCase = true) }),
    unit = "",
    price = sellPrice.required("sellPrice"),
    cost = buyPrice ?: 0,
    stock = cachedTotalStock ?: 0,
    stockUnit = "",
    minStock = lowStockThreshold ?: 0,
    supplier = supplierName.orEmpty(),
)

fun BatchDto.toModel(ofProduct: String) = ProductBatch(
    id = id.required("id"),
    productId = productId ?: ofProduct,
    code = batchCode.orEmpty(),
    quantity = qtyRemaining.required("qtyRemaining"),
    // A database DATE may arrive with a time part.
    expiry = expiryDate?.let { LocalDate.parse(it.take(ISO_DATE_LENGTH)) },
)

// A time without an offset is already local.
private fun parseDateTime(value: String): LocalDateTime {
    val parsed = DateTimeFormatter.ISO_DATE_TIME.parseBest(value, OffsetDateTime::from, LocalDateTime::from)
    return if (parsed is OffsetDateTime) {
        parsed.atZoneSameInstant(BUSINESS_ZONE).toLocalDateTime()
    } else {
        parsed as LocalDateTime
    }
}

// The PRD has no title or payment method; the note is the closest thing to a title.
fun TransactionDto.toModel() = Transaction(
    id = id.required("id"),
    title = note?.takeIf { it.isNotBlank() } ?: category.orEmpty(),
    dateTime = parseDateTime(transactionDate.required("transactionDate")),
    amount = amount.required("amount"),
    method = "",
    type = when (type.required("type")) {
        "INCOME" -> TransactionType.SALE
        "EXPENSE" -> TransactionType.PURCHASE
        else -> throw ApiException("Unknown transaction type: $type")
    },
    category = category.orEmpty(),
    note = note.orEmpty(),
)

// labels are the app's business type names, in BusinessType order.
class BusinessTypeCodes(private val labels: List<String>) {
    fun code(label: String): String = when (BusinessType.entries.getOrNull(labels.indexOf(label))) {
        BusinessType.FOOD -> "kuliner"
        BusinessType.GROCERY, BusinessType.FASHION -> "retail"
        BusinessType.SERVICE -> "jasa"
        BusinessType.OTHER, null -> "lainnya"
    }

    fun label(code: String): String {
        val type = when (code) {
            "kuliner" -> BusinessType.FOOD
            "retail" -> BusinessType.GROCERY
            "jasa" -> BusinessType.SERVICE
            else -> BusinessType.OTHER
        }
        return labels[type.ordinal]
    }
}

fun UserDto.toProfile(business: BusinessDto?, types: BusinessTypeCodes) = UserProfile(
    id = id.required("user.id"),
    ownerName = fullName.orEmpty(),
    businessName = business?.name.orEmpty(),
    businessType = business?.businessType?.let(types::label).orEmpty(),
    phone = phone.orEmpty(),
    // An unknown role gets the fewest rights.
    role = if (role == "OWNER") Role.OWNER else Role.STAFF,
    hasBusiness = business?.hasExistingBusiness,
    isPremium = business?.tier == "PREMIUM",
    dailyLimit = business?.dailyTxLimit ?: DailyUsage.FREE_LIMIT,
)
