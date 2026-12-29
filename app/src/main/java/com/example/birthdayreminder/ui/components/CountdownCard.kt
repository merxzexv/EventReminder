package com.example.birthdayreminder.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.domain.BirthdayCalculator
import java.time.LocalDate

@Composable
fun CountdownCard(
    birthday: Birthday?,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    onClick: ((Birthday) -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (birthday != null && onClick != null) {
                    Modifier.clickable { onClick(birthday) }
                } else {
                    Modifier
                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Next Birthday",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )

            if (birthday != null) {
                val daysUntil = BirthdayCalculator.getDaysUntilNextBirthday(birthday.date, today)
                val upcomingAge = BirthdayCalculator.getUpcomingAge(birthday.date, today)

                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarView(
                        name = birthday.name,
                        photoPath = birthday.photoPath,
                        size = 52.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = birthday.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (daysUntil == 1L) {
                                "In 1 day (turning $upcomingAge)"
                            } else {
                                "In $daysUntil days (turning $upcomingAge)"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No upcoming birthdays",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}
