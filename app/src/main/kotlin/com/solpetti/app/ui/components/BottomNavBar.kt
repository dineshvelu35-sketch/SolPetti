package com.solpetti.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solpetti.app.ui.theme.SolPetti

enum class SolPettiDestination(val route: String, val icon: ImageVector) {
    HOME("home", Icons.Filled.Home),
    DICTIONARY("dictionary", Icons.Filled.MenuBook),
    PRACTICE("practice", Icons.Filled.School),
    SAVED("saved", Icons.Filled.Star),
    SETTINGS("settings", Icons.Filled.Person),
}

/** Floating, pill-shaped bottom navigation bar matching the mockups' rounded-capsule chrome
 * (as opposed to a standard Material bottom bar), with 5 destinations per the product spec. */
@Composable
fun SolPettiBottomNavBar(
    current: SolPettiDestination,
    onSelect: (SolPettiDestination) -> Unit,
    labels: Map<SolPettiDestination, String>,
    modifier: Modifier = Modifier,
) {
    Surface(
        // navigationBarsPadding keeps the bar above the gesture handle / 3-button bar; without it
        // the bar sat underneath the system navigation and could not be tapped.
        modifier = modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(50),
        color = SolPetti.colors.surface,
        border = BorderStroke(1.5.dp, SolPetti.colors.border),
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SolPettiDestination.values().forEach { destination ->
                val selected = destination == current
                NavItem(
                    icon = destination.icon,
                    label = labels[destination].orEmpty(),
                    selected = selected,
                    onClick = { onSelect(destination) },
                )
            }
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = SolPetti.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) colors.primary else androidx.compose.ui.graphics.Color.Transparent,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (selected) 16.dp else 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tint = if (selected) colors.onPrimary else colors.textPrimary
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            if (selected) {
                Box(modifier = Modifier.size(6.dp))
                Text(label, color = tint, maxLines = 1, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
