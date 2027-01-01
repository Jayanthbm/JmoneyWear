package com.jayanth.jmoney.wear.data.network.dto

import com.jayanth.jmoney.wear.data.database.AppDatabase
import com.jayanth.jmoney.wear.data.database.GoalContributionEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalContributionSchemaAndDtoTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun dtoSerializesSnakeCaseColumnsAndIgnoresUnknownFields() {
        val raw = """
            {
              "id": "contrib-1",
              "goal_id": "goal-1",
              "user_id": "user-1",
              "amount": 2500.5,
              "note": "Bonus",
              "date": "2026-12-15",
              "created_at": "2026-12-15T10:00:00Z",
              "updated_at": "2026-12-15T10:00:00Z",
              "deleted": false,
              "extra_server_field": "ignored"
            }
        """.trimIndent()

        val decoded = json.decodeFromString<SupabaseGoalContribution>(raw)
        assertEquals("contrib-1", decoded.id)
        assertEquals("goal-1", decoded.goalId)
        assertEquals("user-1", decoded.userId)
        assertEquals(2500.5, decoded.amount, 0.001)
        assertEquals("Bonus", decoded.note)
        assertEquals("2026-12-15", decoded.date)
        assertFalse(decoded.deleted)

        val encoded = json.encodeToString(decoded)
        assertTrue(encoded.contains("\"goal_id\":\"goal-1\""))
        assertTrue(encoded.contains("\"user_id\":\"user-1\""))
        assertTrue(encoded.contains("\"created_at\""))
        assertTrue(encoded.contains("\"updated_at\""))
    }

    @Test
    fun dtoHandlesNullableNoteAndTimestamps() {
        val raw = """
            {
              "id": "contrib-2",
              "goal_id": "goal-2",
              "user_id": "user-1",
              "amount": 500,
              "date": "2026-12-20"
            }
        """.trimIndent()

        val decoded = json.decodeFromString<SupabaseGoalContribution>(raw)
        assertNull(decoded.note)
        assertNull(decoded.createdAt)
        assertNull(decoded.updatedAt)
        assertFalse(decoded.deleted)

        val entity = GoalContributionEntity(
            id = decoded.id,
            goalId = decoded.goalId,
            userId = decoded.userId,
            amount = decoded.amount,
            note = decoded.note,
            date = decoded.date,
            createdAt = decoded.createdAt,
            syncStatus = 0,
            deleted = if (decoded.deleted) 1 else 0
        )
        assertEquals(0, entity.syncStatus)
        assertEquals(0, entity.deleted)
    }

    @Test
    fun migration1To2IsDefined() {
        assertNotNull(AppDatabase.MIGRATION_1_2)
        assertEquals(1, AppDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, AppDatabase.MIGRATION_1_2.endVersion)
    }
}
