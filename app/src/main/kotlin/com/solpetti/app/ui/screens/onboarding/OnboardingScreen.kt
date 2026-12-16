package com.solpetti.app.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solpetti.app.R
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.SolPettiViewModelFactory
import com.solpetti.app.ui.components.PillButton
import com.solpetti.app.ui.theme.SolPetti

private data class OnboardingPage(val title: String, val body: String)

@Composable
fun OnboardingScreen(container: AppContainer, onDone: () -> Unit) {
    val viewModel: OnboardingViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val pages = listOf(
        OnboardingPage(stringResource(R.string.app_name), stringResource(R.string.app_tagline)),
        OnboardingPage(stringResource(R.string.onboarding_page_learn_title), stringResource(R.string.onboarding_page_learn_body)),
        OnboardingPage(stringResource(R.string.onboarding_page_offline_title), stringResource(R.string.onboarding_page_offline_body)),
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val context = androidx.compose.ui.platform.LocalContext.current
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> viewModel.completeOnboarding(granted); onDone() }
    val finish: () -> Unit = {
        if (com.solpetti.app.notification.NotificationPermission.needsRequest(context)) {
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.completeOnboarding(com.solpetti.app.notification.NotificationPermission.isGranted(context))
            onDone()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(SolPetti.colors.background).padding(24.dp)) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        pages[page].title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = SolPetti.colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        pages[page].body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SolPetti.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        val isLastPage = pagerState.currentPage == pages.size - 1
        if (isLastPage) {
            PillButton(
                text = stringResource(R.string.onboarding_get_started),
                onClick = finish,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            TextButton(onClick = finish, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_skip))
            }
        }
    }
}
