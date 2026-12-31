package com.example.mimeproductivity.data.db

import androidx.room.TypeConverter
import com.example.mimeproductivity.model.Category
import java.time.LocalDate
import java.time.LocalDateTime

class Converters {
    @TypeConverter
    fun fromDate(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun toDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun fromDateTime(dateTime: LocalDateTime): String = dateTime.toString()

    @TypeConverter
    fun toDateTime(value: String): LocalDateTime = LocalDateTime.parse(value)

    // Order is kept because the first category is the product's main one.
    @TypeConverter
    fun fromCategories(categories: Set<Category>): String = categories.joinToString(",") { it.name }

    @TypeConverter
    fun toCategories(value: String): Set<Category> =
        value.split(",").filter { it.isNotEmpty() }.map(Category::valueOf).toSet()
}
