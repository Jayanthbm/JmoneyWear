package com.jayanth.jmoney.wear.data.sync

import android.util.Log
import androidx.room.withTransaction
import com.jayanth.jmoney.wear.data.database.AppDatabase
import com.jayanth.jmoney.wear.data.database.GoalContributionDao
import com.jayanth.jmoney.wear.data.database.GoalContributionEntity
import com.jayanth.jmoney.wear.data.database.GoalDao
import com.jayanth.jmoney.wear.data.database.GoalEntity
import com.jayanth.jmoney.wear.data.network.dto.SupabaseGoal
import com.jayanth.jmoney.wear.data.network.dto.SupabaseGoalContribution
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoalSync @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val db: AppDatabase,
    private val goalDao: GoalDao,
    private val goalContributionDao: GoalContributionDao
) {
    suspend fun pushLocalChanges(userId: String) {
        val unsynced = goalDao.getUnsyncedGoals(userId)
        for (g in unsynced) {
            if (g.deleted == 1) {
                performRemoteMutationIfUnchanged(
                    snapshot = g,

                    remoteMutation = {
                        supabaseClient.from("goals").delete {
                            filter {
                                eq("id", g.id)
                                eq("user_id", userId)
                            }
                        }
                    },
                    acknowledgeLocalIfUnchanged = { uploadedSnapshot, _ -> goalDao.deleteIfUnchanged(uploadedSnapshot) }
                )
            } else {
                val payload = SupabaseGoal(
                    id = g.id,
                    name = g.name,
                    logo = g.logo,
                    goalAmount = g.goalAmount,
                    currentAmount = g.currentAmount,
                    targetDate = g.targetDate,
                    userId = g.userId
                )
                performRemoteMutationIfUnchanged(
                    snapshot = g,

                    remoteMutation = { supabaseClient.from("goals").upsert(payload) },
                    acknowledgeLocalIfUnchanged = { uploadedSnapshot, _ -> goalDao.acknowledgeIfUnchanged(uploadedSnapshot) }
                )
            }
        }
        pushGoalContributionsSafely(userId)
    }

    suspend fun syncRemoteChanges(userId: String) {
        val response = supabaseClient.from("goals").select {
            filter { eq("user_id", userId) }
        }
        val remoteList = response.decodeList<SupabaseGoal>()
        val entities = remoteList.map { item ->
            GoalEntity(
                id = item.id,
                name = item.name,
                logo = item.logo,
                goalAmount = item.goalAmount,
                currentAmount = item.currentAmount,
                targetDate = item.targetDate,
                userId = item.userId,
                syncStatus = 0,
                deleted = 0
            )
        }
        if (remoteList.isEmpty() && goalDao.getGoals(userId).isNotEmpty()) {
            throw IllegalStateException("Remote snapshot for goal is empty while local records exist; refusing destructive replacement")
        }

        db.withTransaction {
            val pendingLocalChanges = goalDao.getUnsyncedGoals(userId)
            goalDao.deleteAllForUser(userId)
            goalDao.insertOrReplace(entities + pendingLocalChanges)
        }

        syncGoalContributionsSafely(userId)
    }

    private suspend fun pushGoalContributionsSafely(userId: String) {
        try {
            val unsynced = goalContributionDao.getUnsynced(userId)
            val now = Instant.now().toString()
            for (c in unsynced) {
                if (c.deleted == 1) {
                    supabaseClient.from("goal_contributions").update(
                        mapOf("deleted" to true, "updated_at" to now)
                    ) {
                        filter {
                            eq("id", c.id)
                            eq("user_id", userId)
                        }
                    }
                    goalContributionDao.delete(c.id, userId)
                } else {
                    val payload = SupabaseGoalContribution(
                        id = c.id,
                        goalId = c.goalId,
                        userId = c.userId,
                        amount = c.amount,
                        note = c.note,
                        date = c.date,
                        createdAt = c.createdAt ?: now,
                        updatedAt = now,
                        deleted = false
                    )
                    supabaseClient.from("goal_contributions").upsert(payload)
                    goalContributionDao.updateSyncStatus(c.id, userId, 0)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Goal contribution push skipped: ${e.message}")
        }
    }

    private suspend fun syncGoalContributionsSafely(userId: String) {
        try {
            val response = supabaseClient.from("goal_contributions").select {
                filter { eq("user_id", userId) }
            }
            val remoteList = response.decodeList<SupabaseGoalContribution>()
            val now = Instant.now().toString()
            db.withTransaction {
                val pendingIds = goalContributionDao.getUnsynced(userId).map { it.id }.toSet()
                goalContributionDao.deleteSyncedForUser(userId)
                val entities = remoteList
                    .filter { !it.deleted && it.id !in pendingIds }
                    .map { item ->
                        GoalContributionEntity(
                            id = item.id,
                            goalId = item.goalId,
                            userId = item.userId,
                            amount = item.amount,
                            note = item.note,
                            date = item.date,
                            createdAt = item.createdAt ?: now,
                            syncStatus = 0,
                            deleted = 0
                        )
                    }
                if (entities.isNotEmpty()) {
                    goalContributionDao.insertOrReplace(entities)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Goal contribution pull skipped: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "GoalSync"
    }
}
