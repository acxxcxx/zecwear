package io.github.acxxcxx.zecwear.wear

import android.content.Context
import android.util.AtomicFile
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import io.github.acxxcxx.zecwear.shared.DecodeResult
import io.github.acxxcxx.zecwear.shared.SummaryCodec
import io.github.acxxcxx.zecwear.shared.WalletSummary
import java.io.File
import java.io.IOException

/**
 * The last summary the phone sent, kept on the watch so it can be shown without the phone.
 *
 * Stored as the encoded bytes in no-backup storage, so it never leaves the watch through backups.
 * Bytes that do not decode as a supported summary are neither stored nor shown.
 */
class SummaryStore private constructor(
    context: Context,
) {
    private val file = AtomicFile(File(context.applicationContext.noBackupFilesDir, FILE_NAME))
    private val current = mutableStateOf(load())

    /** The cached summary, or null until the phone has sent one. Observable from Compose. */
    val summary: State<WalletSummary?> get() = current

    /** Decodes [bytes] and caches them. Returns false and keeps the old summary if they do not decode. */
    @Synchronized
    fun save(bytes: ByteArray): Boolean {
        val decoded = (SummaryCodec.decode(bytes) as? DecodeResult.Ok)?.summary ?: return false
        val out = file.startWrite()
        try {
            out.write(bytes)
            file.finishWrite(out)
        } catch (e: IOException) {
            file.failWrite(out)
            throw e
        }
        current.value = decoded
        return true
    }

    private fun load(): WalletSummary? {
        val bytes =
            try {
                file.readFully()
            } catch (_: IOException) {
                return null
            }
        return (SummaryCodec.decode(bytes) as? DecodeResult.Ok)?.summary
    }

    companion object {
        private const val FILE_NAME = "summary.bin"

        @Volatile
        private var instance: SummaryStore? = null

        fun get(context: Context): SummaryStore =
            instance ?: synchronized(this) {
                instance ?: SummaryStore(context).also { instance = it }
            }
    }
}
