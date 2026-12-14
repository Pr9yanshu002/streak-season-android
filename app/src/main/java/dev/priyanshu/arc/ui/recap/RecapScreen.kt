package dev.priyanshu.arc.ui.recap

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.priyanshu.arc.R
import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.ui.theme.StreakTheme
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun RecapRoute(
    modifier: Modifier = Modifier,
    arcId: String,
    onRunAgain: () -> Unit,
    onStartNew: () -> Unit,
    onBack: () -> Unit,
    // Keyed by arcId: koinViewModel() alone keeps one RecapViewModel for the
    // whole process, so a second recap would flash the first one's cards
    // until load() resets it.
    viewModel: RecapViewModel = koinViewModel(key = arcId),
) {
    // Load when the recap opens and again if the arc id changes. Each arc id
    // has its own view model (keyed above), so this reads that arc's data.
    LaunchedEffect(arcId) { viewModel.load(arcId) }
    BackHandler(onBack = onBack)

    val state by viewModel.state.collectAsState()
    RecapScreen(state = state, onRunAgain = onRunAgain, onStartNew = onStartNew, onClose = onBack, modifier = modifier)
}

@Composable
fun RecapScreen(
    state: RecapUiState,
    onRunAgain: () -> Unit,
    onStartNew: () -> Unit,
    onClose: () -> Unit,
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
            val cards = state.cards
            val pagerState = rememberPagerState(pageCount = { cards.size })
            val scope = rememberCoroutineScope()
            // The bar and × take the colors of the card being shown.
            val current = pageColors(cards[pagerState.currentPage])
            // The status bar icons follow the card: light icons on a dark
            // background (card 01 in light theme), dark icons on a light one.
            val view = LocalView.current
            val darkIcons = current.content.luminance() < 0.5f
            if (!view.isInEditMode) {
                DisposableEffect(darkIcons) {
                    val controller = WindowCompat.getInsetsController((view.context as Activity).window, view)
                    val before = controller.isAppearanceLightStatusBars
                    controller.isAppearanceLightStatusBars = darkIcons
                    // Leaving the recap (or switching cards) puts back what was there.
                    onDispose { controller.isAppearanceLightStatusBars = before }
                }
            }
            Box(modifier.fillMaxSize()) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    val colors = pageColors(cards[page])
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            // Tap the left third for the previous card, anywhere
                            // else for the next. Swipes are the pager's; taps on
                            // buttons inside a card are the button's.
                            .pointerInput(page, cards.size) {
                                detectTapGestures { offset ->
                                    tapTarget(page, cards.size, offset.x, size.width.toFloat())?.let { target ->
                                        scope.launch { pagerState.animateScrollToPage(target) }
                                    }
                                }
                            }
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(top = BarTopPadding + CloseButtonSize),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides colors.content) {
                            RecapCardView(card = cards[page], onRunAgain = onRunAgain, onStartNew = onStartNew)
                        }
                    }
                }

                // Above the pager, so it stays still while cards slide.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 24.dp, end = 12.dp, top = BarTopPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StoryProgress(
                        count = cards.size,
                        current = pagerState.currentPage,
                        filled = current.barFilled,
                        upcoming = current.barUpcoming,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClose, modifier = Modifier.size(CloseButtonSize)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "Close recap",
                            tint = current.content,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

// One segment per card; this card and every earlier one filled (the designs).
@Composable
private fun StoryProgress(
    count: Int,
    current: Int,
    filled: Color,
    upcoming: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.semantics { contentDescription = "Card ${current + 1} of $count" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(if (index <= current) filled else upcoming),
            )
        }
    }
}

private data class PageColors(
    val background: Color,
    val content: Color,
    val barFilled: Color,
    val barUpcoming: Color,
)

// Card 01 is the one green card; every other card is frost (docs/design/recap).
@Composable
private fun pageColors(card: RecapCard): PageColors {
    val scheme = MaterialTheme.colorScheme
    return if (card is RecapCard.ShowedUp) {
        PageColors(
            background = scheme.primary,                          // evergreen
            content = scheme.onPrimary,                           // on-evergreen
            barFilled = scheme.onPrimary,
            barUpcoming = scheme.onPrimary.copy(alpha = 0.35f),
        )
    } else {
        PageColors(
            background = scheme.background,                       // frost
            content = scheme.onBackground,                        // ink
            barFilled = scheme.onBackground,
            barUpcoming = scheme.outlineVariant,                  // line
        )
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

    when (card) {
        is RecapCard.ShowedUp -> ShowedUpCard(card)
        is RecapCard.MadeItTo -> MadeItToCard(card)
        is RecapCard.Intention -> IntentionCard(card)
        is RecapCard.LongestStreak -> LongestStreakCard(card)
        is RecapCard.ToughestWeek -> ToughestWeekCard(card)
        else -> Column(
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
}

// Which card a tap goes to: the left third goes back, anywhere else forward;
// null past either end. Kept out of the gesture code so it can be unit-tested.
internal fun tapTarget(page: Int, pageCount: Int, tapX: Float, width: Float): Int? {
    val target = if (tapX < width / 3f) page - 1 else page + 1
    return target.takeIf { it in 0 until pageCount }
}

// The bar row: its top padding plus the close button's height is also how
// far each card's content starts below the status bar.
private val BarTopPadding = 16.dp
private val CloseButtonSize = 44.dp

// Card 01 (green) is the page a static preview shows; switch the preview to
// interactive mode to swipe to the two frost cards and see the bar follow.
@PreviewLightDark
@Composable
private fun RecapScreenPreview() {
    StreakTheme {
        RecapScreen(
            state = RecapUiState.Loaded(
                listOf(
                    RecapCard.ShowedUp(
                        arcName = "Winter Arc",
                        dateRange = "1 Dec – 28 Feb",
                        plannedDays = 90,
                        completeDays = 72,
                        countedDays = 84,
                        hadRestDays = true,
                    ),
                    RecapCard.Intention(
                        writtenOn = "1 December",
                        text = "I want to finish this winter stronger than I started it.",
                        daysLater = "Ninety days later",
                    ),
                    RecapCard.ToughestWeek(
                        dateRange = "22–28 Dec",
                        completeDays = 3,
                        countedDays = 6,
                        week = listOf(
                            DayState.COMPLETE, DayState.MISSED, DayState.PARTIAL, DayState.REST,
                            DayState.COMPLETE, DayState.MISSED, DayState.COMPLETE,
                        ),
                        restNote = "Thursday was a rest day, so the week counts six days, not seven.",
                        weekDescription = "Monday complete, Tuesday missed, Wednesday partly done, Thursday rest, " +
                            "Friday complete, Saturday missed, Sunday complete.",
                    ),
                ),
            ),
            onRunAgain = {},
            onStartNew = {},
            onClose = {},
        )
    }
}