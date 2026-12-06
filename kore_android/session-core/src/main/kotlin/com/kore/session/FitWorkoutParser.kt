package com.kore.session

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow

data class ActivityRoutePoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val distanceMeters: Double? = null,
)

data class ActivityPaceSample(
    val distanceMeters: Double,
    val paceSecondsPerKm: Int,
)

data class ActivityHeartRateSample(
    val distanceMeters: Double,
    val beatsPerMinute: Int,
)

data class ActivityKilometer(
    val index: Int,
    val distanceMeters: Double,
    val paceSecondsPerKm: Int? = null,
    val ascentMeters: Int = 0,
    val descentMeters: Int = 0,
    val averageHeartRate: Int? = null,
) {
    val netElevationMeters: Int get() = ascentMeters - descentMeters
}

data class ActivityLap(
    val index: Int,
    val distanceMeters: Double,
    val durationSeconds: Int,
    val averageHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val ascentMeters: Int? = null,
    val descentMeters: Int? = null,
    val averageCadence: Int? = null,
    val averagePower: Int? = null,
    val trigger: String? = null,
) {
    val paceSecondsPerKm: Int?
        get() = if (distanceMeters <= 0 || durationSeconds <= 0) null else (durationSeconds / (distanceMeters / 1_000.0)).toInt()
}

data class ActivityDetails(
    val route: List<ActivityRoutePoint> = emptyList(),
    val paceSamples: List<ActivityPaceSample> = emptyList(),
    val heartRateSamples: List<ActivityHeartRateSample> = emptyList(),
    val kilometers: List<ActivityKilometer> = emptyList(),
    val laps: List<ActivityLap> = emptyList(),
    val totalDescentMeters: Int? = null,
    val maxHeartRate: Int? = null,
    val averageCadence: Int? = null,
    val maxCadence: Int? = null,
    val averagePower: Int? = null,
    val maxPower: Int? = null,
    val calories: Int? = null,
    val minAltitudeMeters: Double? = null,
    val maxAltitudeMeters: Double? = null,
    val averageTemperatureCelsius: Double? = null,
    val maxTemperatureCelsius: Double? = null,
    val fitPath: String? = null,
)

object FitWorkoutParser {
    private data class Field(val number: Int, val size: Int, val baseType: Int)
    private data class Definition(val globalMessage: Int, val order: ByteOrder, val fields: List<Field>, val developerSizes: List<Int>)
    private data class Record(
        val route: ActivityRoutePoint?,
        val distance: Double?,
        val speed: Double?,
        val heartRate: Int?,
        val altitude: Double?,
    )

