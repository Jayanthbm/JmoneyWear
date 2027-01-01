package com.jayanth.jmoney.wear.data.repository

import android.util.Log
import com.jayanth.jmoney.wear.data.storage.SecureStorage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val secureStorage: SecureStorage
) : AuthRepository {

    private val _sessionFlow = MutableStateFlow<UserSession?>(null)
    override val sessionFlow: StateFlow<UserSession?> = _sessionFlow.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var hasAttemptedAutoLogin = false

    init {
        scope.launch {
            supabaseClient.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val session = status.session
                        _sessionFlow.value = session
                        try {
                            val encoded = json.encodeToString(UserSession.serializer(), session)
                            secureStorage.saveSessionJson(encoded)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to save session JSON", e)
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        // Do not wipe stored session before autoLogin() has had a chance to import it.
                        if (hasAttemptedAutoLogin || _sessionFlow.value != null) {
                            _sessionFlow.value = null
                            secureStorage.clearSession()
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<Unit> {
        return runCatching {
            supabaseClient.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return try {
            val remoteResult = runCatching { supabaseClient.auth.signOut() }
            if (remoteResult.isFailure) {
                Log.w(TAG, "Remote sign-out failed; clearing local session anyway.", remoteResult.exceptionOrNull())
            }
            Result.success(Unit)
        } finally {
            _sessionFlow.value = null
            secureStorage.clearSession()
        }
    }

    override suspend fun autoLogin(): Boolean {
        hasAttemptedAutoLogin = true
        val savedSessionJson = secureStorage.getSessionJson()
        if (!savedSessionJson.isNullOrBlank()) {
            try {
                val session = json.decodeFromString(UserSession.serializer(), savedSessionJson)
                supabaseClient.auth.importSession(session)
                _sessionFlow.value = session
                return true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to restore saved session", e)
                secureStorage.clearSession()
            }
        }
        return false
    }

    override fun getCurrentUserEmail(): String? {
        return _sessionFlow.value?.user?.email
    }

    override fun getCurrentUserId(): String? {
        return _sessionFlow.value?.user?.id
    }

    companion object {
        private const val TAG = "AuthRepository"
    }
}
