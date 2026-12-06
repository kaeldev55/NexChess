package com.nexchess.app.data

import android.content.Context
import com.nexchess.engine.EngineLauncher
import com.nexchess.engine.LaunchedEngine
import com.nexchess.engine.ProcessTransport
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ASSET_DIRECTORY = "stockfish"

/**
 * Locates the bundled Stockfish executable and installs its neural network,
 * which the engine can only read from a real file.
 */
class StockfishLauncher(private val context: Context) : EngineLauncher {

    /** Null where Android provides no native directory, such as in JVM tests. */
    private val libraryDirectory: File?
        get() = context.applicationInfo.nativeLibraryDir?.let(::File)

    private val networkName: String? by lazy {
        context.assets.list(ASSET_DIRECTORY)?.firstOrNull { it.endsWith(".nnue") }
    }

    override val isInstalled: Boolean
        get() = libraryDirectory?.let { File(it, "libstockfish.so").isFile } == true &&
            networkName != null

    override suspend fun launch(): LaunchedEngine = withContext(Dispatchers.IO) {
        val network = installNetwork()
        LaunchedEngine(
            transport = ProcessTransport(
                command = listOf(executable().absolutePath),
                workingDirectory = checkNotNull(network.parentFile),
            ),
            evalFile = network.absolutePath,
        )
    }

    /** The faster dot product build, where both the APK and the CPU offer it. */
    private fun executable(): File {
        val directory = libraryDirectory ?: throw IOException("No native library directory")
        val dotProduct = File(directory, "libstockfish-dotprod.so")
        val supported = dotProduct.isFile && runCatching {
            File("/proc/cpuinfo").useLines { lines -> lines.any { "asimddp" in it } }
        }.getOrDefault(false)
        return if (supported) dotProduct else File(directory, "libstockfish.so")
    }

    /**
     * Copies the network out of the APK once. Its name carries the first twelve
     * hex digits of its SHA-256, which is checked before the file is accepted.
     */
    private fun installNetwork(): File {
        val name = networkName ?: throw IOException("The neural network is missing from the app")
        val asset = "$ASSET_DIRECTORY/$name"
        val directory = File(context.noBackupFilesDir, ASSET_DIRECTORY)
        val target = File(directory, name)
        val expectedLength = context.assets.openFd(asset).use { it.length }
        if (target.isFile && target.length() == expectedLength) return target

        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("Cannot create the engine directory")
        }
        // Remove networks of older versions and interrupted copies.
        directory.listFiles()?.forEach { it.delete() }

        val partial = File(directory, "$name.part")
        val digest = MessageDigest.getInstance("SHA-256")
        context.assets.open(asset).use { input ->
            partial.outputStream().use { output ->
                val buffer = ByteArray(1 shl 16)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                    output.write(buffer, 0, read)
                }
            }
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        if (name != "nn-${hash.take(12)}.nnue" || !partial.renameTo(target)) {
            partial.delete()
            throw IOException("The neural network could not be installed")
        }
        return target
    }
}
