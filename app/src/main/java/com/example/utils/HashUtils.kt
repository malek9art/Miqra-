package com.example.utils

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.experimental.and

object HashUtils {

    /**
     * Computes the SHA-256 hash of a string, returning a hexadecimal representation.
     */
    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(input.toByteArray(Charsets.UTF_8))
        val hexString = StringBuilder()
        for (b in hash) {
            val hex = Integer.toHexString(0xff and b.toInt())
            if (hex.length == 1) hexString.append('0')
            hexString.append(hex)
        }
        return hexString.toString()
    }

    /**
     * Generates a secure random 32-character hexadecimal seed.
     */
    fun generateSecureSeed(): String {
        val random = SecureRandom()
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        val hexString = StringBuilder()
        for (b in bytes) {
            val hex = Integer.toHexString(0xff and b.toInt())
            if (hex.length == 1) hexString.append('0')
            hexString.append(hex)
        }
        return hexString.toString()
    }

    /**
     * Provably Fair Draw Selection Logic.
     * Selects [winnersCount] winners from the list of [candidates] in a deterministic,
     * verifiable manner using a public [seed].
     *
     * Protocol:
     * 1. Each candidate's score is computed as SHA-256(seed + "_" + participantId + "_" + participantName + "_" + participantPhone).
     * 2. Candidates are sorted ascendingly by their hex score.
     * 3. The top N candidates are selected as winners.
     *
     * This is 100% transparent and reproducible. Anyone with the seed and the list of participants
     * can verify the exact same winners were selected, proving no bias or selective tampering.
     */
    fun <T> performProvablyFairDraw(
        candidates: List<T>,
        seed: String,
        winnersCount: Int,
        getId: (T) -> Long,
        getName: (T) -> String,
        getPhone: (T) -> String
    ): List<Pair<T, String>> {
        if (candidates.isEmpty() || winnersCount <= 0) return emptyList()

        val scoredCandidates = candidates.map { candidate ->
            val payload = "${seed}_${getId(candidate)}_${getName(candidate)}_${getPhone(candidate)}"
            val scoreHash = sha256(payload)
            candidate to scoreHash
        }

        // Sort by the hash lexicographically
        val sorted = scoredCandidates.sortedBy { it.second }

        // Take the top N winners
        return sorted.take(winnersCount)
    }
}
