package com.example.birthdayreminder.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.birthdayreminder.ui.components.ImportFormatDialog
import com.example.birthdayreminder.viewmodel.BirthdayViewModel
import kotlinx.coroutines.launch

private data class IntroPageData(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val highlights: List<String>
)

@Composable
fun OnboardingScreen(viewModel: BirthdayViewModel) {
    val pages = remember {
        listOf(
            IntroPageData(
                icon = Icons.Default.Cake,
                title = "Welcome to BirthdayReminder",
                description = "Keep every birthday organized in a fast, 100% offline, and private space on your device.",
                highlights = listOf(
                    "Today's Birthdays & Upcoming filters",
                    "Interactive Calendar view to browse and add birthdays by date",
                    "No accounts, no cloud tracking, and no unnecessary permissions"
                )
            ),
            IntroPageData(
                icon = Icons.Default.Category,
                title = "Photos, Categories & Bulk Tools",
                description = "Organize hundreds or thousands of birthdays effortlessly.",
                highlights = listOf(
                    "Add profile pictures with Android's native Photo Picker",
                    "Create & assign multiple categories (School, Friends, Family, Office...)",
                    "Instant search, sorting, filtering, multi-select, and bulk editing"
                )
            ),
            IntroPageData(
                icon = Icons.Default.NotificationsActive,
                title = "Reliable, Personalized Reminders",
                description = "Never miss a celebration with exact scheduling tailored to each person.",
                highlights = listOf(
                    "Set a default reminder schedule and customize or mute per person",
                    "Personalize reminder alerts with your favorite sounds",
                    "Pick Floating, Standard, Sticky, or Quiet notification styles"
                )
            ),
            IntroPageData(
                icon = Icons.Default.GroupAdd,
                title = "Bulk Add Your Birthdays",
                description = "Already have a list of birthdays? Import them in seconds, or start fresh and add them later.",
                highlights = listOf(
                    "Import from a .txt (CSV) or .json backup file",
                    "Paste a list directly (e.g. Name, YYYY-MM-DD)",
                    "You can also import, export, or backup anytime in Settings"
                )
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showPasteDialog by remember { mutableStateOf(false) }
    var pendingFileText by remember { mutableStateOf<String?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (text.isBlank()) {
                    feedbackMessage = "Selected file is empty."
                } else {
                    pendingFileText = text
                }
            }.onFailure {
                feedbackMessage = "Failed to read file."
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Skip Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { viewModel.completeOnboarding() }) {
                    Text("Skip")
                }
            }

            // Pager Content
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { pageIndex ->
                val page = pages[pageIndex]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(88.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = page.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        page.highlights.forEach { bullet ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    if (pageIndex == pages.lastIndex) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { importLauncher.launch("*/*") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import File")
                            }
                            OutlinedButton(
                                onClick = { showPasteDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.EditNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste List")
                            }
                        }

                        feedbackMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom Indicators & Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    TextButton(onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }) {
                        Text("Back")
                    }
                } else {
                    Spacer(modifier = Modifier.width(64.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .size(if (active) 10.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                if (pagerState.currentPage < pages.lastIndex) {
                    Button(onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }) {
                        Text("Next")
                    }
                } else {
                    Button(onClick = { viewModel.completeOnboarding() }) {
                        Text("Get Started")
                    }
                }
            }
        }
    }

    pendingFileText?.let { fileText ->
        ImportFormatDialog(
            initialText = fileText,
            allowTextEdit = false,
            allowReplaceOption = false,
            onImport = { text, format, replace ->
                viewModel.importBirthdays(text, replaceExisting = replace, format = format) { count ->
                    feedbackMessage = if (count > 0) "Added $count birthdays!" else "No valid entries found."
                }
                pendingFileText = null
            },
            onDismiss = { pendingFileText = null }
        )
    }

    if (showPasteDialog) {
        ImportFormatDialog(
            initialText = "",
            allowTextEdit = true,
            allowReplaceOption = false,
            onImport = { text, format, replace ->
                viewModel.importBirthdays(text, replaceExisting = replace, format = format) { count ->
                    feedbackMessage = if (count > 0) "Added $count birthdays!" else "No valid entries found."
                }
                showPasteDialog = false
            },
            onDismiss = { showPasteDialog = false }
        )
    }
}
