package com.example.mimeproductivity.core.util

// Semicolons and a byte order mark let spreadsheet apps with Indonesian settings open the file as is.
object Csv {
    private const val SEPARATOR = ";"
    private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')

    fun build(header: List<String>, rows: List<List<String>>): String = buildString {
        append('\uFEFF')
        (listOf(header) + rows).forEach { append(it.joinToString(SEPARATOR)).append("\r\n") }
    }

    // Typed text must not run as a spreadsheet formula, and may contain separators or new lines.
    fun text(value: String): String {
        val safe = if (value.firstOrNull() in FORMULA_STARTS) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
