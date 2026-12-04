package com.attendance.tracker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.attendance.tracker.domain.AcademicRules
import com.attendance.tracker.ui.theme.appearanceTokens
import com.attendance.tracker.ui.theme.attendanceColors

/**
 * Branch input matching [BranchAutocompleteInput.tsx] in /Users/aftab/ams:
 * shows up to 8 matching branch code/label suggestions while allowing custom free-text entry.
 */
@Composable
fun BranchAutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onDone: () -> Unit = {}
) {
    val semantic = MaterialTheme.attendanceColors
    val controlRadius = MaterialTheme.appearanceTokens.controlRadius
    var isFocused by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }

    val suggestions = remember(value) {
        val query = value.trim().lowercase()
        if (query.isEmpty()) {
            emptyList()
        } else {
            AcademicRules.BRANCH_SUGGESTIONS.filter {
                it.code.lowercase().contains(query) ||
                    it.label.lowercase().contains(query)
            }.take(8)
        }
    }

    val showSuggestions = isFocused && !dismissed && suggestions.isNotEmpty() &&
        !suggestions.any { it.code.equals(value.trim(), ignoreCase = true) }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                dismissed = false
                onValueChange(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    isFocused = state.isFocused
                    if (!state.isFocused) dismissed = false
                },
            enabled = enabled,
            singleLine = true,
            placeholder = {
                Text(
                    text = "e.g. CSE, EEE, CIVIL",
                    color = semantic.mutedText
                )
            },
            shape = RoundedCornerShape(controlRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = semantic.inputBackground,
                unfocusedContainerColor = semantic.inputBackground,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = semantic.cardBorder,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(onDone = {
                dismissed = true
                onDone()
            })
        )

        AnimatedVisibility(
            visible = showSuggestions,
            enter = Animations.expandTopFadeIn,
            exit = Animations.shrinkTopFadeOut
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .heightIn(max = 220.dp),
                shape = RoundedCornerShape(controlRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, semantic.cardBorder),
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    suggestions.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.5f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dismissed = true
                                    onValueChange(item.code)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.code,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
