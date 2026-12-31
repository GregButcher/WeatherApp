package weatherapp.core

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Replaces the file in one step, so that an interrupted write leaves the previous one intact.
 *
 * @throws IOException if the file can't be written.
 */
internal fun File.replaceContents(text: String) {
    val replacement = File("$path.new")
    replacement.outputStream().use {
        it.write(text.toByteArray())
        it.fd.sync()
    }
    Files.move(replacement.toPath(), toPath(), StandardCopyOption.ATOMIC_MOVE)
}
