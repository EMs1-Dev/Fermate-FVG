package app.busstops.fvg.data

import app.busstops.fvg.BuildConfig
import java.io.BufferedInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Equivalente dello script bash: scarica gtfs.zip solo se l'ETag è cambiato
 * (If-None-Match → 304) ed estrae stops.txt. Lo zip non viene salvato su disco:
 * viene letto in streaming e la connessione si chiude appena stops.txt è estratto.
 */
object StopsUpdater {
    private const val GTFS_URL = "https://proxy.busone.app/TPLFVG/gtfs.zip"

    /** ETag del gtfs.zip da cui è stata estratta la copia di stops.txt inclusa nell'app. */
    const val BUNDLED_ETAG = "\"843b265ae0783e4c3c42d94de79c18ddd8c33d3e29e878b5283536e95ce8f6fc\""

    sealed interface Result {
        data object NotModified : Result
        data object SameContent : Result
        data class Updated(val count: Int) : Result
        data class Error(val message: String) : Result
    }

    fun check(repo: StopsRepository, prefs: Prefs, cacheDir: File, bundledHash: () -> String): Result {
        val conn = (URL(GTFS_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 60_000
            useCaches = false
            val contact = prefs.contact.trim()
            setRequestProperty(
                "X-BusOne-Client",
                "FermateFVG/${BuildConfig.VERSION_NAME} (uso personale)" + if (contact.isNotEmpty()) "; $contact" else "",
            )
            setRequestProperty("X-BusOne-Use", "personal")
            setRequestProperty("If-None-Match", prefs.etag ?: BUNDLED_ETAG)
        }
        try {
            when (val code = conn.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> return Result.NotModified
                HttpURLConnection.HTTP_OK -> Unit
                else -> return Result.Error("Errore HTTP $code")
            }
            val newEtag = conn.getHeaderField("ETag")
            val tmp = File(cacheDir, "stops.txt.tmp")
            var found = false
            ZipInputStream(BufferedInputStream(conn.inputStream, 64 * 1024)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.name.substringAfterLast('/') == "stops.txt") {
                        tmp.outputStream().use { zis.copyTo(it) }
                        found = true
                        break
                    }
                }
            }
            if (!found) return Result.Error("stops.txt non trovato nello zip")

            val parsed = tmp.inputStream().use { StopsParser.parse(it) }
            if (parsed.isEmpty()) {
                tmp.delete()
                return Result.Error("stops.txt scaricato non valido")
            }

            val current = repo.localFile
            val oldHash = if (current.exists()) sha256(current.inputStream()) else bundledHash()
            val same = oldHash == sha256(tmp.inputStream())
            if (same) tmp.delete() else {
                if (!tmp.renameTo(current)) {
                    tmp.copyTo(current, overwrite = true); tmp.delete()
                }
            }
            prefs.etag = newEtag
            return if (same) Result.SameContent else Result.Updated(parsed.size)
        } catch (e: Exception) {
            return Result.Error(e.message ?: e.javaClass.simpleName)
        } finally {
            conn.disconnect()
        }
    }

    fun sha256(stream: java.io.InputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        stream.use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
