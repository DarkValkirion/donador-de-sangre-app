package com.ipn.upiicsa.donatesdesangre.util

import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object DateUtils {
    private val BLOOD_TYPES = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
    fun getBloodTypes() = BLOOD_TYPES

    fun generateFolio(timestamp: Long = System.currentTimeMillis()): String {
        val dateStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(timestamp))
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val randomPart = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "SOL-$dateStr-$randomPart"
    }

    fun formatFullDateTime(timestamp: Long): String {
        return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    fun formatSteppedTime(timestamp: Long): String {
        val zone = ZoneId.systemDefault()
        val itemDate = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
        val daysDiff = ChronoUnit.DAYS.between(itemDate, today)

        return when {
            daysDiff <= 0L -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
            daysDiff == 1L -> "ayer"
            daysDiff == 2L -> "anteayer"
            daysDiff in 3L..7L -> {
                val dayFormat = SimpleDateFormat("EEEE", Locale("es", "MX"))
                dayFormat.format(Date(timestamp)).lowercase()
            }
            else -> SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(timestamp))
        }
    }
}
