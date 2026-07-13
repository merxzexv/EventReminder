package com.example.birthdayreminder.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.domain.BirthdayCalculator
import com.example.birthdayreminder.utils.DateUtils
import java.time.LocalDate

@Composable
fun BirthdayCard(
    birthday: Birthday,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    val upcomingAge = remember(birthday.date, today) {
        BirthdayCalculator.getUpcomingAge(birthday.date, today)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = birthday.name,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "${DateUtils.formatDisplayDate(birthday.date)} (turning $upcomingAge)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}