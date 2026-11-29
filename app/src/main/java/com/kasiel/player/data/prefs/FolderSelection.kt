package com.kasiel.player.data.prefs

/**
 * Regras de seleção de pastas — puras e testáveis.
 *
 * A chave de pasta tem o formato "volume|caminho/relativo" (ex.: "external_primary|Music/Rock").
 */
object FolderSelection {

    private val SYSTEM_NAMES = setOf("ringtones", "notifications", "alarms", "ui")

    fun isSystemFolder(folderKey: String): Boolean {
        val path = folderKey.substringAfter('|').lowercase()
        val last = path.substringAfterLast('/')
        return last in SYSTEM_NAMES ||
            path.startsWith("android/") ||
            path.contains("/android/") ||
            path.substringBefore('/') in SYSTEM_NAMES
    }

    /** Primeira execução: tudo marcado, menos sons de sistema. */
    fun defaultSelected(all: Set<String>): Set<String> = all.filterNotTo(HashSet()) { isSystemFolder(it) }

    /**
     * Pastas novas (desconhecidas até a última varredura) entram marcadas, exceto sons de
     * sistema. Pastas que o usuário desmarcou continuam desmarcadas.
     */
    fun mergeNew(
        all: Set<String>,
        known: Set<String>,
        selected: Set<String>,
    ): Set<String> {
        val newFolders = (all - known).filterNotTo(HashSet()) { isSystemFolder(it) }
        return selected + newFolders
    }
}
