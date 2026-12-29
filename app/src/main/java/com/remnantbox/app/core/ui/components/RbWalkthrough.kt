package com.remnantbox.app.core.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue

@Composable
fun RbWalkthrough(
    hasContent: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("rb_walkthrough", Context.MODE_PRIVATE)
    }

    var seen by remember {
        mutableStateOf(preferences.getBoolean("seen", false))
    }
    var step by remember { mutableIntStateOf(0) }

    if (seen || !hasContent) return

    val steps = listOf(
        "1. Add your courses first.",
        "2. Plan study sessions in Planner.",
        "3. Keep your documents in My Box.",
    )

    fun finish() {
        preferences.edit().putBoolean("seen", true).apply()
        seen = true
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = PowderBlue,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Getting started",
                style = MaterialTheme.typography.titleMedium,
                color = MidnightNavy,
            )

            Text(
                text = steps[step],
                style = MaterialTheme.typography.bodyLarge,
                color = MidnightNavy,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = ::finish) {
                    Text("Skip", color = MidnightNavy)
                }

                TextButton(
                    onClick = {
                        if (step == steps.lastIndex) {
                            finish()
                        } else {
                            step++
                        }
                    },
                ) {
                    Text(
                        text = if (step == steps.lastIndex) "Done" else "Next",
                        color = MidnightNavy,
                    )
                }
            }
        }
    }
}
