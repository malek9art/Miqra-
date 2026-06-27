package com.example

import com.example.data.local.entities.ParticipantEntity
import com.example.utils.HashUtils
import org.junit.Assert.*
import org.junit.Test

class MiqraCryptographicTest {

    @Test
    fun sha256_hashingIsCorrectAndConsistent() {
        val input = "Miqra_Provably_Fair_2026"
        val hash1 = HashUtils.sha256(input)
        val hash2 = HashUtils.sha256(input)

        // Must be consistent
        assertEquals(hash1, hash2)
        // Check hash structure (64 hex characters)
        assertEquals(64, hash1.length)
        assertTrue(hash1.matches(Regex("^[a-f0-9]+$")))
    }

    @Test
    fun generateSecureSeed_generatesValidHexSeed() {
        val seed1 = HashUtils.generateSecureSeed()
        val seed2 = HashUtils.generateSecureSeed()

        assertNotEquals(seed1, seed2) // Highly unlikely to match
        assertEquals(32, seed1.length)
        assertTrue(seed1.matches(Regex("^[a-f0-9]+$")))
    }

    @Test
    fun performProvablyFairDraw_isDeterministicAndVerifiable() {
        val candidates = listOf(
            ParticipantEntity(id = 1, raffleId = 1, name = "أحمد محمد", phone = "05001111", email = "ahmed@test.com", source = "Test"),
            ParticipantEntity(id = 2, raffleId = 1, name = "سعيد علي", phone = "05002222", email = "said@test.com", source = "Test"),
            ParticipantEntity(id = 3, raffleId = 1, name = "خالد عبدالله", phone = "05003333", email = "khaled@test.com", source = "Test"),
            ParticipantEntity(id = 4, raffleId = 1, name = "فاطمة أحمد", phone = "05004444", email = "fatima@test.com", source = "Test"),
            ParticipantEntity(id = 5, raffleId = 1, name = "سارة حسن", phone = "05005555", email = "sara@test.com", source = "Test")
        )

        val seed = HashUtils.generateSecureSeed()
        val winnersCount = 2

        // Run draw first time
        val draw1 = HashUtils.performProvablyFairDraw(
            candidates = candidates,
            seed = seed,
            winnersCount = winnersCount,
            getId = { it.id },
            getName = { it.name },
            getPhone = { it.phone }
        )

        // Run draw second time with EXACT SAME seed
        val draw2 = HashUtils.performProvablyFairDraw(
            candidates = candidates,
            seed = seed,
            winnersCount = winnersCount,
            getId = { it.id },
            getName = { it.name },
            getPhone = { it.phone }
        )

        assertEquals(winnersCount, draw1.size)
        assertEquals(winnersCount, draw2.size)

        // Verify that selection is 100% reproducible and deterministic
        for (i in 0 until winnersCount) {
            assertEquals(draw1[i].first.id, draw2[i].first.id)
            assertEquals(draw1[i].second, draw2[i].second)
        }
    }

    @Test
    fun performProvablyFairDraw_differentSeedsProduceDifferentWinners() {
        val candidates = (1..100).map { i ->
            ParticipantEntity(id = i.toLong(), raffleId = 1, name = "مشارك $i", phone = "0500$i", email = "p$i@test.com", source = "Test")
        }

        val seedA = "abc123seedA"
        val seedB = "xyz789seedB"

        val drawA = HashUtils.performProvablyFairDraw(
            candidates = candidates,
            seed = seedA,
            winnersCount = 5,
            getId = { it.id },
            getName = { it.name },
            getPhone = { it.phone }
        )

        val drawB = HashUtils.performProvablyFairDraw(
            candidates = candidates,
            seed = seedB,
            winnersCount = 5,
            getId = { it.id },
            getName = { it.name },
            getPhone = { it.phone }
        )

        // Verify that different seeds produce different ordered selections
        val idsA = drawA.map { it.first.id }
        val idsB = drawB.map { it.first.id }
        assertNotEquals(idsA, idsB)
    }
}
