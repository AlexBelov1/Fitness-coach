package com.example.coach.data

import androidx.health.connect.client.records.metadata.manualEntry
import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Mass
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime

class HealthConnectRepository(private val context: Context) {

    /** Проверяет, доступен ли Health Connect на устройстве. */
    fun isAvailable(): Boolean {
        val status = HealthConnectClient.getSdkStatus(context)
        return status == HealthConnectClient.SDK_AVAILABLE
    }

    /** Возвращает клиент Health Connect или null, если он недоступен. */
    fun getClientOrNull(): HealthConnectClient? {
        return if (isAvailable()) {
            HealthConnectClient.getOrCreate(context)
        } else null
    }

    /** Список разрешений, которые нужно запросить у пользователя. */
    fun getRequiredPermissions(): Set<String> = setOf(
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(WeightRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class)
    )

    /** Проверяет, выданы ли уже все необходимые разрешения. */
    suspend fun hasAllPermissions(): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(getRequiredPermissions())
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Читает последнюю запись веса из Health Connect.
     * Возвращает вес в кг или null, если записей нет.
     */
    suspend fun readLatestWeight(): Double? {
        val client = getClientOrNull() ?: return null
        return try {
            val now = Instant.now()
            val start = now.minusSeconds(30L * 24 * 3600) // последние 30 дней
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, now)
                )
            )
            response.records
                .maxByOrNull { it.time }
                ?.weight?.inKilograms
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Читает суммарное количество шагов за сегодня.
     */
    suspend fun readTodaySteps(): Int {
        val client = getClientOrNull() ?: return 0
        return try {
            val startOfDay = ZonedDateTime.now()
                .toLocalDate()
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
            val now = Instant.now()
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                )
            )
            response.records.sumOf { it.count.toInt() }
        } catch (_: Exception) {
            0
        }
    }

    /**
     * Читает длительность сна за прошлую ночь (в часах).
     * Возвращает часы или null, если записей нет.
     */
    suspend fun readLastNightSleepHours(): Double? {
        val client = getClientOrNull() ?: return null
        return try {
            val now = Instant.now()
            val start = now.minusSeconds(36L * 3600) // последние 36 часов
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, now)
                )
            )
            val latest = response.records.maxByOrNull { it.endTime }
            latest?.let {
                val durationSeconds = java.time.Duration.between(it.startTime, it.endTime).seconds
                durationSeconds / 3600.0
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Записывает вес в Health Connect.
     */
    suspend fun writeWeight(kg: Double) {
        val client = getClientOrNull() ?: return
        try {
            val time = ZonedDateTime.now().withNano(0)
            val record = WeightRecord(
                metadata = androidx.health.connect.client.records.metadata.Metadata.manualEntry(),
                weight = Mass.kilograms(kg),
                time = time.toInstant(),
                zoneOffset = time.offset
            )
            client.insertRecords(listOf(record))
        } catch (_: Exception) {
            // игнорируем ошибки записи (нет разрешения, клиент недоступен и т.п.)
        }
    }
}
