package app.busstops.fvg.data

import app.busstops.fvg.BuildConfig
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Scarica gtfs.zip solo se l'ETag è cambiato (If-None-Match → 304), estrae stops.txt e
 * ricava le linee di ogni fermata. Lo zip non viene salvato su disco: viene letto in
 * streaming e la connessione si chiude appena letti i file che servono.
 */
object StopsUpdater {
    private const val GTFS_URL = "https://proxy.busone.app/TPLFVG/gtfs.zip"

    /** ETag del gtfs.zip da cui viene la copia dei dati inclusa nell'app. */
    const val BUNDLED_ETAG = "\"ba6d8d4ff902e6d27c73828c309e1b19ef78d8dada985d0778e629b979c3a9ef\""

    sealed interface Result {
        data object NotModified : Result
        data object SameContent : Result
        data class Updated(val count: Int) : Result
        data class Error(val message: String) : Result
    }

    fun check(repo: StopsRepository, prefs: Prefs, cacheDir: File): Result {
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
            val networkBuilder = NetworkBuilder()
            val missing = mutableSetOf("stops.txt", "routes.txt", "trips.txt", "stop_times.txt")
            ZipInputStream(BufferedInputStream(conn.inputStream, 64 * 1024)).use { zis ->
                while (missing.isNotEmpty()) {
                    val entry = zis.nextEntry ?: break
                    val name = entry.name.substringAfterLast('/')
                    when (name) {
                        "stops.txt" -> tmp.outputStream().use { zis.copyTo(it) }
                        "routes.txt" -> networkBuilder.readRoutes(zis)
                        "trips.txt" -> networkBuilder.readTrips(zis)
                        "stop_times.txt" -> networkBuilder.readStopTimes(zis)
                    }
                    missing -= name
                }
            }
            if ("stops.txt" in missing) return Result.Error("stops.txt non trovato nello zip")

            val parsed = tmp.inputStream().use { StopsParser.parse(it) }
            if (parsed.isEmpty()) {
                tmp.delete()
                return Result.Error("stops.txt scaricato non valido")
            }

            val sameStops = sha256(repo.openStops()) == sha256(tmp.inputStream())
            if (sameStops) tmp.delete() else replace(tmp, repo.stopsFile)

            // Se il GTFS non permette di ricavare le linee restano quelle già note.
            val network = networkBuilder.build()?.let(NetworkFile::write)
            val sameNetwork = network == null || network == repo.networkText()
            if (network != null && !sameNetwork) {
                val networkTmp = File(cacheDir, "network.txt.tmp")
                networkTmp.writeText(network)
                replace(networkTmp, repo.networkFile)
            }
            prefs.etag = newEtag
            return if (sameStops && sameNetwork) Result.SameContent else Result.Updated(parsed.size)
        } catch (e: Exception) {
            return Result.Error(e.message ?: e.javaClass.simpleName)
        } finally {
            conn.disconnect()
        }
    }

    private fun replace(from: File, to: File) {
        if (!from.renameTo(to)) {
            from.copyTo(to, overwrite = true)
            from.delete()
        }
    }

    private fun sha256(stream: InputStream): String {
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
