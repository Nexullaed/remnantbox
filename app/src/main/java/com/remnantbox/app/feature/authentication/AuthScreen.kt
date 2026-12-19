package com.remnantbox.app.feature.authentication

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.remnantbox.app.R
import com.remnantbox.app.core.ui.components.RbBlobs
import com.remnantbox.app.core.ui.components.RbButton
import com.remnantbox.app.core.ui.components.RbCard
import com.remnantbox.app.core.ui.components.RbTextButton
import com.remnantbox.app.core.ui.components.RbTextField
import com.remnantbox.app.core.ui.components.WaveEdge
import com.remnantbox.app.core.ui.components.WaveShape
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.RbWhite
import com.remnantbox.app.core.ui.theme.SkyBlue

// The header is a share of the screen height (clamped), so the wave and card sit lower on taller phones.
private const val HEADER_SCREEN_FRACTION = 0.44f
private val HeaderMinHeight = 330.dp
private val HeaderMaxHeight = 420.dp
private val CardOverlap = 56.dp

/**
 * Log in / create account. A photo header with a wavy bottom edge and organic blobs, with the form
 * card overlapping the wave.
 *
 * Prototype note: this validates the form but does not create or check a real account yet.
 * Real authentication (server-side credentials, secure token storage) arrives with the backend stage.
 */
@Composable
fun AuthScreen(
    startInRegister: Boolean,
    onBack: () -> Unit,
    onAuthenticated: () -> Unit,
) {
    var isRegister by rememberSaveable { mutableStateOf(startInRegister) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    // Deliberately not saveable: a password should not be written into saved instance state.
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val headerHeight = (screenHeight * HEADER_SCREEN_FRACTION).coerceIn(HeaderMinHeight, HeaderMaxHeight)

    val nameValid = name.isNotBlank()
    val emailValid = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val passwordValid = if (isRegister) password.length >= 8 else password.isNotEmpty()

    val nameError = if (submitted && isRegister && !nameValid) "Enter the name you'd like us to use" else null
    val emailError = if (submitted && !emailValid) "Enter a valid email address" else null
    val passwordError = when {
        !submitted || passwordValid -> null
        isRegister -> "Use at least 8 characters"
        else -> "Enter your password"
    }

    fun submit() {
        submitted = true
        focusManager.clearFocus()
        if (emailValid && passwordValid && (!isRegister || nameValid)) {
            onAuthenticated()
        }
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
                        Text(
                            text = if (isRegister) "Create your account" else "Welcome back",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isRegister) "Set up Remnant Box in a minute." else "Log in to continue studying.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MidnightNavy.copy(alpha = 0.75f),
                        )
                        Spacer(Modifier.height(20.dp))

                        AnimatedVisibility(visible = isRegister) {
                            Column {
                                RbTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = "Display name",
                                    leadingIcon = Icons.Rounded.Person,
                                    errorText = nameError,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                    ),
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                        }

                        RbTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = "Email",
                            leadingIcon = Icons.Rounded.Email,
                            errorText = emailError,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            ),
                        )
                        Spacer(Modifier.height(12.dp))
                        RbTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = "Password",
                            leadingIcon = Icons.Rounded.Lock,
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    )
                                }
                            },
                            errorText = passwordError,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                        )
                        Spacer(Modifier.height(24.dp))

                        RbButton(
                            text = if (isRegister) "Create account" else "Log in",
                            onClick = { submit() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isRegister) "Already have an account?" else "New to Remnant Box?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MidnightNavy.copy(alpha = 0.75f),
                            )
                            RbTextButton(
                                text = if (isRegister) "Log in" else "Create account",
                                onClick = {
                                    isRegister = !isRegister
                                    submitted = false
                                },
                                contentColor = MidnightNavy,
                            )
                        }
                        RbTextButton(
                            text = "Skip for now",
                            onClick = onAuthenticated,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            contentColor = MidnightNavy.copy(alpha = 0.7f),
                        )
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
