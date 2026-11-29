package com.kasiel.player.data.rename

/**
 * File-name rules for the "rename" action.
 *
 * The extension is always preserved; the user edits only the base name.
 */
object FileName {

    private val INVALID_CHARS = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")
    private const val MAX_BASE_LENGTH = 120

    fun extension(name: String): String {
        val index = name.lastIndexOf('.')
        if (index <= 0 || index == name.length - 1) return ""
        val extension = name.substring(index + 1)
        if (extension.length > 10 || !extension.all(Char::isLetterOrDigit)) return ""
        return extension
    }

    fun baseName(name: String): String {
        val extension = extension(name)
        return if (extension.isEmpty()) name else name.dropLast(extension.length + 1)
    }

    fun withExtension(displayName: String, base: String): String {
        val extension = extension(displayName)
        return if (extension.isEmpty()) base else "$base.$extension"
    }

    fun extensionForMime(mimeType: String): String = when {
        mimeType.contains("mpeg", ignoreCase = true) -> "mp3"
        mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("m4a", ignoreCase = true) -> "m4a"
        mimeType.contains("flac", ignoreCase = true) -> "flac"
        mimeType.contains("ogg", ignoreCase = true) || mimeType.contains("opus", ignoreCase = true) -> "ogg"
        mimeType.contains("wav", ignoreCase = true) -> "wav"
        mimeType.contains("aac", ignoreCase = true) -> "aac"
        else -> ""
    }

    fun validate(displayName: String, base: String): RenameError? {
        val trimmed = base.trim()
        return when {
            trimmed.isEmpty() -> RenameError.Empty
            trimmed == "." || trimmed == ".." -> RenameError.Invalid
            trimmed.length > MAX_BASE_LENGTH -> RenameError.TooLong
            INVALID_CHARS.containsMatchIn(trimmed) -> RenameError.Invalid
            trimmed == baseName(displayName) -> RenameError.Unchanged
            else -> null
        }
    }

    sealed interface RenameError {
        data object Empty : RenameError
        data object Invalid : RenameError
        data object TooLong : RenameError
        data object Unchanged : RenameError
    }
}
