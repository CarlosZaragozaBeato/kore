package com.kore.session

import java.io.File
import java.io.ByteArrayOutputStream
import java.time.Instant
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

class SessionContractTest {
    @Test fun `legacy planning fields survive session import and export`() {
        val original = SessionFactory.create("Runner")
        val fields = mapOf("weekExercises" to JsonArray(listOf(JsonPrimitive("preserved"))),
            "acceptedWeeks" to JsonArray(listOf(JsonPrimitive("2026-11-30"))),
            "exerciseTemplates" to JsonArray(listOf(JsonPrimitive("preserved"))))
        val imported = SessionImporter.fromObject(JsonObject(original.root + fields))
        val reopened = SessionImporter.fromJson(imported.toJson())
        fields.forEach { (key, value) -> assertEquals(value, reopened.root[key]) }
    }
    @Test
    fun `factory creates an empty runner archive without provider coupling`() {
        val session = SessionFactory.create("Carlos", Instant.parse("2026-11-18T10:00:00Z"))

        assertEquals(2, session.version)
        assertEquals("Carlos", session.profileLabel)
        assertEquals(0, session.inventory().activities)
        assertEquals(0, session.inventory().museumEntries)
        assertEquals(0, session.inventory().personalBests)
        assertEquals(0, session.inventory().shoes)
        assertEquals(0, session.inventory().sources)
    }

    @Test
    fun `round trip preserves unknown data`() {
        val original = SessionFactory.create("Carlos")
        val extended = JsonObject(
            original.root.toMutableMap().apply {
                this["futureFeature"] = JsonObject(
                    mapOf("nested" to JsonArray(listOf(JsonPrimitive("keep")))),
                )
            },
        )

        val restored = SessionImporter.fromJson(SessionDocument(extended).toJson())

        assertEquals(extended, restored.root)
        assertTrue("futureFeature" in restored.inventory().unknownTopLevelKeys)
    }

    @Test
    fun `future sessions are rejected before persistence`() {
        val current = SessionFactory.create("Carlos")
        val future = JsonObject(
            current.root.toMutableMap().apply {
                this["koreSession"] = JsonPrimitive(99)
            },
        )

        assertFailsWith<SessionFormatException> {
            SessionImporter.fromObject(future)
        }
    }

    @Test
    fun `version one is migrated without filtering legacy or unknown data`() {
        val current = SessionFactory.create("Carlos")
        val legacy = JsonObject(
            current.root.toMutableMap().apply {
                this["koreSession"] = JsonPrimitive(1)
                this.remove("activities")
                this.remove("museum")
                this.remove("personalBests")
                this.remove("sources")
                this["workouts"] = JsonArray(listOf(JsonObject(mapOf("id" to JsonPrimitive("old")))))
                this["legacyPlan"] = JsonPrimitive("keep")
            },
        )

        val migrated = SessionImporter.fromObject(legacy)

        assertEquals(2, migrated.version)
        assertEquals(1, migrated.inventory().activities)
        assertEquals("keep", migrated.root["legacyPlan"]?.jsonPrimitive?.content)
    }

