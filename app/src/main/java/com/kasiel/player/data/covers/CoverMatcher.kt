package com.kasiel.player.data.covers

import com.kasiel.player.data.model.Track
import com.kasiel.player.util.normalizeForMatch
import com.kasiel.player.util.similarity

/**
 * Pontuação de candidatos de capa, separada da rede para ser testável.
 * Título pesa mais que artista, e artista desconhecido não zera a chance.
 */
object CoverMatcher {

    const val MIN_SCORE = 0.48

    fun score(candidate: CoverCandidate, track: Track): Double {
        val title = similarity(
            normalizeForMatch(candidate.title),
            normalizeForMatch(track.title),
        )
        val artist = if (track.artist.isBlank()) 0.5 else similarity(
            normalizeForMatch(candidate.artist),
            normalizeForMatch(track.artist),
        )
        return title * 0.65 + artist * 0.35
    }

    fun best(candidates: List<CoverCandidate>, track: Track): CoverCandidate? {
        if (candidates.isEmpty()) return null
        val best = candidates.maxByOrNull { score(it, track) } ?: return null
        return best.takeIf { score(it, track) >= MIN_SCORE }
    }
}
