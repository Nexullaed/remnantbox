package com.remnantbox.app.feature.authentication

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.text.BasicTextField
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.remnantbox.app.R
import com.remnantbox.app.core.di.rememberAppViewModelFactory
import com.remnantbox.app.core.ui.SecureWindowEffect
import com.remnantbox.app.core.ui.components.RbBlobs
import com.remnantbox.app.core.ui.components.RbButton
import com.remnantbox.app.core.ui.components.RbCard
import com.remnantbox.app.core.ui.components.RbTextButton
import com.remnantbox.app.core.ui.components.RbTextField
import com.remnantbox.app.core.ui.components.WaveEdge
import com.remnantbox.app.core.ui.components.WaveShape
import com.remnantbox.app.core.ui.theme.ErrorOnLight
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.RbWhite
import com.remnantbox.app.core.ui.theme.SkyBlue

// The header is a share of the screen height (clamped), so the wave and card sit lower on taller phones.
private const val HEADER_SCREEN_FRACTION = 0.44f
private val HeaderMinHeight = 330.dp
private val HeaderMaxHeight = 420.dp
private val CardOverlap = 56.dp

/** What the forms can ask the ViewModel to do. Keeps the form composables free of the ViewModel itself. */
private class AuthActions(
    val onChange: (AuthField, String) -> Unit,
    val onSubmit: () -> Unit,
    val onSwitchMode: (AuthMode) -> Unit,
    val onResend: () -> Unit,
)

/**
 * Sign in, create account, verify email and reset password, all in the curvy overlapping-card design.
 */
@Composable
fun AuthScreen(
    startInRegister: Boolean,
    onBack: () -> Unit,
    onAuthenticated: () -> Unit,
) {
    val viewModel: AuthViewModel = viewModel(factory = rememberAppViewModelFactory())
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }

    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val headerHeight = (screenHeight * HEADER_SCREEN_FRACTION).coerceIn(HeaderMinHeight, HeaderMaxHeight)

    SecureWindowEffect()
    LaunchedEffect(Unit) { viewModel.initialize(startInRegister) }
    LaunchedEffect(state.authenticated) {
        if (state.authenticated) onAuthenticated()
    }
    // Back from "verify" or "reset" returns to sign in instead of leaving the screen.
    BackHandler(enabled = state.mode == AuthMode.VERIFY_EMAIL || state.mode == AuthMode.RESET_PASSWORD) {
        viewModel.switchMode(AuthMode.SIGN_IN)
    }

    val actions = remember(viewModel) {
    AuthActions(
        onChange = viewModel::onFieldChange,
        onSubmit = viewModel::submit,
        onSwitchMode = viewModel::switchMode,
        onResend = viewModel::resendVerification,
    )
}

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
    ) {
        // Soft blobs in the navy environment behind the card.
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-90).dp, y = 90.dp)
                .size(260.dp)
                .background(SkyBlue.copy(alpha = 0.14f), RbBlobs.Large),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 70.dp, y = 120.dp)
                .size(150.dp)
                .background(PowderBlue.copy(alpha = 0.08f), RbBlobs.Small),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                AuthHeader(headerHeight = headerHeight, onBack = onBack)

                RbCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = headerHeight - CardOverlap),
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(text = titleFor(state), style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitleFor(state),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MidnightNavy.copy(alpha = 0.75f),
                        )
                        Spacer(Modifier.height(20.dp))

                        val banner = state.banner
                        if (banner != null) {
                            AuthBannerView(banner = banner)
                            Spacer(Modifier.height(16.dp))
                        }

                        when (state.mode) {
                            AuthMode.SIGN_IN -> SignInForm(
                                state = state,
                                actions = actions,
                                passwordVisible = passwordVisible,
                                onTogglePassword = { passwordVisible = !passwordVisible },
                            )
                            AuthMode.CREATE_ACCOUNT -> CreateAccountForm(
                                state = state,
                                actions = actions,
                                passwordVisible = passwordVisible,
                                onTogglePassword = { passwordVisible = !passwordVisible },
                            )
                            AuthMode.VERIFY_EMAIL -> VerifyEmailForm(state = state, actions = actions)
                            AuthMode.RESET_PASSWORD -> ResetPasswordForm(
                                state = state,
                                actions = actions,
                                passwordVisible = passwordVisible,
                                onTogglePassword = { passwordVisible = !passwordVisible },
                            )
                        }
                    }
                }
            }
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(24.dp),
            )
        }
    }
}

