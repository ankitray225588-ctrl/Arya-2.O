package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionType
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.PremiumBadge
import com.example.ui.components.PremiumGateCard
import com.example.ui.theme.AcademicPurple
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTint
import com.example.ui.viewmodel.CatalogSnapshot

@Composable
fun QuestionBankScreen(
    catalogState: UiState<CatalogSnapshot>,
    isPremiumUser: Boolean,
    selectedClass: Int,
    selectedBoard: String,
    selectedLanguage: String,
    subjectFilterId: String,
    chapterFilterId: String,
    onPracticeRecorded: (Boolean) -> Unit,
    onOpenSubscription: () -> Unit
) {
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, MCQ, SHORT, LONG
    val selectedMcqAnswers = remember { mutableStateMapOf<String, Int>() }
    val revealedItems = remember { mutableStateMapOf<String, Boolean>() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Question Bank & Practice",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Class $selectedClass • $selectedBoard • MCQs, Short & Long Answers with Explanations",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "MCQ" to "MCQs", "SHORT" to "Short", "LONG" to "Long").forEach { (key, label) ->
                        FilterChip(
                            selected = typeFilter == key,
                            onClick = { typeFilter = key },
                            label = { Text(label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("qbank_filter_$key")
                        )
                    }
                }
            }

            when (catalogState) {
                is UiState.Loading -> item { LoadingStateBox("Loading question bank...") }
                is UiState.Error -> item { ErrorStateCard(catalogState.message) }
                is UiState.Success -> {
                    val filtered = catalogState.data.questions.filter { q ->
                        val clsMatch = q.classNumber == selectedClass &&
                            (q.board == "Both" || q.board.equals(selectedBoard, true))
                        val subjMatch = subjectFilterId.isBlank() || q.subjectId == subjectFilterId
                        val chapMatch = chapterFilterId.isBlank() || q.chapterId == chapterFilterId
                        val typeMatch = typeFilter == "ALL" || q.questionType.equals(typeFilter, true)
                        clsMatch && subjMatch && chapMatch && typeMatch
                    }.sortedByDescending { it.language.equals(selectedLanguage, true) }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No practice questions found",
                                subtitle = "Try selecting 'All' question types or another class/subject."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
                            val locked = item.premium && !isPremiumUser
                            if (locked) {
                                PremiumGateCard(
                                    title = "Premium Practice Question (${item.subjectName})",
                                    subtitle = "Unlock all extra analytical questions & detailed solutions with ARYA Premium.",
                                    onUpgradeClick = onOpenSubscription
                                )
                            } else {
                                QuestionPracticeCard(
                                    question = item,
                                    selectedOption = selectedMcqAnswers[item.id],
                                    revealed = revealedItems[item.id] == true,
                                    onSelectOption = { optIdx ->
                                        selectedMcqAnswers[item.id] = optIdx
                                    },
                                    onCheckAnswer = {
                                        revealedItems[item.id] = true
                                        val isCorrect = if (item.questionType == QuestionType.MCQ.wireValue) {
                                            selectedMcqAnswers[item.id] == item.correctOptionIndex
                                        } else true
                                        onPracticeRecorded(isCorrect)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionPracticeCard(
    question: QuestionItem,
    selectedOption: Int?,
    revealed: Boolean,
    onSelectOption: (Int) -> Unit,
    onCheckAnswer: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qbank_card_${question.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${question.subjectName} • ${question.questionType} • ${question.difficulty}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcademicPurple,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                PremiumBadge(isPremium = question.premium)
            }

            Text(
                text = question.questionText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            if (question.questionType == QuestionType.MCQ.wireValue && question.options.isNotEmpty()) {
                question.options.forEachIndexed { idx, optText ->
                    val isSelected = selectedOption == idx
                    val isCorrect = idx == question.correctOptionIndex
                    val bgColor = when {
                        revealed && isCorrect -> EmeraldTint
                        revealed && isSelected && !isCorrect -> CrimsonTint
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    }
                    val borderColor = when {
                        revealed && isCorrect -> EmeraldSuccess
                        revealed && isSelected && !isCorrect -> CrimsonAlert
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !revealed) { onSelectOption(idx) }
                            .minimumInteractiveComponentSize()
                            .testTag("qbank_opt_${question.id}_$idx"),
                        color = bgColor,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${'A' + idx}.",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = optText,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (revealed && isCorrect) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Correct", tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            } else if (revealed && isSelected && !isCorrect) {
                                Icon(Icons.Filled.Cancel, contentDescription = "Incorrect", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (!revealed) {
                val canCheck = question.questionType != QuestionType.MCQ.wireValue || selectedOption != null
                Button(
                    onClick = onCheckAnswer,
                    enabled = canCheck,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("qbank_check_${question.id}")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (question.questionType == QuestionType.MCQ.wireValue) "Check Answer" else "Show Model Answer")
                }
            }

            AnimatedVisibility(visible = revealed) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Solution & Explanation",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (question.modelAnswer.isNotBlank()) {
                            Text(
                                text = question.modelAnswer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (question.explanation.isNotBlank()) {
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
