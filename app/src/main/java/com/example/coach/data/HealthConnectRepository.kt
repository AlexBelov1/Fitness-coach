package com.example.coach.data

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.records.ExerciseSessionRecord
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime

class HealthConnectRepository(private val context: Context) {

    private val TAG = "HealthConnectRepo"

       fun isAvailable(): Boolean {
        return try {
            val status = HealthConnectClient.getSdkStatus(context)
            status == HealthConnectClient.SDK_AVAILABLE
        } catch (t: Throwable) {
            Log.e(TAG, "isAvailable failed: ${t.javaClass.simpleName}", t)
            false
        }
    }

    fun getClientOrNull(): HealthConnectClient? {
        return try {
            if (isAvailable()) HealthConnectClient.getOrCreate(context) else null
        } catch (t: Throwable) {
            Log.e(TAG, "getClientOrNull failed: ${t.javaClass.simpleName}", t)
            null
        }
    }
    fun getRequiredPermissions(): Set<String> {
        return try {
            setOf(
                HealthPermission.getReadPermission(WeightRecord::class),
                HealthPermission.getWritePermission(WeightRecord::class),
                HealthPermission.getReadPermission(StepsRecord::class),
                HealthPermission.getReadPermission(SleepSessionRecord::class),
                HealthPermission.getWritePermission(ExerciseSessionRecord::class)  // ← НОВОЕ
            )
        } catch (e: Exception) {
            Log.e(TAG, "getRequiredPermissions failed", e)
            emptySet()
        }
    }

    suspend fun hasAllPermissions(): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(getRequiredPermissions())
        } catch (e: Exception) {
            Log.e(TAG, "hasAllPermissions failed", e)
            false
        }
    }

    suspend fun readLatestWeight(): Double? {
        val client = getClientOrNull() ?: return null
        return try {
            val now = Instant.now()
            val start = now.minusSeconds(30L * 24 * 3600)
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, now)
                )
            )
            response.records.maxByOrNull { it.time }?.weight?.inKilograms
        } catch (e: Exception) {
            Log.e(TAG, "readLatestWeight failed", e)
            null
        }
    }

    suspend fun readTodaySteps(): Int {
        val client = getClientOrNull() ?: return 0
        return try {
            val startOfDay = ZonedDateTime.now().toLocalDate()
                .atStartOfDay(ZoneOffset.UTC).toInstant()
            val now = Instant.now()
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                )
            )
            response.records.sumOf { it.count.toInt() }
        } catch (e: Exception) {
            Log.e(TAG, "readTodaySteps failed", e)
            0
        }
    }

    suspend fun readLastNightSleepHours(): Double? {
        val client = getClientOrNull() ?: return null
        return try {
            val now = Instant.now()
            val start = now.minusSeconds(36L * 3600)
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, now)
                )
            )
            val latest = response.records.maxByOrNull { it.endTime }
            latest?.let {
                java.time.Duration.between(it.startTime, it.endTime).seconds / 3600.0
            }
        } catch (e: Exception) {
            Log.e(TAG, "readLastNightSleepHours failed", e)
            null
        }
    }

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
        } catch (e: Exception) {
            Log.e(TAG, "writeWeight failed", e)
        }
    }
        /**
     * Записывает силовую тренировку в Health Connect.
     * @param startTime — время начала тренировки (мс)
     * @param endTime — время окончания (мс)
     * @param title — название (например, "Всё тело A")
     */
    suspend fun writeExerciseSession(startTime: Long, endTime: Long, title: String) {
        val client = getClientOrNull() ?: return
        try {
            val startZdt = java.time.ZonedDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(startTime),
                java.time.ZoneId.systemDefault()
            )
            val endZdt = java.time.ZonedDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(endTime),
                java.time.ZoneId.systemDefault()
            )

            val record = ExerciseSessionRecord(
                metadata = androidx.health.connect.client.records.metadata.Metadata.manualEntry(),
                startTime = startZdt.toInstant(),
                startZoneOffset = startZdt.offset,
                endTime = endZdt.toInstant(),
                endZoneOffset = endZdt.offset,
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
                title = title
            )
            client.insertRecords(listOf(record))
        } catch (e: Exception) {
            Log.e(TAG, "writeExerciseSession failed", e)
        }
    }
}
