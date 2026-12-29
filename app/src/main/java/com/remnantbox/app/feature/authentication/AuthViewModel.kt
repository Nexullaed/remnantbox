package com.remnantbox.app.feature.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remnantbox.app.core.session.SessionState
import com.remnantbox.app.data.remote.ApiError
import com.remnantbox.app.data.remote.ApiResult
import com.remnantbox.app.data.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { SIGN_IN, CREATE_ACCOUNT, VERIFY_EMAIL, RESET_PASSWORD }

enum class ResetStep { REQUEST, CONFIRM }

enum class AuthField { IDENTIFIER, USERNAME, EMAIL, PASSWORD, VERIFICATION_CODE, RESET_CODE, NEW_PASSWORD }

data class AuthBanner(val text: String, val isError: Boolean)

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val resetStep: ResetStep = ResetStep.REQUEST,
    val identifier: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val verificationCode: String = "",
    val resetCode: String = "",
    val newPassword: String = "",
    val isLoading: Boolean = false,
    val banner: AuthBanner? = null,
    val fieldErrors: Map<AuthField, String> = emptyMap(),
    /** Seconds until "Resend" can be used again; 0 means it can be used now. */
    val resendSeconds: Int = 0,
    /** Set once the student is logged in; the screen then leaves. */
    val authenticated: Boolean = false,
    /** False in a build with no server address; the forms explain this instead of failing. */
    val accountsAvailable: Boolean = true,
)

/**
 * Drives the four modes of the auth screen: sign in, create account, verify email, reset password.
 * Passwords live only in this ViewModel's memory (never in saved state) and are cleared on success.
 */