private fun titleFor(state: AuthUiState): String =
    when (state.mode) {
        AuthMode.SIGN_IN -> "Welcome back"
        AuthMode.CREATE_ACCOUNT -> "Create your account"
        AuthMode.VERIFY_EMAIL -> "Verify your email"
        AuthMode.RESET_PASSWORD ->
            if (state.resetStep == ResetStep.REQUEST) "Reset your password" else "Choose a new password"
    }

private fun subtitleFor(state: AuthUiState): String =
    when (state.mode) {
        AuthMode.SIGN_IN -> "Log in to continue studying."
        AuthMode.CREATE_ACCOUNT -> "Set up Remnant Box in a minute."
        AuthMode.VERIFY_EMAIL -> "Enter the six-digit code we emailed you."
        AuthMode.RESET_PASSWORD ->
            if (state.resetStep == ResetStep.REQUEST) {
                "We'll email you a six-digit code to reset your password."
            } else {
                "Enter your six-digit code and choose a new password."
            }
    }

// ---- The four forms ---------------------------------------------------------------------------

@Composable
private fun SignInForm(
    state: AuthUiState,
    actions: AuthActions,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
) {
    Column {
       AuthTextField(
    value = state.identifier,
    onValueChange = { actions.onChange(AuthField.IDENTIFIER, it) },
    label = "Username or email",
    icon = Icons.Rounded.Person,
    error = state.fieldErrors[AuthField.IDENTIFIER],
)

        Spacer(Modifier.height(12.dp))
        AuthPasswordField(
            value = state.password,
            onValueChange = { actions.onChange(AuthField.PASSWORD, it) },
            label = "Password",
            error = state.fieldErrors[AuthField.PASSWORD],
            visible = passwordVisible,
            onToggleVisible = onTogglePassword,
            imeAction = ImeAction.Done,
            onDone = actions.onSubmit,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            RbTextButton(
                text = "Forgot password?",
                onClick = { actions.onSwitchMode(AuthMode.RESET_PASSWORD) },
                contentColor = MidnightNavy,
            )
        }
        Spacer(Modifier.height(8.dp))
        RbButton(
            text = "Log in",
            onClick = actions.onSubmit,
            modifier = Modifier.fillMaxWidth(),
            isLoading = state.isLoading,
        )
        SwitchRow(
            prompt = "New to Remnant Box?",
            action = "Create account",
            onClick = { actions.onSwitchMode(AuthMode.CREATE_ACCOUNT) },
        )

    }
}

@Composable
private fun CreateAccountForm(
    state: AuthUiState,
    actions: AuthActions,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
) {
    Column {
        AuthTextField(
            value = state.username,
            onValueChange = { actions.onChange(AuthField.USERNAME, it) },
            label = "Username",
            icon = Icons.Rounded.Person,
            error = state.fieldErrors[AuthField.USERNAME],
        )
        Spacer(Modifier.height(12.dp))
        AuthTextField(
            value = state.email,
            onValueChange = { actions.onChange(AuthField.EMAIL, it) },
            label = "Email",
            icon = Icons.Rounded.Email,
            error = state.fieldErrors[AuthField.EMAIL],
            keyboardType = KeyboardType.Email,
        )
        Spacer(Modifier.height(12.dp))
        AuthPasswordField(
            value = state.password,
            onValueChange = { actions.onChange(AuthField.PASSWORD, it) },
            label = "Password (8 or more characters)",
            error = state.fieldErrors[AuthField.PASSWORD],
            visible = passwordVisible,
            onToggleVisible = onTogglePassword,
            imeAction = ImeAction.Done,
            onDone = actions.onSubmit,
        )
        Spacer(Modifier.height(24.dp))
        RbButton(
            text = "Create account",
            onClick = actions.onSubmit,
            modifier = Modifier.fillMaxWidth(),
            isLoading = state.isLoading,
        )
        SwitchRow(
            prompt = "Already have an account?",
            action = "Log in",
            onClick = { actions.onSwitchMode(AuthMode.SIGN_IN) },
        )

    }
}

