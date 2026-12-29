package com.example.birthdayreminder.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.data.Category
import com.example.birthdayreminder.domain.BirthdayCalculator
import com.example.birthdayreminder.utils.DateUtils
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun BirthdayCard(
    birthday: Birthday,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    categoriesById: Map<String, Category> = emptyMap(),
    selected: Boolean = false,
    showDivider: Boolean = true,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val upcomingAge = remember(birthday.date, today) {
        BirthdayCalculator.getUpcomingAge(birthday.date, today)
    }
    val isToday = remember(birthday.date, today) {
        BirthdayCalculator.isToday(birthday.date, today)
    }
    val daysUntil = remember(birthday.date, today) {
        if (isToday) 0L else BirthdayCalculator.getDaysUntilNextBirthday(birthday.date, today)
    }
    val personCategories = remember(birthday.categoryIds, categoriesById) {
        birthday.categoryIds.mapNotNull { categoriesById[it] }
    }

    val rowBackground = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.background
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBackground)
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = { onClick?.invoke() },
                        onLongClick = { onLongClick?.invoke() }
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (compact) 7.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarView(
                name = birthday.name,
                photoPath = birthday.photoPath,
                size = if (compact) 38.dp else 46.dp,
                selected = selected
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = birthday.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    personCategories.forEach { cat ->
                        val chipColor = Color(cat.colorHex)
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = chipColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(chipColor.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (!birthday.reminderConfig.useDefault) {
                        Icon(
                            imageVector = if (birthday.reminderConfig.enabled) {
                                Icons.Default.NotificationsActive
                            } else {
                                Icons.Default.NotificationsOff
                            },
                            contentDescription = if (birthday.reminderConfig.enabled) {
                                "Custom reminder"
                            } else {
                                "Muted"
                            },
                            modifier = Modifier.size(15.dp),
                            tint = if (birthday.reminderConfig.enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${DateUtils.formatDisplayDate(birthday.date)} (turning $upcomingAge)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val badgeText = when (daysUntil) {
                0L -> "Today"
                1L -> "1d"
                else -> "${daysUntil}d"
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (daysUntil == 0L) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                }
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (daysUntil == 0L) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}
