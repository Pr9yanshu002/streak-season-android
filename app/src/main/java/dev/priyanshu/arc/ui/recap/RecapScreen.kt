package dev.priyanshu.arc.ui.recap

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.priyanshu.arc.ui.theme.StreakTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun RecapRoute(
    arcId: String,
    onRunAgain: () -> Unit,
    onStartNew: () -> Unit,
    onBack: () -> Unit,
    // Keyed by arcId: koinViewModel() alone keeps one RecapViewModel for the
    // whole process, so a second recap would flash the first one's cards
    // until load() resets it.
    viewModel: RecapViewModel = koinViewModel(key = arcId),
    modifier: Modifier = Modifier,
) {
    // Re-load whenever the arc id changes; koinViewModel() caches by class, so
    // a fresh recap for a different arc still re-reads (same reason TodayRoute
    // drives refresh()).
    LaunchedEffect(arcId) { viewModel.load(arcId) }
    BackHandler(onBack = onBack)

    val state by viewModel.state.collectAsState()
    RecapScreen(state = state, onRunAgain = onRunAgain, onStartNew = onStartNew, modifier = modifier)
}

@Composable
fun RecapScreen(
    state: RecapUiState,
    onRunAgain: () -> Unit,
    onStartNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        is RecapUiState.Loading ->
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

        is RecapUiState.Unavailable ->
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No recap for this arc.", textAlign = TextAlign.Center)
            }

        is RecapUiState.Loaded -> {
            // One card per screen, swiped vertically (docs/tasks/15). foundation's
            // VerticalPager — no new dependency.
            val pagerState = rememberPagerState(pageCount = { state.cards.size })
            VerticalPager(state = pagerState, modifier = modifier.fillMaxSize()) { page ->
                RecapCardView(
                    card = state.cards[page],
                    onRunAgain = onRunAgain,
                    onStartNew = onStartNew,
                )
            }
        }
    }
}

// Every card fills its slot and centres its content, taking size only from the
// slot it's given — never from screen measurements — so the next task can
// render these same composables into a fixed-size PNG (docs/tasks/15).
@Composable
private fun RecapCardView(
    card: RecapCard,
    onRunAgain: () -> Unit,
    onStartNew: () -> Unit,
) {
    // Temporary until pieces 5–6 draw the real cards: shows each card's raw
    // values so the mapping can be checked on a real arc.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(card::class.simpleName.orEmpty(), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(card.toString(), style = MaterialTheme.typography.bodySmall)
        if (card is RecapCard.WhatNext) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onRunAgain, modifier = Modifier.fillMaxWidth()) { Text("Run it again") }
            OutlinedButton(onClick = onStartNew, modifier = Modifier.fillMaxWidth()) { Text("Start something new") }
        }
    }
}