@Composable
private fun VerifyEmailForm(
    state: AuthUiState,
    actions: AuthActions,
) {
    Column {
        AuthTextField(
            value = state.email,
            onValueChange = { actions.onChange(AuthField.EMAIL, it) },
            label = "Email",
            icon = Icons.Rounded.Email,
            error = state.fieldErrors[AuthField.EMAIL],
            keyboardType = KeyboardType.Email,
        )
        Spacer(Modifier.height(12.dp))
        OtpBoxes(
        code = state.verificationCode,
        onCodeChange = { actions.onChange(AuthField.VERIFICATION_CODE, it) },
           isError = state.fieldErrors[AuthField.VERIFICATION_CODE] != null,
            onDone = actions.onSubmit,
    )

    state.fieldErrors[AuthField.VERIFICATION_CODE]?.let { error ->
            Text(
                text = error,
                color = ErrorOnLight,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
    }
        Spacer(Modifier.height(24.dp))
        RbButton(
            text = "Verify email",
            onClick = actions.onSubmit,
            modifier = Modifier.fillMaxWidth(),
            isLoading = state.isLoading,
        )
        Spacer(Modifier.height(4.dp))
        RbTextButton(
            text = if (state.resendSeconds > 0) "Resend code in ${state.resendSeconds}s" else "Resend code",
            onClick = actions.onResend,
            modifier = Modifier.fillMaxWidth(),
            contentColor = MidnightNavy,
            enabled = state.resendSeconds == 0 && !state.isLoading,
        )
        RbTextButton(
            text = "Back to log in",
            onClick = { actions.onSwitchMode(AuthMode.SIGN_IN) },
            modifier = Modifier.fillMaxWidth(),
            contentColor = MidnightNavy.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun ResetPasswordForm(
    state: AuthUiState,
    actions: AuthActions,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
) {
    Column {
        if (state.resetStep == ResetStep.REQUEST) {
            AuthTextField(
                value = state.email,
                onValueChange = { actions.onChange(AuthField.EMAIL, it) },
                label = "Email",
                icon = Icons.Rounded.Email,
                error = state.fieldErrors[AuthField.EMAIL],
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                onDone = actions.onSubmit,
            )
            Spacer(Modifier.height(16.dp))
            RbButton(
                text = "Send reset code",
                onClick = actions.onSubmit,
                modifier = Modifier.fillMaxWidth(),
                isLoading = state.isLoading,
            )
        } else {
           OtpBoxes(
                code = state.resetCode,
                onCodeChange = { actions.onChange(AuthField.RESET_CODE, it) },
                isError = state.fieldErrors[AuthField.RESET_CODE] != null,
                onDone = actions.onSubmit,
            )

            state.fieldErrors[AuthField.RESET_CODE]?.let { error ->
                Text(
                    text = error,
                    color = ErrorOnLight,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            AuthPasswordField(
                value = state.newPassword,
                onValueChange = { actions.onChange(AuthField.NEW_PASSWORD, it) },
                label = "New password (8 or more characters)",
                error = state.fieldErrors[AuthField.NEW_PASSWORD],
                visible = passwordVisible,
                onToggleVisible = onTogglePassword,
                imeAction = ImeAction.Done,
                onDone = actions.onSubmit,
            )
            Spacer(Modifier.height(24.dp))
            RbButton(
                text = "Update password",
                onClick = actions.onSubmit,
                modifier = Modifier.fillMaxWidth(),
                isLoading = state.isLoading,
            )
            Spacer(Modifier.height(4.dp))
            RbTextButton(
                text = "Use a different email",
                onClick = { actions.onSwitchMode(AuthMode.RESET_PASSWORD) },
                modifier = Modifier.fillMaxWidth(),
                contentColor = MidnightNavy,
            )
        }
        RbTextButton(
            text = "Back to log in",
            onClick = { actions.onSwitchMode(AuthMode.SIGN_IN) },
            modifier = Modifier.fillMaxWidth(),
            contentColor = MidnightNavy.copy(alpha = 0.7f),
        )
    }
}

// ---- Small shared pieces ----------------------------------------------------------------------

@Composable
private fun OtpBoxes(
    code: String,
    onCodeChange: (String) -> Unit,
    isError: Boolean,
    onDone: () -> Unit,
) {
    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(
            onDone = { onDone() },
        ),
               modifier = Modifier.fillMaxWidth(),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(6) { index ->
                    val borderColor = when {
                        isError -> ErrorOnLight
                        index == code.length -> SkyBlue
                        else -> PowderBlue
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .border(
                                width = 2.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(12.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = code.getOrNull(index)?.toString().orEmpty(),
                            label = "OTP digit",
                            transitionSpec = {
                                slideInVertically { it } + fadeIn() togetherWith fadeOut()
                            },
                        ) { digit ->
                            Text(
                                text = digit,
                                style = MaterialTheme.typography.titleLarge,
                                color = MidnightNavy,
                            )
                        }
                    }
                }
            }
        },
    )
}
@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    error: String?,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    RbTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        leadingIcon = icon,
        errorText = error,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) },
            onDone = { onDone() },
        ),
    )
}

