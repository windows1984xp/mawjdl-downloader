package com.mvrk.vrka

import android.content.Context
import android.util.Base64
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap

/**
 * Lets yt-dlp hand plain file downloads to aria2c, which fetches one file in several
 * pieces at once. Anything that goes wrong turns it off for that job and the download
 * continues with yt-dlp's own downloader.
 */
object Aria2Support {
    private const val TAG = "Aria2Support"
    private const val PREFS = "aria2_support"
    const val CONNECTIONS = 8

    @Volatile
    private var ready = false

    @Volatile
    private var caPath: String? = null

    private val usedJobs = ConcurrentHashMap.newKeySet<String>()
    private val disabledJobs = ConcurrentHashMap.newKeySet<String>()

    fun init(context: Context) {
        ready = runCatching {
            com.yausername.aria2c.Aria2c.getInstance().init(context)
            true
        }.getOrElse {
            Log.w(TAG, "aria2c is not available", it)
            false
        }
        caPath = runCatching { exportCertificates(context).absolutePath }.getOrNull()
        if (caPath == null) ready = false
    }

    fun userEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", true)

    fun shouldUse(jobId: String): Boolean = ready && jobId !in disabledJobs

    fun markUsed(jobId: String) {
        usedJobs.add(jobId)
    }

    /** True if aria2c was used for this job and has not been turned off yet. */
    fun wasUsedAndStillOn(jobId: String): Boolean = jobId in usedJobs && jobId !in disabledJobs

    fun turnOff(jobId: String) {
        disabledJobs.add(jobId)
    }

    fun forget(jobId: String) {
        usedJobs.remove(jobId)
        disabledJobs.remove(jobId)
    }

    /** Options that make yt-dlp use aria2c for plain http(s) files. */
    fun options(): List<Pair<String, String>> {
        val ca = caPath ?: return emptyList()
        return listOf(
            "--downloader" to "http,https:libaria2c.so",
            "--downloader-args" to
                "aria2c:-x$CONNECTIONS -s$CONNECTIONS -k1M --file-allocation=none " +
                "--summary-interval=1 --retry-wait=2 --max-tries=5 --ca-certificate=$ca",
        )
    }

    /** aria2c needs a certificate file; export the phone's trusted certificates once. */
    private fun exportCertificates(context: Context): File {
        val dir = File(context.noBackupFilesDir, "aria2").apply { mkdirs() }
        val pem = File(dir, "cacert.pem")
        if (pem.exists() && pem.length() > 1000) return pem
        val ks = KeyStore.getInstance("AndroidCAStore")
        ks.load(null, null)
        FileOutputStream(pem).use { out ->
            val aliases = ks.aliases()
            while (aliases.hasMoreElements()) {
                val cert = ks.getCertificate(aliases.nextElement()) ?: continue
                out.write("-----BEGIN CERTIFICATE-----\n".toByteArray(Charsets.US_ASCII))
                out.write(Base64.encodeToString(cert.encoded, Base64.DEFAULT).toByteArray(Charsets.US_ASCII))
                out.write("-----END CERTIFICATE-----\n".toByteArray(Charsets.US_ASCII))
            }
        }
        return pem
    }
}
