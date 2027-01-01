package com.jayanth.jmoney.wear.data.work

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import kotlinx.coroutines.CancellationException
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jayanth.jmoney.wear.data.repository.AuthRepository
import com.jayanth.jmoney.wear.data.repository.SyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (runAttemptCount >= MAX_RETRY_ATTEMPTS) {
            Log.w(TAG, "Max retry attempts ($MAX_RETRY_ATTEMPTS) reached; stopping retries.")
            return Result.failure()
        }

        return try {
            if (authRepository.getCurrentUserId() == null) {
                val restored = authRepository.autoLogin()
                if (!restored || authRepository.getCurrentUserId() == null) {
                    Log.w(TAG, "No authenticated session available; skipping background sync.")
                    return Result.failure()
                }
            }

            val result = syncRepository.runPartialSync()
            if (result.isSuccess) {
                TileUpdateHelper.requestAllTileUpdates(applicationContext)
                Result.success()
            } else {
                val error = result.exceptionOrNull()
                if (error is IllegalStateException && error.message?.contains("not authenticated", ignoreCase = true) == true) {
                    Result.failure()
                } else {
                    Result.retry()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Background sync failed", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "SyncWorker"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
