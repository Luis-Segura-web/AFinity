package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.models.tmdb.TmdbSearchItem
import java.text.Normalizer

object IptvTmdbMatcher {
    private val noise = Regex("(?i)\\b(4k|uhd|fhd|fullhd|hd|sd|hdr10?|dv|dolby|multi|latino|castellano|sub(?:titulado)?)\\b")
    private val yearPattern = Regex("(?:19|20)\\d{2}")
    private val punctuation = Regex("[^a-z0-9]+")
    private val providerPrefix = Regex("(?i)^\\s*[a-z]{2,5}\\s*[|:;\\-]\\s*")

    fun normalize(title: String): String = punctuation.replace(
        noise.replace(
            Normalizer.normalize(providerPrefix.replace(title, ""), Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "")
                .lowercase(),
            " ",
        ).replace(yearPattern, " "),
        " ",
    ).trim().replace(Regex("\\s+"), " ")

    fun extractYear(value: String?): Int? = value?.let(yearPattern::find)?.value?.toIntOrNull()

    fun score(providerTitle: String, providerYear: Int?, candidate: TmdbSearchItem): Double {
        val expected = normalize(providerTitle).split(' ').filter(String::isNotBlank).toSet()
        val candidateTitle = candidate.title ?: candidate.name ?: return 0.0
        val actual = normalize(candidateTitle).split(' ').filter(String::isNotBlank).toSet()
        if (expected.isEmpty() || actual.isEmpty()) return 0.0
        val titleScore = expected.intersect(actual).size.toDouble() / expected.union(actual).size
        val candidateYear = extractYear(candidate.releaseDate ?: candidate.firstAirDate)
        val yearScore = when {
            providerYear == null || candidateYear == null -> 0.0
            providerYear == candidateYear -> 0.12
            kotlin.math.abs(providerYear - candidateYear) == 1 -> 0.04
            else -> -0.18
        }
        return (titleScore * 0.88 + yearScore).coerceIn(0.0, 1.0)
    }

    fun best(providerTitle: String, providerYear: Int?, candidates: List<TmdbSearchItem>, threshold: Double = 0.72): TmdbSearchItem? =
        candidates.map { it to score(providerTitle, providerYear, it) }
            .maxByOrNull { it.second }?.takeIf { it.second >= threshold }?.first
}
