package com.jayanth.jmoney.wear.presentation.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayanth.jmoney.wear.data.database.GoalContributionDao
import com.jayanth.jmoney.wear.data.database.GoalContributionEntity
import com.jayanth.jmoney.wear.data.database.GoalDao
import com.jayanth.jmoney.wear.data.database.GoalEntity
import com.jayanth.jmoney.wear.data.repository.AuthRepository
import com.jayanth.jmoney.wear.data.repository.SyncRepository
import com.jayanth.jmoney.wear.data.repository.SyncState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GoalItem(
    val goal: GoalEntity,
    val progressPercentage: Double,
    val isCompleted: Boolean,
    val remaining: Double
)

data class GoalsState(
    val goals: List<GoalItem> = emptyList(),
    val expandedGoalId: String? = null,
    val selectedContributions: List<GoalContributionEntity> = emptyList(),
    val lastSyncTimestamp: Long = 0L,
    val isSyncing: Boolean = false,
    val isLoading: Boolean = true
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val goalDao: GoalDao,
    private val goalContributionDao: GoalContributionDao,
    private val syncRepository: SyncRepository
) : ViewModel() {

    private val userId = authRepository.getCurrentUserId() ?: ""
    private val expandedGoalId = MutableStateFlow<String?>(null)

    private val selectedContributionsFlow = expandedGoalId.flatMapLatest { goalId ->
        if (userId.isEmpty() || goalId == null) {
            flowOf(emptyList())
        } else {
            goalContributionDao.getContributionsForGoalFlow(goalId, userId)
        }
    }

    val goalsState: StateFlow<GoalsState> = if (userId.isEmpty()) {
        flowOf(GoalsState(isLoading = false))
    } else {
        combine(
            goalDao.getGoalsFlow(userId),
            syncRepository.syncState,
            expandedGoalId,
            selectedContributionsFlow
        ) { goals, syncState, expandedId, contributions ->
            val mappedGoals = goals.map { goal ->
                val progress = if (goal.goalAmount > 0) {
                    (goal.currentAmount / goal.goalAmount) * 100.0
                } else {
                    0.0
                }
                val remaining = Math.max(goal.goalAmount - goal.currentAmount, 0.0)
                val isCompleted = goal.currentAmount >= goal.goalAmount

                GoalItem(
                    goal = goal,
                    progressPercentage = progress,
                    isCompleted = isCompleted,
                    remaining = remaining
                )
            }

            GoalsState(
                goals = mappedGoals,
                expandedGoalId = expandedId,
                selectedContributions = contributions.take(5),
                lastSyncTimestamp = syncRepository.getLastSyncTimestamp(),
                isSyncing = syncState is SyncState.Syncing,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GoalsState()
    )

    fun toggleGoalExpanded(goalId: String) {
        expandedGoalId.value = if (expandedGoalId.value == goalId) null else goalId
    }

    fun syncNow() {
        viewModelScope.launch {
            syncRepository.runPartialSync()
        }
    }
}
