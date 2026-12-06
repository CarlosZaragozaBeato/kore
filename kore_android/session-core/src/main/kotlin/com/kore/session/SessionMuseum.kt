package com.kore.session

import java.time.Instant
import java.util.UUID
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

data class MuseumEntryInput(
    val activityId: String,
    val title: String,
    val motive: String,
    val story: String,
    val tags: List<String>,
    val shoeId: String? = null,
)

data class MuseumMediaInput(
    val id: String,
    val type: String,
    val localPath: String,
    val displayName: String,
)

data class MuseumMedia(
    val id: String,
    val type: String,
    val localPath: String,
    val displayName: String,
    val addedAt: String,
)

data class MuseumEntry(
    val id: String,
    val activityId: String,
    val title: String,
    val motive: String,
    val story: String,
    val tags: List<String>,
    val shoeId: String?,
    val date: String,
    val distanceMeters: Double,
    val durationSeconds: Int,
    val sport: String,
    val createdAt: String,
    val media: List<MuseumMedia>,
)

fun SessionDocument.museumEntries(): List<MuseumEntry> = (root["museum"] as? JsonArray)
    .orEmpty()
    .mapNotNull { (it as? JsonObject)?.toMuseumEntry() }

fun SessionDocument.addMuseumEntry(
    input: MuseumEntryInput,
    id: String = UUID.randomUUID().toString(),
    now: Instant = Instant.now(),
): SessionDocument {
    val activity = activities().find { it.id == input.activityId }
        ?: throw IllegalArgumentException("Activity ${input.activityId} does not exist")
    val title = input.title.trim()
    val motive = input.motive.trim()
    val story = input.story.trim()
    require(title.isNotEmpty()) { "Museum title is required" }
    require(motive.isNotEmpty()) { "Museum motive is required" }
    require(story.isNotEmpty()) { "Museum story is required" }
    require(museumEntries().none { it.activityId == input.activityId }) { "This activity is already in the museum" }
    input.shoeId?.let { shoeId -> require(shoes().any { it.id == shoeId }) { "Shoe $shoeId does not exist" } }
    val tags = input.tags.map(String::trim).filter(String::isNotEmpty).distinct()
    val timestamp = now.toString()
    val entry = JsonObject(buildMap {
        put("id", JsonPrimitive(id))
        put("activityId", JsonPrimitive(activity.id))
        put("title", JsonPrimitive(title))
        put("motive", JsonPrimitive(motive))
        put("story", JsonPrimitive(story))
        put("tags", JsonArray(tags.map(::JsonPrimitive)))
        input.shoeId?.let { put("shoeIds", JsonArray(listOf(JsonPrimitive(it)))) }
        put("snapshot", JsonObject(buildMap {
            put("date", JsonPrimitive(activity.date))
            put("sport", JsonPrimitive(activity.sport))
            put("distanceMeters", JsonPrimitive(activity.distanceMeters))
            put("durationSeconds", JsonPrimitive(activity.durationSeconds))
            activity.elevationGainMeters?.let { put("elevationGainMeters", JsonPrimitive(it)) }
            activity.averageHeartRate?.let { put("averageHeartRate", JsonPrimitive(it)) }
        }))
        put("createdAt", JsonPrimitive(timestamp))
    })
    val current = root["museum"] as? JsonArray ?: JsonArray(emptyList())
    val profile = JsonObject(root.objectValue("profile").toMutableMap().apply { this["updatedAt"] = JsonPrimitive(timestamp) })
    return SessionImporter.fromObject(JsonObject(root.toMutableMap().apply {
        this["museum"] = JsonArray(current + entry)
        this["profile"] = profile
    }))
}

fun SessionDocument.updateMuseumEntry(
    id: String,
    input: MuseumEntryInput,
    now: Instant = Instant.now(),
): SessionDocument {
    require(input.title.isNotBlank()) { "Museum title is required" }
    require(input.motive.isNotBlank()) { "Museum motive is required" }
    require(input.story.isNotBlank()) { "Museum story is required" }
    input.shoeId?.let { shoeId -> require(shoes().any { it.id == shoeId }) { "Shoe $shoeId does not exist" } }
    val current = root["museum"] as? JsonArray ?: JsonArray(emptyList())
    var found = false
    val timestamp = now.toString()
    val updated = JsonArray(current.map { element ->
        val existing = element as? JsonObject
        if (existing?.textValue("id") != id) return@map element
        found = true
        require(existing.textValue("activityId") == input.activityId) { "Museum activity cannot be replaced" }
        JsonObject(existing.toMutableMap().apply {
            this["title"] = JsonPrimitive(input.title.trim())
            this["motive"] = JsonPrimitive(input.motive.trim())
            this["story"] = JsonPrimitive(input.story.trim())
            this["tags"] = JsonArray(input.tags.map(String::trim).filter(String::isNotEmpty).distinct().map(::JsonPrimitive))
            if (input.shoeId == null) remove("shoeIds") else this["shoeIds"] = JsonArray(listOf(JsonPrimitive(input.shoeId)))
            this["updatedAt"] = JsonPrimitive(timestamp)
        })
    })
    require(found) { "Museum entry $id does not exist" }
    return withMuseum(updated, root["personalBests"] as? JsonArray ?: JsonArray(emptyList()), timestamp)
}

