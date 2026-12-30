package com.daymark.app.ui.screens.today.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.ui.theme.AmberAccent

/**
 * Contextual onboarding banner shown only when the user has an active alarm task today
 * and Android 12+ exact-alarm access is currently disabled.
 */
@Composable
fun ExactAlarmPermissionBanner(
    onEnableClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.secondaryContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEnableClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = AmberAccent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Allow exact alarms",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                )
                Text(
                    text = "Needed for on-time lock-screen Gym & Run alerts.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.onSurfaceVariant
                    )
                )
            }
            Text(
                text = "Enable",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = AmberAccent,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}