@Composable
private fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    imeAction: ImeAction,
    onDone: () -> Unit,
) {
    RbTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        leadingIcon = Icons.Rounded.Lock,
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password",
                )
            }
        },
        errorText = error,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

@Composable
private fun AuthBannerView(banner: AuthBanner) {
    val contentColor = if (banner.isError) ErrorOnLight else MidnightNavy
    val containerColor = if (banner.isError) ErrorOnLight.copy(alpha = 0.12f) else MidnightNavy.copy(alpha = 0.08f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor, RoundedCornerShape(16.dp))
            .padding(14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = if (banner.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Info,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = banner.text,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
        )
    }
}

@Composable
private fun SwitchRow(prompt: String, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = MidnightNavy.copy(alpha = 0.75f),
        )
        RbTextButton(text = action, onClick = onClick, contentColor = MidnightNavy)
    }
}



// ---- Header (unchanged design) ----------------------------------------------------------------

@Composable
private fun AuthHeader(
    headerHeight: Dp,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(headerHeight),
    ) {
        // Sky blue wave peeking out beneath the photo.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 16.dp)
                .background(
                    SkyBlue,
                    WaveShape(amplitude = 24.dp, edge = WaveEdge.Bottom, crestFirst = false),
                ),
        )
        // Photo, clipped to its own wavy bottom edge.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(WaveShape(amplitude = 24.dp, edge = WaveEdge.Bottom, crestFirst = true)),
        ) {
            Image(
                painter = painterResource(R.drawable.landing_graduate),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0.7f, 0f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to MidnightNavy.copy(alpha = 0.70f),
                            1f to MidnightNavy.copy(alpha = 0.40f),
                        ),
                    ),
            )
        }

        // Organic blobs over the photo.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-50).dp)
                .size(190.dp)
                .background(SkyBlue.copy(alpha = 0.35f), RbBlobs.Large),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-70).dp, y = 40.dp)
                .size(150.dp)
                .background(PowderBlue.copy(alpha = 0.22f), RbBlobs.Medium),
        )

        // Back button.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(MidnightNavy.copy(alpha = 0.5f))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = RbWhite,
            )
        }

        // Logo and wordmark.
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.rb_logo),
                contentDescription = "Remnant Box logo",
                modifier = Modifier
                    .size(76.dp)
                    .shadow(12.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .border(BorderStroke(1.dp, RbWhite.copy(alpha = 0.35f)), RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Remnant Box",
                style = MaterialTheme.typography.titleLarge,
                color = RbWhite,
            )
            Text(
                text = "Your study space",
                style = MaterialTheme.typography.bodyMedium,
                color = PowderBlue,
            )
        }
    }
}