    fun parse(bytes: ByteArray, fitPath: String? = null): ActivityDetails {
        require(bytes.size >= 12) { "FIT file is too short" }
        val headerSize = bytes[0].toInt() and 0xFF
        require(headerSize in 12..bytes.size && String(bytes, 8, 4, Charsets.US_ASCII) == ".FIT") { "Invalid FIT header" }
        val dataSize = ByteBuffer.wrap(bytes, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val end = (headerSize + dataSize).coerceAtMost(bytes.size)
        val definitions = mutableMapOf<Int, Definition>()
        val records = mutableListOf<Record>()
        val laps = mutableListOf<ActivityLap>()
        var session: Map<Int, Double> = emptyMap()
        var position = headerSize
        var lastTimestamp: Long? = null

        while (position < end) {
            val recordHeader = bytes[position++].toInt() and 0xFF
            val compressed = recordHeader and 0x80 != 0
            val localMessage = if (compressed) (recordHeader shr 5) and 0x03 else recordHeader and 0x0F
            if (!compressed && recordHeader and 0x40 != 0) {
                if (position + 5 > end) break
                position++
                val architecture = bytes[position++].toInt() and 0xFF
                val order = if (architecture == 0) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN
                val global = readUnsigned(bytes, position, 2, order).toInt()
                position += 2
                val count = bytes[position++].toInt() and 0xFF
                val fields = buildList {
                    repeat(count) {
                        if (position + 3 > end) return@repeat
                        add(Field(bytes[position].toInt() and 0xFF, bytes[position + 1].toInt() and 0xFF, bytes[position + 2].toInt() and 0xFF))
                        position += 3
                    }
                }
                val developerSizes = mutableListOf<Int>()
                if (recordHeader and 0x20 != 0 && position < end) {
                    val developerCount = bytes[position++].toInt() and 0xFF
                    repeat(developerCount) {
                        if (position + 3 <= end) {
                            developerSizes += bytes[position + 1].toInt() and 0xFF
                            position += 3
                        }
                    }
                }
                definitions[localMessage] = Definition(global, order, fields, developerSizes)
                continue
            }

            val definition = definitions[localMessage] ?: break
            val values = mutableMapOf<Int, Double>()
            definition.fields.forEach { field ->
                if (compressed && field.number == 253) return@forEach
                if (position + field.size > end) return@forEach
                decodeNumber(bytes, position, field, definition.order)?.let { values[field.number] = it }
                position += field.size
            }
            definition.developerSizes.forEach { size -> position = (position + size).coerceAtMost(end) }
            if (compressed) {
                val offset = recordHeader and 0x1F
                val previous = lastTimestamp
                if (previous != null) {
                    var timestamp = (previous and 0xFFFFFFE0L) + offset
                    if (timestamp <= previous) timestamp += 0x20
                    values[253] = timestamp.toDouble()
                    lastTimestamp = timestamp
                }
            } else {
                values[253]?.toLong()?.let { lastTimestamp = it }
            }

            when (definition.globalMessage) {
                20 -> records += parseRecord(values)
                19 -> laps += parseLap(values, laps.size + 1)
                18 -> session = values
            }
        }

        val route = sampleEvenly(records.mapNotNull(Record::route), 350)
        val pace = sampleEvenly(records.mapNotNull { record ->
            val distance = record.distance ?: return@mapNotNull null
            val speed = record.speed ?: return@mapNotNull null
            if (speed <= 0.2) null else ActivityPaceSample(distance, (1_000.0 / speed).toInt().coerceIn(120, 1_800))
        }, 160)
        val heartRate = sampleEvenly(records.mapNotNull { record ->
            val distance = record.distance ?: return@mapNotNull null
            val bpm = record.heartRate ?: return@mapNotNull null
            ActivityHeartRateSample(distance, bpm)
        }, 160)
        return ActivityDetails(
            route = route,
            paceSamples = pace,
            heartRateSamples = heartRate,
            kilometers = buildKilometers(records),
            laps = laps,
            totalDescentMeters = session.scaledInt(23),
            maxHeartRate = session.rawInt(17),
            averageCadence = session.rawInt(18),
            maxCadence = session.rawInt(19),
            averagePower = session.rawInt(20),
            maxPower = session.rawInt(21),
            calories = session.rawInt(11),
            minAltitudeMeters = session.scaled(127, 5.0, 500.0) ?: session.scaled(38, 5.0, 500.0),
            maxAltitudeMeters = session.scaled(126, 5.0, 500.0) ?: session.scaled(49, 5.0, 500.0),
            averageTemperatureCelsius = session[57],
            maxTemperatureCelsius = session[58],
            fitPath = fitPath,
        )
    }

    private fun parseRecord(values: Map<Int, Double>): Record {
        val latitude = values[0]?.let(::semicirclesToDegrees)
        val longitude = values[1]?.let(::semicirclesToDegrees)
        val altitude = values.scaled(78, 5.0, 500.0) ?: values.scaled(2, 5.0, 500.0)
        val route = if (latitude != null && longitude != null && latitude in -90.0..90.0 && longitude in -180.0..180.0) {
            ActivityRoutePoint(latitude, longitude, altitude, values.scaled(5, 100.0))
        } else null
        return Record(
            route = route,
            distance = values.scaled(5, 100.0),
            speed = values.scaled(73, 1_000.0) ?: values.scaled(6, 1_000.0),
            heartRate = values.rawInt(3),
            altitude = altitude,
        )
    }

    private data class KilometerAccumulator(
        var maximumDistance: Double = 0.0,
        val paces: MutableList<Int> = mutableListOf(),
        val heartRates: MutableList<Int> = mutableListOf(),
        var ascent: Double = 0.0,
        var descent: Double = 0.0,
    )

    private fun buildKilometers(records: List<Record>): List<ActivityKilometer> {
        val buckets = sortedMapOf<Int, KilometerAccumulator>()
        var previousAltitude: Double? = null
        records.forEach { record ->
            val distance = record.distance ?: return@forEach
            val index = kotlin.math.ceil(distance.coerceAtLeast(1.0) / 1_000.0).toInt().coerceAtLeast(1)
            val bucket = buckets.getOrPut(index, ::KilometerAccumulator)
            bucket.maximumDistance = maxOf(bucket.maximumDistance, distance)
            record.speed?.takeIf { it > 0.2 }?.let { bucket.paces += (1_000.0 / it).toInt().coerceIn(120, 1_800) }
            record.heartRate?.let(bucket.heartRates::add)
            val altitude = record.altitude
            val previous = previousAltitude
            if (altitude != null && previous != null) {
                val delta = altitude - previous
                if (delta > 0) bucket.ascent += delta else bucket.descent -= delta
            }
            if (altitude != null) previousAltitude = altitude
        }
        return buckets.map { (index, bucket) ->
            ActivityKilometer(
                index = index,
                distanceMeters = (bucket.maximumDistance - (index - 1) * 1_000.0).coerceIn(0.0, 1_000.0),
                paceSecondsPerKm = bucket.paces.takeIf(List<Int>::isNotEmpty)?.average()?.toInt(),
                ascentMeters = bucket.ascent.toInt(),
                descentMeters = bucket.descent.toInt(),
                averageHeartRate = bucket.heartRates.takeIf(List<Int>::isNotEmpty)?.average()?.toInt(),
            )
        }
    }

    private fun parseLap(values: Map<Int, Double>, index: Int): ActivityLap = ActivityLap(
        index = index,
        distanceMeters = values.scaled(9, 100.0) ?: 0.0,
        durationSeconds = (values.scaled(8, 1_000.0) ?: values.scaled(7, 1_000.0) ?: 0.0).toInt(),
        averageHeartRate = values.rawInt(15),
        maxHeartRate = values.rawInt(16),
        ascentMeters = values.scaledInt(21),
        descentMeters = values.scaledInt(22),
        averageCadence = values.rawInt(17),
        averagePower = values.rawInt(19),
        trigger = values.rawInt(24)?.let(::lapTrigger),
    )

    private fun lapTrigger(value: Int): String = when (value) {
        0 -> "manual"
        1 -> "time"
        2 -> "distance"
        3 -> "position_start"
        4 -> "position_lap"
        5 -> "position_waypoint"
        6 -> "position_marked"
        7 -> "session_end"
        8 -> "fitness_equipment"
        else -> "other"
    }

    private fun decodeNumber(bytes: ByteArray, offset: Int, field: Field, order: ByteOrder): Double? {
        val type = field.baseType and 0x1F
        if (field.size <= 0) return null
        return when (type) {
            0, 2, 10, 13 -> (bytes[offset].toInt() and 0xFF).takeUnless { it == 0xFF || type == 10 && it == 0 }?.toDouble()
            1 -> bytes[offset].toInt().takeUnless { it == 0x7F }?.toDouble()
            3 -> readSigned(bytes, offset, 2, order).takeUnless { it == 0x7FFFL }?.toDouble()
            4, 11 -> readUnsigned(bytes, offset, 2, order).takeUnless { it == 0xFFFFL || type == 11 && it == 0L }?.toDouble()
            5 -> readSigned(bytes, offset, 4, order).takeUnless { it == 0x7FFFFFFFL }?.toDouble()
            6, 12 -> readUnsigned(bytes, offset, 4, order).takeUnless { it == 0xFFFFFFFFL || type == 12 && it == 0L }?.toDouble()
            8 -> ByteBuffer.wrap(bytes, offset, 4).order(order).float.takeUnless(Float::isNaN)?.toDouble()
            9 -> ByteBuffer.wrap(bytes, offset, 8).order(order).double.takeUnless(Double::isNaN)
            else -> null
        }
    }

    private fun readUnsigned(bytes: ByteArray, offset: Int, size: Int, order: ByteOrder): Long {
        var result = 0L
        repeat(size) { index ->
            val source = if (order == ByteOrder.LITTLE_ENDIAN) offset + index else offset + size - 1 - index
            result = result or ((bytes[source].toLong() and 0xFF) shl (8 * index))
        }
        return result
    }

    private fun readSigned(bytes: ByteArray, offset: Int, size: Int, order: ByteOrder): Long {
        val unsigned = readUnsigned(bytes, offset, size, order)
        val signBit = 1L shl (size * 8 - 1)
        return if (unsigned and signBit != 0L) unsigned - (1L shl (size * 8)) else unsigned
    }

    private fun semicirclesToDegrees(value: Double): Double = value * 180.0 / 2.0.pow(31)
    private fun Map<Int, Double>.scaled(field: Int, scale: Double, offset: Double = 0.0): Double? = this[field]?.let { it / scale - offset }
    private fun Map<Int, Double>.rawInt(field: Int): Int? = this[field]?.toInt()
    private fun Map<Int, Double>.scaledInt(field: Int): Int? = this[field]?.toInt()

    private fun <T> sampleEvenly(values: List<T>, maximum: Int): List<T> {
        if (values.size <= maximum) return values
        return List(maximum) { index -> values[index * (values.lastIndex) / (maximum - 1)] }
    }
}
