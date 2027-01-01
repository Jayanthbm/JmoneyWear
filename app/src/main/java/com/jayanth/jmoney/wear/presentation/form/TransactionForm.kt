package com.jayanth.jmoney.wear.presentation.form

import android.app.Activity
import android.app.RemoteInput
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.wear.input.RemoteInputIntentHelper
import com.jayanth.jmoney.wear.data.database.CategoryEntity
import com.jayanth.jmoney.wear.data.database.PayeeEntity
import com.jayanth.jmoney.wear.presentation.common.buttons.ExpressiveButton
import com.jayanth.jmoney.wear.presentation.common.cards.ExpressiveCard
import com.jayanth.jmoney.wear.presentation.utils.VoiceExpenseParser
import com.jayanth.jmoney.wear.presentation.utils.formatCurrency

data class TransactionFormData(
    val amount: Double,
    val type: String,
    val category: CategoryEntity?,
    val payee: PayeeEntity?,
    val description: String
)

@Composable
fun TransactionForm(
    initialData: TransactionFormData,
    categories: List<CategoryEntity>,
    payees: List<PayeeEntity>,
    onConfirm: (TransactionFormData) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var amount by remember { mutableStateOf(initialData.amount) }
    var type by remember { mutableStateOf(initialData.type) }
    var selectedCategory by remember { mutableStateOf<CategoryEntity?>(initialData.category) }
    var selectedPayee by remember { mutableStateOf<PayeeEntity?>(initialData.payee) }
    var description by remember { mutableStateOf(initialData.description) }
    
    var showCategorySelection by remember { mutableStateOf(false) }
    var showPayeeSelection by remember { mutableStateOf(false) }
    var showNumericKeypad by remember { mutableStateOf(false) }
    
    val listState = rememberTransformingLazyColumnState()
    
    // Description input launcher
    val descInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val results = RemoteInput.getResultsFromIntent(result.data)
        val desc = results?.getCharSequence("description")?.toString()
        if (desc != null) {
            description = desc
        }
    }
    
    val launchDescInput = {
        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        val remoteInputs = listOf(
            RemoteInput.Builder("description")
                .setLabel("Description (optional)")
                .build()
        )
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, remoteInputs)
        descInputLauncher.launch(intent)
    }

    // Direct voice recognition launcher (opens Watch mic without keyboard)
    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = if (result.resultCode == Activity.RESULT_OK) {
            result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?: RemoteInput.getResultsFromIntent(result.data)
                    ?.getCharSequence("voice_entry")
                    ?.toString()
        } else {
            null
        }
        if (!spoken.isNullOrBlank()) {
            val parsed = VoiceExpenseParser.parse(spoken)
            if (parsed != null) {
                amount = parsed.amount
                if (parsed.keyword.isNotBlank()) {
                    description = parsed.keyword
                }
                val lowerSpoken = spoken.lowercase()
                val matchedPayee = payees
                    .sortedByDescending { it.name.length }
                    .firstOrNull { it.name.isNotBlank() && lowerSpoken.contains(it.name.lowercase()) }
                val matchedCategory = categories
                    .filter { it.type.equals(type, ignoreCase = true) }
                    .sortedByDescending { it.name.length }
                    .firstOrNull { it.name.isNotBlank() && lowerSpoken.contains(it.name.lowercase()) }
                if (matchedPayee != null) selectedPayee = matchedPayee
                if (matchedCategory != null) selectedCategory = matchedCategory

                val summary = buildList {
                    add(formatCurrency(parsed.amount))
                    matchedCategory?.let { add(it.name) }
                    matchedPayee?.let { add(it.name) }
                }.joinToString(" · ")
                Toast.makeText(context, summary, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Say an amount, e.g. \"Coffee 180\"", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val launchVoiceInput = {
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say e.g. Coffee 180")
        }
        try {
            voiceInputLauncher.launch(speechIntent)
        } catch (_: Exception) {
            val fallback = RemoteInputIntentHelper.createActionRemoteInputIntent()
            val remoteInputs = listOf(
                RemoteInput.Builder("voice_entry")
                    .setLabel("Say e.g. Coffee 180")
                    .build()
            )
            RemoteInputIntentHelper.putRemoteInputsExtra(fallback, remoteInputs)
            voiceInputLauncher.launch(fallback)
        }
    }
    
    BackHandler(onBack = onCancel)
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        when {
            showNumericKeypad -> {
                NumericKeypad(
                    value = amount,
                    onValueChange = { amount = it },
                    onBack = { showNumericKeypad = false },
                    onConfirm = { showNumericKeypad = false }
                )
            }
            showCategorySelection -> {
                CategorySelector(
                    categories = categories,
                    transactionType = type,
                    selectedCategory = selectedCategory,
                    onCategorySelected = { selectedCategory = it },
                    onDismiss = { showCategorySelection = false }
                )
            }
            showPayeeSelection -> {
                PayeeSelector(
                    payees = payees,
                    selectedPayee = selectedPayee,
                    onPayeeSelected = { selectedPayee = it },
                    onDismiss = { showPayeeSelection = false }
                )
            }
            else -> {
                ScreenScaffold(
                    scrollState = listState,
                    scrollIndicator = {
                        ScrollIndicator(state = listState)
                    }
                ) { contentPadding ->
                    TransformingLazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = contentPadding,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                    item {
                        val headerTitle = when (type) {
                            "Income" -> "Log Income"
                            else -> "Log Expense"
                        }
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    // Voice Quick Entry Card (top for instant access without scrolling)
                    item {
                        ExpressiveCard(
                            onClick = { launchVoiceInput() },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Voice Entry",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "Voice Entry",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    // Amount Card
                    item {
                        ExpressiveCard(
                            onClick = { showNumericKeypad = true },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Text(
                                text = "Amount (Tap to Edit)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatCurrency(amount),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    // Category Card
                    item {
                        ExpressiveCard(
                            onClick = { showCategorySelection = true }
                        ) {
                            Text(
                                text = "Category (Tap to Edit)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = selectedCategory?.name ?: "Tap to Select",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selectedCategory == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Payee Card
                    item {
                        ExpressiveCard(
                            onClick = { showPayeeSelection = true }
                        ) {
                            Text(
                                text = "Payee (Tap to Edit)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = selectedPayee?.name ?: "None",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selectedPayee == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Description Card
                    item {
                        ExpressiveCard(
                            onClick = { launchDescInput() }
                        ) {
                            Text(
                                text = "Description (Tap to Edit)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (description.isBlank()) "(empty)" else description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (description.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Action Buttons (Confirm & Cancel)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
                        ) {
                            ExpressiveButton(
                                onClick = onCancel,
                                icon = Icons.Filled.Clear,
                                isPrimary = false,
                                isError = true,
                                size = 52.dp
                            )
                            ExpressiveButton(
                                onClick = {
                                    if (amount <= 0.0) {
                                        Toast.makeText(context, "Please enter an amount > 0", Toast.LENGTH_SHORT).show()
                                    } else {
                                        onConfirm(
                                            TransactionFormData(
                                                amount = amount,
                                                type = type,
                                                category = selectedCategory,
                                                payee = selectedPayee,
                                                description = description
                                            )
                                        )
                                    }
                                },
                                icon = Icons.Filled.Check,
                                isPrimary = true,
                                size = 52.dp
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                }
            }
        }
    }
}
