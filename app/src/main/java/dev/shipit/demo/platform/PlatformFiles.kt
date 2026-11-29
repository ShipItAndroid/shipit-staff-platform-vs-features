package dev.shipit.demo.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The one sanctioned way for feature code to read a file.
 * The read and the parse both run on the IO dispatcher.
 */
object PlatformFiles {

    suspend fun <T> read(
        file: File,
        parse: (String) -> T,
    ): T {
        return withContext(Dispatchers.IO) {
            val text = file.readText()
            parse(text)
        }
    }
}