fun SessionDocument.removeMuseumEntry(id: String, now: Instant = Instant.now()): SessionDocument {
    val current = root["museum"] as? JsonArray ?: JsonArray(emptyList())
    require(current.any { (it as? JsonObject)?.textValue("id") == id }) { "Museum entry $id does not exist" }
    val timestamp = now.toString()
    val museum = JsonArray(current.filterNot { (it as? JsonObject)?.textValue("id") == id })
    val records = JsonArray((root["personalBests"] as? JsonArray).orEmpty().map { element ->
        val record = element as? JsonObject
        if (record?.textValue("museumEntryId") != id) return@map element
        JsonObject(record.toMutableMap().apply { remove("museumEntryId") })
    })
    return withMuseum(museum, records, timestamp)
}

fun SessionDocument.addMuseumMedia(
    museumEntryId: String,
    media: List<MuseumMediaInput>,
    now: Instant = Instant.now(),
): SessionDocument {
    require(media.isNotEmpty()) { "At least one media file is required" }
    media.forEach {
        require(it.id.isNotBlank()) { "Media id is required" }
        require(it.type in setOf("image", "video")) { "Media type is invalid" }
        require(it.localPath.isNotBlank() && !it.localPath.startsWith('/')) { "Media path must be relative" }
        require(it.displayName.isNotBlank()) { "Media name is required" }
    }
    val current = root["museum"] as? JsonArray ?: JsonArray(emptyList())
    var found = false
    val timestamp = now.toString()
    val updated = JsonArray(current.map { element ->
        val existing = element as? JsonObject
        if (existing?.textValue("id") != museumEntryId) return@map element
        found = true
        val existingMedia = existing["media"] as? JsonArray ?: JsonArray(emptyList())
        val existingIds = existingMedia.mapNotNull { (it as? JsonObject)?.textValue("id") }.toSet()
        val additions = media.filterNot { it.id in existingIds }.map { input ->
            JsonObject(mapOf(
                "id" to JsonPrimitive(input.id),
                "type" to JsonPrimitive(input.type),
                "localPath" to JsonPrimitive(input.localPath),
                "displayName" to JsonPrimitive(input.displayName.trim()),
                "addedAt" to JsonPrimitive(timestamp),
            ))
        }
        JsonObject(existing.toMutableMap().apply { this["media"] = JsonArray(existingMedia + additions) })
    })
    require(found) { "Museum entry $museumEntryId does not exist" }
    val profile = JsonObject(root.objectValue("profile").toMutableMap().apply { this["updatedAt"] = JsonPrimitive(timestamp) })
    return SessionImporter.fromObject(JsonObject(root.toMutableMap().apply {
        this["museum"] = updated
        this["profile"] = profile
    }))
}

private fun JsonObject.toMuseumEntry(): MuseumEntry? {
    val snapshot = this["snapshot"] as? JsonObject ?: return null
    val media = (this["media"] as? JsonArray).orEmpty().mapNotNull { element ->
        val item = element as? JsonObject ?: return@mapNotNull null
        MuseumMedia(
            id = item.textValue("id") ?: return@mapNotNull null,
            type = item.textValue("type") ?: return@mapNotNull null,
            localPath = item.textValue("localPath") ?: return@mapNotNull null,
            displayName = item.textValue("displayName") ?: return@mapNotNull null,
            addedAt = item.textValue("addedAt").orEmpty(),
        )
    }
    return MuseumEntry(
        id = textValue("id") ?: return null,
        activityId = textValue("activityId") ?: return null,
        title = textValue("title") ?: return null,
        motive = textValue("motive") ?: return null,
        story = textValue("story") ?: return null,
        tags = (this["tags"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.content },
        shoeId = ((this["shoeIds"] as? JsonArray)?.firstOrNull() as? JsonPrimitive)?.content,
        date = snapshot.textValue("date") ?: return null,
        distanceMeters = snapshot["distanceMeters"]?.jsonPrimitive?.doubleOrNull ?: return null,
        durationSeconds = snapshot["durationSeconds"]?.jsonPrimitive?.intOrNull ?: return null,
        sport = snapshot.textValue("sport") ?: return null,
        createdAt = textValue("createdAt").orEmpty(),
        media = media,
    )
}

private fun SessionDocument.withMuseum(museum: JsonArray, records: JsonArray, timestamp: String): SessionDocument {
    val profile = JsonObject(root.objectValue("profile").toMutableMap().apply { this["updatedAt"] = JsonPrimitive(timestamp) })
    return SessionImporter.fromObject(JsonObject(root.toMutableMap().apply {
        this["museum"] = museum
        this["personalBests"] = records
        this["profile"] = profile
    }))
}
