package com.remnantbox.app.feature.ai

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.remnantbox.app.core.ui.components.RbPlaceholderScreen

/** Remnant AI placeholder. AI features arrive only after documents can be stored and viewed. */
@Composable
fun RemnantAiScreen(modifier: Modifier = Modifier) {
    RbPlaceholderScreen(
        title = "Remnant AI",
        subtitle = "Learn from your own notes.",
        icon = Icons.Rounded.AutoAwesome,
        headline = "Your study assistant is on the way",
        message = "Soon you'll choose a document and turn it into summaries, flashcards and quizzes.",
        plannedItems = listOf(
            "Summaries and key terms from your material",
            "Flashcards and quizzes with marked answers",
            "Clear labels for on-device and online processing",
        ),
        modifier = modifier,
    )
}
