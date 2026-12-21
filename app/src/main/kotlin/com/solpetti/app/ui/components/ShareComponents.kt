package com.solpetti.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solpetti.app.R
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.share.AppLinks
import com.solpetti.app.share.Sharing
import com.solpetti.app.ui.theme.SolPetti

/** Share options for one word: WhatsApp card, image, plain text, and our other apps. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordShareSheet(word: WordEntry, onDismiss: () -> Unit, onExploreApps: () -> Unit) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SolPetti.colors.surface,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp).testTag("share_sheet")) {
            Text(
                stringResource(R.string.share_title),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SolPetti.colors.textPrimary,
            )
            SheetRow(Icons.Filled.Chat, stringResource(R.string.share_whatsapp)) {
                onDismiss(); Sharing.shareWordCard(context, word, whatsappOnly = true)
            }
            SheetRow(Icons.Filled.Image, stringResource(R.string.share_as_image)) {
                onDismiss(); Sharing.shareWordCard(context, word)
            }
            SheetRow(Icons.Filled.ShortText, stringResource(R.string.share_as_text)) {
                onDismiss(); Sharing.shareText(context, Sharing.wordText(context, word))
            }
            HorizontalDivider(Modifier.padding(horizontal = 24.dp, vertical = 4.dp), color = SolPetti.colors.divider)
            SheetRow(Icons.Filled.Apps, stringResource(R.string.explore_more_apps)) {
                onDismiss(); onExploreApps()
            }
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = SolPetti.colors.textPrimary, modifier = Modifier.size(24.dp))
        Text(
            label,
            modifier = Modifier.weight(1f).padding(start = 16.dp),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = SolPetti.colors.textPrimary,
        )
    }
}

/** List of our other apps on Google Play, plus a link to see them all. */
@Composable
fun ExploreAppsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SolPetti.colors.surface,
        title = { Text(stringResource(R.string.explore_more_apps), color = SolPetti.colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.testTag("explore_apps")) {
                AppLinks.moreApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { Sharing.openApp(context, app.packageName) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(app.nameRes), fontWeight = FontWeight.SemiBold, color = SolPetti.colors.textPrimary)
                            Text(stringResource(app.descRes), style = MaterialTheme.typography.bodySmall, color = SolPetti.colors.textSecondary)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SolPetti.colors.textSecondary)
                    }
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { Sharing.openUrl(context, AppLinks.DEVELOPER_PAGE) }) {
                    Text(stringResource(R.string.explore_see_all), color = SolPetti.colors.primaryVariant)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok), color = SolPetti.colors.textPrimary) }
        },
    )
}