    @Test
    fun `atomic store writes a readable session`() {
        val directory = createTempDirectory("kore-session-").toFile()
        try {
            val file = File(directory, "nested/active.kore.json")
            SessionFileStore.writeAtomically(file, SessionFactory.create("Carlos"))
            assertEquals("Carlos", SessionFileStore.read(file).profileLabel)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `shoe lifecycle preserves future fields and moves it to history`() {
        val original = SessionFactory.create("Carlos")
        val input = ShoeInput(
            name = "  Nike Vaporfly 3 ",
            type = "Competición",
            acquiredAt = "2026-11-19",
            currentKm = 12.5,
            limitKm = 350.0,
            purchasePrice = 259.99,
            usagePhases = listOf(
                ShoeUsagePhase(0.0, 200.0, "Series y competición"),
                ShoeUsagePhase(200.0, null, "Rodajes rápidos"),
            ),
            ratings = ShoeRatings(4.5, 5.0, 4.0, 4.5, 4.0),
        )
        val added = original.addShoe(input, "shoe-1", Instant.parse("2026-11-19T10:00:00Z"))
        val withFutureField = SessionDocument(JsonObject(added.root.toMutableMap().apply {
            val shoe = (this["shoes"] as JsonArray).single() as JsonObject
            this["shoes"] = JsonArray(listOf(JsonObject(shoe + ("futureShoeField" to JsonPrimitive("keep")))))
        }))

        val edited = withFutureField.updateShoe(
            "shoe-1",
            input.copy(currentKm = 42.0),
            Instant.parse("2026-11-20T10:00:00Z"),
        )
        val retired = edited.retireShoe("shoe-1", Instant.parse("2026-11-21T10:00:00Z"))

        assertEquals(42.0, retired.shoes().single().currentKm)
        assertEquals("retired", retired.shoes().single().status)
        assertEquals("keep", ((retired.root["shoes"] as JsonArray).single() as JsonObject)["futureShoeField"]?.jsonPrimitive?.content)
        assertEquals(1, retired.inventory().shoes)
        assertEquals(0, retired.removeShoe("shoe-1", Instant.parse("2026-11-22T10:00:00Z")).inventory().shoes)
    }

    @Test
    fun `manual activity can become a museum snapshot`() {
        val session = SessionFactory.create("Carlos")
        val withActivity = session.addActivity(
            ActivityInput("Test 10K", "Running", "2026-11-20", 2_340, 10_000.0, 85, 168),
            id = "activity-1",
            now = Instant.parse("2026-11-20T10:00:00Z"),
        )
        val withMuseumEntry = withActivity.addMuseumEntry(
            MuseumEntryInput(
                activityId = "activity-1",
                title = "El test que salió bien",
                motive = "Memorable",
                story = "Ritmo estable y final fuerte.",
                tags = listOf("test", "10k", "test"),
            ),
            id = "museum-1",
            now = Instant.parse("2026-11-20T11:00:00Z"),
        )

        assertEquals(1, withMuseumEntry.inventory().activities)
        assertEquals(1, withMuseumEntry.inventory().museumEntries)
        assertEquals(10_000.0, withMuseumEntry.museumEntries().single().distanceMeters)
        assertEquals(listOf("test", "10k"), withMuseumEntry.museumEntries().single().tags)
        val withMedia = withMuseumEntry.addMuseumMedia(
            "museum-1",
            listOf(MuseumMediaInput("media-1", "image", "museum/museum-1/media-1.jpg", "meta.jpg")),
            Instant.parse("2026-11-20T12:00:00Z"),
        )
        assertEquals("meta.jpg", withMedia.museumEntries().single().media.single().displayName)
        val editedMuseum = withMedia.updateMuseumEntry(
            "museum-1",
            MuseumEntryInput("activity-1", "Título editado", "PB", "Historia editada", listOf("10k")),
            Instant.parse("2026-11-20T13:00:00Z"),
        )
        assertEquals("Título editado", editedMuseum.museumEntries().single().title)
        val withoutMuseum = editedMuseum.removeMuseumEntry("museum-1", Instant.parse("2026-11-20T14:00:00Z"))
        assertEquals(0, withoutMuseum.inventory().museumEntries)
        assertEquals(1, withoutMuseum.inventory().activities)
        assertFailsWith<IllegalArgumentException> {
            withMuseumEntry.addMuseumEntry(
                MuseumEntryInput("activity-1", "Duplicada", "PB", "No debe entrar", emptyList()),
            )
        }
    }

    @Test
    fun `personal best history derives the current record and links museum evidence`() {
        val session = SessionFactory.create("Carlos")
            .addActivity(
                ActivityInput("Carrera 10K", "running", "2026-11-20", 2_340, 10_000.0),
                id = "activity-pb",
                now = Instant.parse("2026-11-20T08:00:00Z"),
            )
            .addMuseumEntry(
                MuseumEntryInput("activity-pb", "Mi mejor 10K", "PB", "Un día redondo", listOf("10k")),
                id = "museum-pb",
                now = Instant.parse("2026-11-20T09:00:00Z"),
            )
            .addPersonalBest(
                PersonalBestInput(10_000.0, 2_400_000, "2025-10-01", "official_race"),
                id = "pb-old",
                now = Instant.parse("2026-11-20T10:00:00Z"),
            )

        val updated = session.addPersonalBest(
            PersonalBestInput(
                distanceMeters = 10_000.0,
                durationMillis = 2_340_000,
                achievedAt = "2026-11-20",
                evidenceType = "official_race",
                activityId = "activity-pb",
                museumEntryId = "museum-pb",
            ),
            id = "pb-current",
            now = Instant.parse("2026-11-20T11:00:00Z"),
        )

        assertEquals(2, updated.inventory().personalBests)
        assertEquals("pb-current", updated.currentPersonalBests().single().id)
        assertEquals("museum-pb", updated.currentPersonalBests().single().museumEntryId)
        val museumJson = (updated.root["museum"] as JsonArray).single() as JsonObject
        assertEquals("pb-current", (museumJson["personalBestIds"] as JsonArray).single().jsonPrimitive.content)
        val edited = updated.updatePersonalBest(
            "pb-current",
            PersonalBestInput(10_000.0, 2_330_000, "2026-11-20", "training", "activity-pb", "museum-pb", "Editada"),
            Instant.parse("2026-11-20T12:00:00Z"),
        )
        assertEquals(2_330_000, edited.personalBests().find { it.id == "pb-current" }?.durationMillis)
        val removed = edited.removePersonalBest("pb-current", Instant.parse("2026-11-20T13:00:00Z"))
        assertEquals(1, removed.inventory().personalBests)
        val unlinkedMuseum = (removed.root["museum"] as JsonArray).single() as JsonObject
        assertTrue((unlinkedMuseum["personalBestIds"] as JsonArray).isEmpty())
    }

    @Test
    fun `suunto adapter imports workout pages idempotently`() {
        val page = """
            {"error":null,"payload":[{
              "workoutKey":"67604889401b942184624cb8",
              "activityId":1,
              "startTime":1795161600000,
              "totalTime":3600,
              "totalDistance":10000.0,
              "totalAscent":120.5,
              "timeOffsetInMinutes":60,
              "hrdata":{"workoutAvgHR":145}
            }]}
        """.trimIndent()
        val imports = SuuntoWorkoutAdapter.parsePage(page, Instant.parse("2026-11-20T08:00:00Z"))
        val once = SessionFactory.create("Carlos").importActivities(imports)
        val twice = once.importActivities(imports.map { it.copy(distanceMeters = 10_050.0) })

        assertEquals(1, twice.inventory().activities)
        val activity = twice.activities().single()
        assertEquals("suunto", activity.sourceType)
        assertEquals("67604889401b942184624cb8", activity.externalId)
        assertEquals("running", activity.sport)
        assertEquals(10_050.0, activity.distanceMeters)
        assertEquals(145, activity.averageHeartRate)
    }

    @Test
    fun `fit parser extracts route pace laps and session metrics`() {
        val details = FitWorkoutParser.parse(sampleFit(), "activity-details/suunto/workout.fit")

        assertEquals(2, details.route.size)
        assertEquals(2, details.paceSamples.size)
        assertEquals(2, details.heartRateSamples.size)
        assertEquals(150, details.kilometers.single().averageHeartRate)
        assertEquals(10, details.kilometers.single().ascentMeters)
        assertEquals(0, details.kilometers.single().descentMeters)
        assertEquals(1, details.laps.size)
        assertEquals(1_000.0, details.laps.single().distanceMeters)
        assertEquals(300, details.laps.single().durationSeconds)
        assertEquals(150, details.laps.single().averageHeartRate)
        assertEquals("distance", details.laps.single().trigger)
        assertEquals(72, details.totalDescentMeters)
        assertEquals(181, details.maxHeartRate)
        assertEquals(174, details.averageCadence)
        assertEquals(315, details.averagePower)
        assertEquals(650, details.calories)
        assertEquals("activity-details/suunto/workout.fit", details.fitPath)
    }

    @Test
    fun `activity details survive the compact session round trip`() {
        val imported = ImportedActivity(
            externalId = "67604889401b942184624cb8",
            provider = "suunto",
            title = "Running",
            sport = "running",
            date = "2026-11-20",
            startedAt = "2026-11-20T08:00:00Z",
            durationSeconds = 300,
            distanceMeters = 1_000.0,
            importedAt = "2026-11-20T09:00:00Z",
        )
        val details = FitWorkoutParser.parse(sampleFit(), "activity-details/suunto/workout.fit")
        val session = SessionFactory.create("Carlos")
            .importActivities(listOf(imported))
            .addActivityDetails("suunto", imported.externalId, details)

        val restored = SessionImporter.fromJson(session.toJson()).activities().single().details

        assertEquals(details, restored)
    }

    @Test
    fun `activity cleanup keeps museum and personal best evidence`() {
        val session = SessionFactory.create("Carlos")
            .addActivity(ActivityInput("Protegida", "running", "2026-11-19", 1_800, 5_000.0), id = "protected")
            .addActivity(ActivityInput("Manual sin vínculo", "running", "2026-11-18", 1_000, 3_000.0), id = "manual-unlinked")
            .addMuseumEntry(
                MuseumEntryInput("protected", "Mi carrera", "PB", "Recuerdo", emptyList()),
                id = "museum-protected",
            )
            .addPersonalBest(
                PersonalBestInput(5_000.0, 1_800_000, "2026-11-19", "training", "protected", "museum-protected"),
                id = "pb-protected",
            )
            .importActivities(listOf(
                ImportedActivity(
                    externalId = "bulk-load",
                    provider = "suunto",
                    title = "Carga accidental",
                    sport = "running",
                    date = "2026-11-20",
                    startedAt = "2026-11-20T08:00:00Z",
                    durationSeconds = 2_000,
                    distanceMeters = 6_000.0,
                    importedAt = "2026-11-20T09:00:00Z",
                ),
            ))

        assertEquals(listOf("suunto:bulk-load"), session.unlinkedActivities().map { it.id })

        val cleaned = session.removeUnlinkedActivities(Instant.parse("2026-11-20T20:00:00Z"))

        assertEquals(listOf("protected", "manual-unlinked"), cleaned.activities().map { it.id })
        assertEquals("protected", cleaned.museumEntries().single().activityId)
        assertEquals("protected", cleaned.personalBests().single().activityId)
    }

    @Test
    fun `shoe phases and notes are optional`() {
        val updated = SessionFactory.create("Carlos").addShoe(
            ShoeInput(
                name = "ASICS Novablast 5",
                type = "diaria",
                acquiredAt = "2026-11-20",
                currentKm = 0.0,
                limitKm = 700.0,
                purchasePrice = 149.95,
                usagePhases = emptyList(),
                ratings = ShoeRatings(3.0, 3.0, 3.0, 3.0, 3.0),
                notes = null,
            ),
            id = "shoe-without-optional-fields",
            now = Instant.parse("2026-11-20T12:00:00Z"),
        )

        assertTrue(updated.shoes().single().usagePhases.isEmpty())
        assertEquals(null, updated.shoes().single().notes)
    }

    @Test
    fun `shoe kilometers are added without replacing its history`() {
        val input = ShoeInput(
            name = "ASICS Novablast 5",
            type = "diaria",
            acquiredAt = "2026-11-20",
            currentKm = 12.0,
            limitKm = 700.0,
            purchasePrice = 149.95,
            usagePhases = emptyList(),
            ratings = ShoeRatings(3.0, 3.0, 3.0, 3.0, 3.0),
        )
        val updated = SessionFactory.create("Carlos")
            .addShoe(input, "shoe-1", Instant.parse("2026-11-20T08:00:00Z"))
            .addShoeKilometers("shoe-1", 10.5, "entry-1", Instant.parse("2026-11-20T18:00:00Z"))
            .updateShoe("shoe-1", input.copy(limitKm = 750.0, currentKm = 22.5), Instant.parse("2026-11-20T19:00:00Z"))

        assertEquals(22.5, updated.shoes().single().currentKm)
        assertEquals(10.5, updated.shoes().single().distanceEntries.single().kilometers)
        assertEquals("entry-1", updated.shoes().single().distanceEntries.single().id)
        val corrected = updated.removeShoeKilometers("shoe-1", "entry-1")
        assertEquals(12.0, corrected.shoes().single().currentKm)
        assertTrue(corrected.shoes().single().distanceEntries.isEmpty())
    }

}

private fun sampleFit(): ByteArray {
    val data = ByteArrayOutputStream()

    data.definition(0, 20, listOf(
        FitField(0, 4, 0x85),
        FitField(1, 4, 0x85),
        FitField(2, 2, 0x84),
        FitField(3, 1, 0x02),
        FitField(5, 4, 0x86),
        FitField(6, 2, 0x84),
    ))
    data.write(0)
    data.i32(degreesToSemicircles(40.4168))
    data.i32(degreesToSemicircles(-3.7038))
    data.u16(5_500)
    data.write(140)
    data.u32(0)
    data.u16(3_200)
    data.write(0)
    data.i32(degreesToSemicircles(40.4178))
    data.i32(degreesToSemicircles(-3.7028))
    data.u16(5_550)
    data.write(160)
    data.u32(100_000)
    data.u16(3_333)

    data.definition(1, 19, listOf(
        FitField(9, 4, 0x86),
        FitField(8, 4, 0x86),
        FitField(15, 1, 0x02),
        FitField(16, 1, 0x02),
        FitField(21, 2, 0x84),
        FitField(24, 1, 0x00),
    ))
    data.write(1)
    data.u32(100_000)
    data.u32(300_000)
    data.write(150)
    data.write(178)
    data.u16(20)
    data.write(2)

    data.definition(2, 18, listOf(
        FitField(23, 2, 0x84),
        FitField(17, 1, 0x02),
        FitField(18, 1, 0x02),
        FitField(19, 1, 0x02),
        FitField(20, 2, 0x84),
        FitField(21, 2, 0x84),
        FitField(11, 2, 0x84),
    ))
    data.write(2)
    data.u16(72)
    data.write(181)
    data.write(174)
    data.write(188)
    data.u16(315)
    data.u16(520)
    data.u16(650)

    val payload = data.toByteArray()
    return ByteArrayOutputStream().apply {
        write(14)
        write(0x10)
        u16(0)
        u32(payload.size.toLong())
        write(".FIT".toByteArray())
        u16(0)
        write(payload)
    }.toByteArray()
}

private data class FitField(val number: Int, val size: Int, val type: Int)

private fun ByteArrayOutputStream.definition(local: Int, global: Int, fields: List<FitField>) {
    write(0x40 or local)
    write(0)
    write(0)
    u16(global)
    write(fields.size)
    fields.forEach { field ->
        write(field.number)
        write(field.size)
        write(field.type)
    }
}

private fun ByteArrayOutputStream.u16(value: Int) {
    write(value and 0xFF)
    write(value ushr 8 and 0xFF)
}

private fun ByteArrayOutputStream.u32(value: Long) {
    repeat(4) { index -> write((value ushr (index * 8) and 0xFF).toInt()) }
}

private fun ByteArrayOutputStream.i32(value: Int) = u32(value.toLong() and 0xFFFFFFFFL)
private fun degreesToSemicircles(value: Double): Int = (value * (1L shl 31) / 180.0).toInt()
