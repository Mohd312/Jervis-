package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ProblemSolverPlan
import com.example.data.model.ResearchReport
import com.example.data.model.UiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalJarvisColors

@Composable
fun ProblemSolverScreen(
    solverState: UiState<ProblemSolverPlan>?,
    reportsState: UiState<List<ResearchReport>>,
    onSolveProblem: (String) -> Unit,
    onSavePlan: (String, ProblemSolverPlan) -> Unit,
    onSendToCodingStudio: (String) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    val jarvisColors = LocalJarvisColors.current
    var problemInput by remember { mutableStateOf("") }

    val savedPlans = (reportsState as? UiState.Success)?.data
        ?.filter { it.reportType == "problem_solver" }
        .orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("SOLVE ANY PROBLEM", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Describe any challenge in Technology, Business, Education, Creativity, or Daily Life. JARVIS analyzes constraints, compares options, builds a step-by-step plan, and generates an execution blueprint.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "I want an app that connects people who need food with people who have extra food." to "FoodShare App",
                    "Design a 12-week study plan to master full-stack web engineering and launch a portfolio." to "Education Plan",
                    "Launch a sustainable local coffee delivery business with low startup capital." to "Business Launch",
                    "Organize my chaotic daily schedule and automate evening meeting summaries." to "Productivity System"
                ).forEach { (prompt, label) ->
                    AssistChip(onClick = { problemInput = prompt }, label = { Text(label) })
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = problemInput,
                onValueChange = { problemInput = it },
                label = { Text("Describe your problem or goal in natural language...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("problem_solver_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = { onSolveProblem(problemInput) },
                enabled = problemInput.isNotBlank() && solverState !is UiState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("solve_problem_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyze & Solve Problem")
            }
        }

        when (solverState) {
            is UiState.Loading -> {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Synthesizing options, architecture, and execution steps...")
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(solverState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                    }
                }
            }
            is UiState.Success -> {
                val plan = solverState.data
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(plan.title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onSavePlan(problemInput, plan) }) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save Blueprint")
                                }
                                Button(onClick = { onSendToCodingStudio("${plan.title}: $problemInput\n\n${plan.generatedBlueprint}") }) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Build in Code Studio")
                                }
                            }

                            SolverSection("1. PROBLEM UNDERSTANDING", plan.problemUnderstanding)
                            SolverListSection("2. CLARIFYING QUESTIONS", plan.clarifyingQuestions)
                            SolverListSection("3. OPTIONS COMPARISON", plan.optionsComparison)
                            SolverListSection("4. STEP-BY-STEP PLAN", plan.stepByStepPlan)
                            SolverListSection("5. RECOMMENDED TOOLS", plan.recommendedTools)

                            Column {
                                Text("6. GENERATED BLUEPRINT (${plan.artifactType.uppercase()})", style = MaterialTheme.typography.labelMedium, color = jarvisColors.goldAccent)
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = plan.generatedBlueprint,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            SolverListSection("7. VERIFICATION CHECKS", plan.verificationChecks)
                            SolverSection("8. FINAL OUTCOME", plan.finalOutcome)
                        }
                    }
                }
            }
            null -> Unit
        }

        if (savedPlans.isNotEmpty()) {
            item {
                Text("SAVED SOLUTION BLUEPRINTS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            items(savedPlans, key = { it.id }) { report ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(report.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteReport(report.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete blueprint")
                            }
                        }
                        Text(report.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                    }
                }
            }
        }
    }
}

@Composable
private fun SolverSection(label: String, body: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SolverListSection(label: String, itemsList: List<String>) {
    if (itemsList.isEmpty()) return
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
        itemsList.forEach { item ->
            Text("• $item", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}