class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(accountsAvailable = repository.isAvailable))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var initialized = false
    private var cooldownJob: Job? = null

    /** Called once by the screen with the mode the student asked for ("Get started" = create account). */
    fun initialize(startInRegister: Boolean) {
        if (initialized) return
        initialized = true

        val session = repository.sessionState.value
        val expired = session is SessionState.SignedOut && session.sessionExpired
        _uiState.update {
            it.copy(
                mode = if (startInRegister) AuthMode.CREATE_ACCOUNT else AuthMode.SIGN_IN,
                banner = when {
                    expired -> AuthBanner("Your session ended. Please log in again.", isError = false)
                    !repository.isAvailable -> AuthBanner(ACCOUNTS_UNAVAILABLE, isError = true)
                    else -> null
                },
            )
        }
        if (expired) repository.acknowledgeSessionExpired()
    }

    // ---- Editing -------------------------------------------------------------------------------

    fun onFieldChange(field: AuthField, value: String) {
        _uiState.update { state ->
            val cleaned = value.take(maxLengthOf(field))
            val edited = when (field) {
                AuthField.IDENTIFIER -> state.copy(identifier = cleaned)
                AuthField.USERNAME -> state.copy(username = cleaned)
                AuthField.EMAIL -> state.copy(email = cleaned)
                AuthField.PASSWORD -> state.copy(password = cleaned)
               AuthField.VERIFICATION_CODE -> state.copy(verificationCode = value.filter(Char::isDigit).take(AuthValidation.OTP_LENGTH))
AuthField.RESET_CODE -> state.copy(resetCode = value.filter(Char::isDigit).take(AuthValidation.OTP_LENGTH))
                AuthField.NEW_PASSWORD -> state.copy(newPassword = cleaned)
            }
            edited.copy(fieldErrors = edited.fieldErrors - field)
        }
    }

    fun switchMode(mode: AuthMode) {
        _uiState.update { state ->
            state.copy(
                mode = mode,
                resetStep = ResetStep.REQUEST,
                banner = if (state.accountsAvailable) null else AuthBanner(ACCOUNTS_UNAVAILABLE, isError = true),
                fieldErrors = emptyMap(),
                email = if (state.email.isEmpty() && state.identifier.contains('@')) state.identifier else state.email,
            )
        }
    }

    // ---- Submitting ----------------------------------------------------------------------------

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return
        if (!state.accountsAvailable) {
            _uiState.update { it.copy(banner = AuthBanner(ACCOUNTS_UNAVAILABLE, isError = true)) }
            return
        }
        when (state.mode) {
            AuthMode.SIGN_IN -> signIn()
            AuthMode.CREATE_ACCOUNT -> createAccount()
            AuthMode.VERIFY_EMAIL -> verifyEmail()
            AuthMode.RESET_PASSWORD -> when (state.resetStep) {
                ResetStep.REQUEST -> requestReset()
                ResetStep.CONFIRM -> confirmReset()
            }
        }
    }

    fun resendVerification() {
        val state = _uiState.value
        if (state.isLoading || state.resendSeconds > 0 || !state.accountsAvailable) return
        val email = state.email.trim()
        if (!AuthValidation.isValidEmail(email)) {
            showErrors(mapOf(AuthField.EMAIL to "Enter the email you signed up with"))
            return
        }
        launchCall {
            when (val result = repository.resendVerification(email)) {
                is ApiResult.Success -> {
                    startCooldown()
		banner("If that account still needs verifying, a new six-digit code is on its way.", isError = false)
                }
                is ApiResult.Failure -> {
                    if (result.error == ApiError.TooManyAttempts) startCooldown()
                    banner(describe(result.error), isError = true)
                }
            }
        }
    }

    private fun signIn() {
        val state = _uiState.value
        val identifier = state.identifier.trim()
        val errors = buildMap {
            if (!AuthValidation.isValidIdentifier(identifier)) put(AuthField.IDENTIFIER, "Enter your username or email")
            if (!AuthValidation.isValidLoginPassword(state.password)) put(AuthField.PASSWORD, "Enter your password")
        }
        if (errors.isNotEmpty()) {
            showErrors(errors)
            return
        }
        launchCall {
            when (val result = repository.login(identifier, state.password)) {
                is ApiResult.Success -> _uiState.update { it.copy(authenticated = true, password = "") }
                is ApiResult.Failure -> {
                    if (result.error == ApiError.EmailNotVerified) {
                        _uiState.update {
                            it.copy(
                                mode = AuthMode.VERIFY_EMAIL,
                                email = if (identifier.contains('@')) identifier else it.email,
                                fieldErrors = emptyMap(),
                                banner = AuthBanner(
                                   "Please verify your email first. Enter the six-digit code we sent you, or request a new one.",
                                    isError = false,
                                ),
                            )
                        }
                    } else {
                        banner(describe(result.error), isError = true)
                    }
                }
            }
        }
    }

    private fun createAccount() {
        val state = _uiState.value
        val username = state.username.trim()
        val email = state.email.trim()
        val errors = buildMap {
            if (!AuthValidation.isValidUsername(username)) {
                put(AuthField.USERNAME, "Use ${AuthValidation.USERNAME_MIN}-${AuthValidation.USERNAME_MAX} letters, numbers or _")
            }
            if (!AuthValidation.isValidEmail(email)) put(AuthField.EMAIL, "Enter a valid email address")
            if (!AuthValidation.isValidNewPassword(state.password)) {
                put(AuthField.PASSWORD, "Use ${AuthValidation.PASSWORD_MIN}-${AuthValidation.PASSWORD_MAX} characters")
            }
        }
        if (errors.isNotEmpty()) {
            showErrors(errors)
            return
        }
        launchCall {
            when (val result = repository.register(username, email, state.password)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            mode = AuthMode.VERIFY_EMAIL,
                            identifier = username,
                            email = email,
                            verificationCode = "",
                            fieldErrors = emptyMap(),
                            banner = AuthBanner(
              "Account created. We emailed a six-digit verification code to $email. It expires in 10 minutes.",
                                isError = false,
                            ),
                        )
                    }
                    startCooldown()
                }
                is ApiResult.Failure -> banner(describe(result.error), isError = true)
            }
        }
    }

    private fun verifyEmail() {
    val state = _uiState.value
    val email = state.email.trim()
    val code = state.verificationCode.trim()

    val errors = buildMap {
        if (!AuthValidation.isValidEmail(email)) {
            put(AuthField.EMAIL, "Enter a valid email address")
        }
        if (!AuthValidation.isValidOtpCode(code)) {
            put(AuthField.VERIFICATION_CODE, "Enter the six-digit verification code")
        }
    }

    if (errors.isNotEmpty()) {
        showErrors(errors)
        return
    }

    launchCall {
        when (val result = repository.verifyEmail(email, code)) {
            is ApiResult.Success -> afterVerified(state)
            is ApiResult.Failure -> banner(describe(result.error), isError = true)
        }
    }
}

    /** Email verified: log in straight away if we still hold the password the student just typed. */
    private suspend fun afterVerified(before: AuthUiState) {
        val identifier = before.identifier.trim().ifEmpty { before.email.trim() }
        if (before.password.isNotEmpty() && identifier.isNotEmpty()) {
            val login = repository.login(identifier, before.password)
            if (login is ApiResult.Success) {
                _uiState.update { it.copy(authenticated = true, password = "") }
                return
            }
        }
        _uiState.update {
            it.copy(
                mode = AuthMode.SIGN_IN,
                identifier = identifier,
                password = "",
                verificationCode = "",
                fieldErrors = emptyMap(),
                banner = AuthBanner("Email verified! Log in to continue.", isError = false),
            )
        }
    }

    private fun requestReset() {
        val email = _uiState.value.email.trim()
        if (!AuthValidation.isValidEmail(email)) {
            showErrors(mapOf(AuthField.EMAIL to "Enter a valid email address"))
            return
        }
        launchCall {
            when (val result = repository.forgotPassword(email)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        resetStep = ResetStep.CONFIRM,
                        fieldErrors = emptyMap(),
                        banner = AuthBanner(
                            "If an account exists for $email, a six-digit reset code is on its way. It expires in 10 minutes.",
                            isError = false,
                        ),
                    )
                }
                is ApiResult.Failure -> banner(describe(result.error), isError = true)
            }
        }
    }

    private fun confirmReset() {
    val state = _uiState.value
    val email = state.email.trim()
    val code = state.resetCode.trim()

    val errors = buildMap {
        if (!AuthValidation.isValidEmail(email)) {
            put(AuthField.EMAIL, "Enter a valid email address")
        }
        if (!AuthValidation.isValidOtpCode(code)) {
            put(AuthField.RESET_CODE, "Enter the six-digit reset code")
        }
        if (!AuthValidation.isValidNewPassword(state.newPassword)) {
            put(
                AuthField.NEW_PASSWORD,
                "Use ${AuthValidation.PASSWORD_MIN}-${AuthValidation.PASSWORD_MAX} characters",
            )
        }
    }

    if (errors.isNotEmpty()) {
        showErrors(errors)
        return
    }

    launchCall {
        when (val result = repository.resetPassword(email, code, state.newPassword)) {
            is ApiResult.Success -> _uiState.update {
                it.copy(
                    mode = AuthMode.SIGN_IN,
                    resetStep = ResetStep.REQUEST,
                    identifier = it.email.ifEmpty { it.identifier },
                    password = "",
                    resetCode = "",
                    newPassword = "",
                    fieldErrors = emptyMap(),
                    banner = AuthBanner(
                        "Password updated. Log in with your new password.",
                        isError = false,
                    ),
                )
            }
            is ApiResult.Failure -> banner(describe(result.error), isError = true)
        }
    }
}

    // ---- Helpers -------------------------------------------------------------------------------

    /** Runs [block] with the loading lock on, so a double tap cannot send the request twice. */
    private fun launchCall(block: suspend () -> Unit) {
        _uiState.update { it.copy(isLoading = true, banner = null) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun showErrors(errors: Map<AuthField, String>) {
        _uiState.update { it.copy(fieldErrors = errors, banner = null) }
    }

    private fun banner(text: String, isError: Boolean) {
        _uiState.update { it.copy(banner = AuthBanner(text, isError)) }
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (remaining in RESEND_COOLDOWN_SECONDS downTo 1) {
                _uiState.update { it.copy(resendSeconds = remaining) }
                delay(1_000L)
            }
            _uiState.update { it.copy(resendSeconds = 0) }
        }
    }

    private fun describe(error: ApiError): String =
        when (error) {
            ApiError.NotConfigured -> ACCOUNTS_UNAVAILABLE
            ApiError.Network -> "Can't reach the server. Check your internet connection and try again."
            ApiError.InvalidCredentials -> "That username/email or password isn't right."
            ApiError.EmailNotVerified -> "Please verify your email before logging in."
            ApiError.AccountInactive -> "This account has been deactivated. Contact support if this is a mistake."
	ApiError.InvalidOrExpiredCode -> "That code is invalid or has expired. Request a new one and try again."
            ApiError.TooManyAttempts -> "Too many attempts. Please wait a minute and try again."
            ApiError.Unauthorized -> "Your session has ended. Please log in again."
            is ApiError.Validation -> error.message?.takeIf { it.isNotBlank() } ?: "Please check what you entered and try again."
            is ApiError.Conflict -> error.message?.takeIf { it.isNotBlank() } ?: "That username or email is already in use."
            is ApiError.Server -> "Something went wrong on our side. Please try again in a moment."
        }

    private fun maxLengthOf(field: AuthField): Int =
        when (field) {
            AuthField.IDENTIFIER, AuthField.EMAIL -> AuthValidation.EMAIL_MAX
            AuthField.USERNAME -> AuthValidation.USERNAME_MAX
            AuthField.PASSWORD, AuthField.NEW_PASSWORD -> AuthValidation.PASSWORD_MAX
            AuthField.VERIFICATION_CODE, AuthField.RESET_CODE -> AuthValidation.OTP_LENGTH
        }

    private companion object {
        const val RESEND_COOLDOWN_SECONDS = 60

const val ACCOUNTS_UNAVAILABLE = "Accounts are temporarily unavailable. Please try again later."
    }
}
