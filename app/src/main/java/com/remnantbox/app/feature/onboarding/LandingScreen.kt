package com.remnantbox.app.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.remnantbox.app.R
import com.remnantbox.app.core.ui.components.RbBlobs
import com.remnantbox.app.core.ui.components.RbButton
import com.remnantbox.app.core.ui.components.RbOutlinedButton
import com.remnantbox.app.core.ui.components.RbTextButton
import com.remnantbox.app.core.ui.components.WaveEdge
import com.remnantbox.app.core.ui.components.WaveShape
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.RbWhite
import com.remnantbox.app.core.ui.theme.SkyBlue
import kotlinx.coroutines.delay

private data class LandingSlide(
    @DrawableRes val image: Int,
    val title: String,
    val subtitle: String,
    /** Horizontal / vertical crop focus, -1f (left/top) to 1f (right/bottom). */
    val focusX: Float,
    val focusY: Float,
)

private val LandingSlides = listOf(
    LandingSlide(
        image = R.drawable.landing_campus,
        title = "Organise every course",
        subtitle = "Keep notes, folders and documents together in My Box, even offline.",
        focusX = 0f,
        focusY = 0f,
    ),
    LandingSlide(
        image = R.drawable.landing_graduate,
        title = "Plan every session",
        subtitle = "Schedule study time and get reminders so you always know what's next.",
        focusX = 0.7f,
        focusY = 0f,
    ),
    LandingSlide(
        image = R.drawable.landing_together,
        title = "Learn with Remnant AI",
        subtitle = "Turn your own notes into summaries and quizzes when you're ready.",
        focusX = 0f,
        focusY = 0f,
    ),
)

private const val SlideDelayMillis = 5_000L
private const val PhotoHeightFraction = 0.66f

/**
 * First screen: the three photos crossfade as the backdrop, a layered wavy sheet rises from the
 * bottom, and organic blobs add depth. Tap a dot to jump to a photo.
 */
@Composable
fun LandingScreen(
    onGetStarted: () -> Unit,
    onLogIn: () -> Unit,
    onSkip: () -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }

    // Restarts whenever the page changes, so tapping a dot also resets the timer.
    LaunchedEffect(page) {
        delay(SlideDelayMillis)
        page = (page + 1) % LandingSlides.size
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
    ) {
        // Photo backdrop (top of the screen) with a navy scrim for legibility.
        Crossfade(
            targetState = page,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(PhotoHeightFraction),
            animationSpec = tween(durationMillis = 900),
            label = "landing-backdrop",
        ) { index ->
            val slide = LandingSlides[index]
            Image(
                painter = painterResource(slide.image),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(slide.focusX, slide.focusY),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(PhotoHeightFraction)
                .background(
                    Brush.verticalGradient(
                        0f to MidnightNavy.copy(alpha = 0.60f),
                        0.45f to MidnightNavy.copy(alpha = 0.10f),
                        1f to MidnightNavy.copy(alpha = 0.85f),
                    ),
                ),
        )

        // Organic blobs floating over the photo.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 80.dp, y = 130.dp)
                .size(200.dp)
                .background(SkyBlue.copy(alpha = 0.30f), RbBlobs.Large),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-100).dp, y = (-90).dp)
                .size(210.dp)
                .background(PowderBlue.copy(alpha = 0.18f), RbBlobs.Medium),
        )

        // Brand header.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.rb_logo),
                contentDescription = "Remnant Box logo",
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Remnant Box",
                style = MaterialTheme.typography.titleMedium,
                color = RbWhite,
            )
            Spacer(Modifier.weight(1f))
            RbTextButton(text = "Skip", onClick = onSkip, contentColor = RbWhite)
        }

        // Layered wave sheet: sky blue, powder blue, then the navy sheet that holds the content.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        SkyBlue.copy(alpha = 0.85f),
                        WaveShape(amplitude = 24.dp, edge = WaveEdge.Top, crestFirst = true),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = 18.dp)
                    .background(
                        PowderBlue.copy(alpha = 0.95f),
                        WaveShape(amplitude = 22.dp, edge = WaveEdge.Top, crestFirst = false),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = 36.dp)
                    .background(
                        MidnightNavy,
                        WaveShape(amplitude = 22.dp, edge = WaveEdge.Top, crestFirst = true),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 84.dp, bottom = 24.dp),
            ) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(450)) togetherWith fadeOut(animationSpec = tween(250))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 112.dp),
                    label = "landing-copy",
                ) { index ->
                    val slide = LandingSlides[index]
                    Column {
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PowderBlue.copy(alpha = 0.9f),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                PageDots(
                    count = LandingSlides.size,
                    selectedIndex = page,
                    onSelect = { page = it },
                )
                Spacer(Modifier.height(20.dp))

                RbButton(
                    text = "Get started",
                    onClick = onGetStarted,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                RbOutlinedButton(
                    text = "I already have an account",
                    onClick = onLogIn,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun PageDots(
    count: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 0 until count) {
            val selected = index == selectedIndex
            val dotWidth by animateDpAsState(
                targetValue = if (selected) 24.dp else 8.dp,
                animationSpec = tween(durationMillis = 250),
                label = "dot-width",
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(if (selected) SkyBlue else PowderBlue.copy(alpha = 0.35f)),
                )
            }
        }
    }
}
