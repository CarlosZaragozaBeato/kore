package com.kore.android.session

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.kore.session.SessionDocument
import com.kore.session.SessionFactory
import com.kore.session.SessionFileStore
import com.kore.session.SessionImporter
import com.kore.session.MuseumMediaInput
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidSessionRepository(context: Context) {
    private val appContext = context.applicationContext
    private val activeSessionFile = File(appContext.filesDir, "sessions/active-session.kore.json")

    suspend fun loadActive(): SessionDocument? = withContext(Dispatchers.IO) {
        if (!activeSessionFile.exists()) return@withContext null
        SessionFileStore.read(activeSessionFile)
    }

    suspend fun create(label: String): SessionDocument = withContext(Dispatchers.IO) {
        val session = SessionFactory.create(label)
        save(session)
        session
    }

    suspend fun importFrom(uri: Uri): SessionDocument = withContext(Dispatchers.IO) {
        val text = appContext.contentResolver.readText(uri)
        val session = SessionImporter.fromJson(text)
        save(session)
        session
    }

    suspend fun save(session: SessionDocument) = withContext(Dispatchers.IO) {
        SessionFileStore.writeAtomically(activeSessionFile, session)
    }

    suspend fun exportTo(uri: Uri, session: SessionDocument) = withContext(Dispatchers.IO) {
        appContext.contentResolver.openOutputStream(uri, "wt")
            ?.use { stream -> stream.write(session.toJson().toByteArray(Charsets.UTF_8)) }
            ?: throw IllegalStateException("The export destination could not be opened")
    }

    suspend fun importMuseumMedia(entryId: String, uris: List<Uri>): List<MuseumMediaInput> = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "No se seleccionaron archivos" }
        val safeEntryId = entryId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val directory = File(appContext.filesDir, "media/museum/$safeEntryId").apply { mkdirs() }
        val created = mutableListOf<File>()
        try {
            uris.map { uri ->
                val mime = appContext.contentResolver.getType(uri).orEmpty()
                val type = when {
                    mime.startsWith("image/") -> "image"
                    mime.startsWith("video/") -> "video"
                    else -> throw IllegalArgumentException("Solo se admiten imágenes y vídeos")
                }
                val displayName = appContext.contentResolver.displayName(uri) ?: "$type-${UUID.randomUUID()}"
                val extension = (MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                    ?: displayName.substringAfterLast('.', missingDelimiterValue = if (type == "image") "jpg" else "mp4"))
                    .filter(Char::isLetterOrDigit)
                    .take(8)
                    .ifBlank { if (type == "image") "jpg" else "mp4" }
                val id = UUID.randomUUID().toString()
                val target = File(directory, "$id.$extension")
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use(input::copyTo)
                } ?: throw IllegalArgumentException("No se pudo abrir $displayName")
                created += target
                MuseumMediaInput(
                    id = id,
                    type = type,
                    localPath = "museum/$safeEntryId/${target.name}",
                    displayName = displayName,
                )
            }
        } catch (error: Exception) {
            created.forEach(File::delete)
            throw error
        }
    }

    suspend fun deleteMuseumMedia(entryId: String) = withContext(Dispatchers.IO) {
        val safeEntryId = entryId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        File(appContext.filesDir, "media/museum/$safeEntryId").deleteRecursively()
    }

    suspend fun saveActivityFit(provider: String, externalId: String, bytes: ByteArray): String = withContext(Dispatchers.IO) {
        require(bytes.isNotEmpty()) { "El archivo FIT está vacío" }
        val safeProvider = provider.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeId = externalId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val directory = File(appContext.filesDir, "activity-details/$safeProvider").apply { mkdirs() }
        val target = File(directory, "$safeId.fit")
        val temporary = File(directory, "$safeId.fit.tmp")
        temporary.outputStream().use { it.write(bytes) }
        check(temporary.renameTo(target) || run { temporary.copyTo(target, overwrite = true); temporary.delete() }) {
            "No se pudo guardar el archivo FIT"
        }
        "activity-details/$safeProvider/${target.name}"
    }

    suspend fun deleteActivityFiles(relativePaths: List<String>) = withContext(Dispatchers.IO) {
        val root = File(appContext.filesDir, "activity-details").canonicalFile
        relativePaths.distinct().forEach { relativePath ->
            if (!relativePath.startsWith("activity-details/")) return@forEach
            val target = File(appContext.filesDir, relativePath).canonicalFile
            if (target.path.startsWith(root.path + File.separator)) target.delete()
        }
        root.walkBottomUp().filter(File::isDirectory).filterNot { it == root }.forEach { directory ->
            if (directory.list().isNullOrEmpty()) directory.delete()
        }
    }

    private fun ContentResolver.readText(uri: Uri): String = openInputStream(uri)
        ?.use { stream -> stream.readBytes().toString(Charsets.UTF_8) }
        ?: throw IllegalArgumentException("The selected file could not be opened")

    private fun ContentResolver.displayName(uri: Uri): String? = query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        if (!cursor.moveToFirst()) null else cursor.getString(0)
    }
}
