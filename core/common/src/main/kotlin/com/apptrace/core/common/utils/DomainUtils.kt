package com.apptrace.core.common.utils

object DomainUtils {
    fun mergeEffectiveDomains(
        configuredDomains: Set<String>,
        legacyDomain: String,
        capturedHosts: Set<String>,
        fallbackDomain: String,
    ): Set<String> {
        val normalizedConfigured = configuredDomains
            .map { domain -> domain.trim() }
            .filter { domain -> domain.isNotBlank() }
            .toSet()
        val normalizedLegacy = legacyDomain.trim()
        val normalizedCaptured = capturedHosts
            .map { domain -> domain.trim() }
            .filter { domain -> domain.isNotBlank() }
            .toSet()
        val merged = buildSet {
            addAll(normalizedConfigured)
            if (normalizedLegacy.isNotBlank()) {
                add(normalizedLegacy)
            }
            addAll(normalizedCaptured)
        }
        return merged.ifEmpty { setOf(fallbackDomain) }
    }
}
