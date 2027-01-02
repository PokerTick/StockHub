package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.remote.dto.BatchDto
import com.example.mimeproductivity.data.remote.dto.BusinessDto
import com.example.mimeproductivity.data.remote.dto.GuideStepDto
import com.example.mimeproductivity.data.remote.dto.ModuleDto
import com.example.mimeproductivity.data.remote.dto.MovementDto
import com.example.mimeproductivity.data.remote.dto.ProductDto
import com.example.mimeproductivity.data.remote.dto.TransactionDto
import com.example.mimeproductivity.data.remote.dto.UserDto
import com.example.mimeproductivity.model.ArticleSection
import com.example.mimeproductivity.model.BusinessType
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.DailyUsage
import com.example.mimeproductivity.model.GuideArticle
import com.example.mimeproductivity.model.GuideCategory
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideNote
import com.example.mimeproductivity.model.GuideStep
import com.example.mimeproductivity.model.GuideTask
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.Sale
import com.example.mimeproductivity.model.StaffMember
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

internal const val PREMIUM_TIER = "PREMIUM"

private const val ISO_DATE_LENGTH = 10

private fun <T : Any> T?.required(field: String): T =
    this ?: throw ApiException("Missing field: $field")

// The server stores the category as free text and its own data uses these Indonesian names.
fun Category.toApi() = when (this) {
    Category.GROCERY -> "Sembako"
    Category.FOOD -> "Makanan"
    Category.DRINK -> "Minuman"
}

// unit, label, photo and barcode are not part of the server's product.
fun ProductDto.toModel() = Product(
    id = id.required("id"),
    name = name.required("name"),
    label = "",
    categories = setOfNotNull(Category.entries.find { it.toApi().equals(category, ignoreCase = true) }),
    unit = "",
    price = sellPrice.required("sellPrice"),
    cost = buyPrice ?: 0,
    stock = cachedTotalStock ?: 0,
    stockUnit = "",
    minStock = lowStockThreshold ?: 0,
    supplier = supplierName.orEmpty(),
)

fun BatchDto.toModel() = ProductBatch(
    id = id.required("id"),
    productId = productId.required("productId"),
    code = batchCode.orEmpty(),
    quantity = qtyRemaining.required("qtyRemaining"),
    // A database DATE may arrive with a time part.
    expiry = expiryDate?.let { LocalDate.parse(it.take(ISO_DATE_LENGTH)) },
)

fun MovementDto.toSale() = Sale(
    productId = productId.required("productId"),
    // Stock leaving is negative on the server.
    quantity = -qtyChange.required("qtyChange"),
    date = parseDateTime(createdAt.required("createdAt")).toLocalDate(),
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

// The API has no title or payment method, so the first line of the note holds the title.
fun TransactionDto.toModel() = Transaction(
    id = id.required("id"),
    title = note?.lineSequence()?.first()?.takeIf { it.isNotBlank() } ?: category.orEmpty(),
    dateTime = parseDateTime(transactionDate.required("transactionDate")),
    amount = amount.required("amount"),
    method = "",
    type = when (type.required("type")) {
        "INCOME" -> TransactionType.SALE
        "EXPENSE" -> TransactionType.PURCHASE
        else -> throw ApiException("Unknown transaction type: $type")
    },
    category = category.orEmpty(),
    note = note.orEmpty().substringAfter('\n', ""),
    // The server counts the daily limit by entry time, not by the date the owner picked.
    createdOn = parseDateTime(createdAt ?: transactionDate.required("transactionDate")).toLocalDate(),
)

fun GuideStepDto.toModel() = GuideStep(
    id = id.required("step.id"),
    title = title.orEmpty(),
    summary = summary.orEmpty(),
    tasks = tasks.orEmpty().map { GuideTask(it.id.required("task.id"), it.title.orEmpty()) },
)

fun ModuleDto.toModel() = GuideModule(
    id = id.required("module.id"),
    title = title.orEmpty(),
    info = info.orEmpty(),
    category = GuideCategory.entries.find { it.name == category }
        ?: throw ApiException("Unknown guide category: $category"),
    note = GuideNote.entries.find { it.name == note } ?: GuideNote.RECOMMENDED,
    noteText = noteText.orEmpty(),
    progress = progress ?: 0,
)

fun ModuleDto.toArticle() = GuideArticle(
    moduleId = id.required("module.id"),
    sections = sections.orEmpty().map { ArticleSection(it.heading.orEmpty(), it.body.orEmpty()) },
)

// labels are the app's business type names, in BusinessType order.
class BusinessTypeCodes(private val labels: List<String>) {
    fun code(label: String): String =
        (BusinessType.entries.getOrNull(labels.indexOf(label)) ?: BusinessType.OTHER).name

    fun label(code: String): String {
        val type = BusinessType.entries.find { it.name == code } ?: BusinessType.OTHER
        return labels[type.ordinal]
    }
}

// The app shows and compares staff numbers without the country code.
fun UserDto.toStaff(): StaffMember? =
    phone?.let { StaffMember(fullName.orEmpty(), it.removePrefix("+62")) }

fun UserDto.toProfile(business: BusinessDto?, types: BusinessTypeCodes) = UserProfile(
    id = id.required("user.id"),
    ownerName = fullName.orEmpty(),
    businessName = business?.name.orEmpty(),
    businessType = business?.businessType?.let(types::label).orEmpty(),
    phone = phone.orEmpty(),
    // An unknown role gets the fewest rights.
    role = if (role == "OWNER") Role.OWNER else Role.STAFF,
    hasBusiness = business?.hasExistingBusiness,
    isPremium = business?.tier == PREMIUM_TIER,
    dailyLimit = business?.dailyTxLimit ?: DailyUsage.FREE_LIMIT,
)
