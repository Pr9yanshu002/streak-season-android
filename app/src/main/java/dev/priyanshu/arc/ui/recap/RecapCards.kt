package dev.priyanshu.arc.ui.recap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.ui.components.DayDisc
import dev.priyanshu.arc.ui.components.ProgressPie
import dev.priyanshu.arc.ui.components.StreakCard
import dev.priyanshu.arc.ui.theme.Space
import dev.priyanshu.arc.ui.theme.StreakTheme

// The recap's cards (docs/design/recap). Each draws only its content: the
// frame in RecapScreen gives it the background, the default text color
// (LocalContentColor) and the space below the progress bar.

// 01: a completed arc's title card.
@Composable
internal fun ShowedUpCard(card: RecapCard.ShowedUp){
    Column(
        modifier = Modifier.fillMaxSize().padding(start = Space.s6,end = Space.s6, top = Space.s6 + Space.s2, bottom = Space.s10 + Space.s4)
    ){
        CardHeader(title = card.arcName, subtitle = "${card.dateRange} · ${plural(card.plannedDays, "day")}")
        // Decorative: a quarter, a half, three quarters, the whole season.
        Row(
            modifier = Modifier.padding(top = Space.s10),
            horizontalArrangement = Arrangement.spacedBy(Space.s4),
        ) {
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                // A transparent track: the design draws only the wedge, no ring.
                ProgressPie(fraction = fraction, color = LocalContentColor.current, track = Color.Transparent, size = 40.dp)
            }
        }

        // Pushes the headline to the bottom of the card, as in the design.
        Spacer(Modifier.weight(1f))

        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text("You showed up", style = MaterialTheme.typography.headlineMedium)
            HeroNumber(card.completeDays)
            Text(
                "of ${plural(card.countedDays, "day")}",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = Space.s2),
            )
        }
        if (card.hadRestDays) {
            Text(
                "Rest days aren't counted. They're not misses.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = Space.s4),
            )
        }

    }
}

// 09: a failed (strict) arc's title card, in place of 01.
@Composable
internal fun MadeItToCard(card: RecapCard.MadeItTo) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = Space.s6, end = Space.s6, top = Space.s6 + Space.s2, bottom = Space.s10 + Space.s2),
    ) {
        CardHeader(
            title = card.arcName,
            subtitle = "${card.strictness} · ${card.dateRange} · ${plural(card.plannedDays, "day")}",
            subtitleColor = muted,
        )
        Column(
            Modifier
                .padding(top = Space.s10)
                .semantics(mergeDescendants = true) {},
        ) {
            Text("You made it to day", style = MaterialTheme.typography.headlineMedium)
            HeroNumber(card.dayReached)
        }

        Spacer(Modifier.weight(1f))

        DaysGrid(days = card.days, description = card.daysDescription)
        Text(
            "${card.completeDays} of ${plural(card.countedDays, "day")} complete.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = Space.s4),
        )
        Text(
            failureSentence(card),
            style = MaterialTheme.typography.bodyLarge,
            color = muted,
            modifier = Modifier.padding(top = Space.s4),
        )
    }
}

// R9 fails a strict arc on a missed or a partly done day, so the sentence
// names which one it was and never claims only a miss does it.
private fun failureSentence(card: RecapCard.MadeItTo): String {
    val what = if (card.failureWasMissed) "A missed day" else "A partly done day"
    return "$what on ${card.failureDate} ended it. In strict mode, a missed or partly done day does."
}

@Composable
private fun CardHeader (title: String, subtitle: String, subtitleColor: Color = LocalContentColor.current) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Space.s1)
    ){
        Text(title, style = MaterialTheme.typography.labelLarge)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subtitleColor)
    }
}

// The huge number on a title card (designs 01 and 09, 168 px). Bigger than
// any type token (ss-display is 56), so it's defined here for now; see the
// STATUS.md backlog item on display sizes.
@Composable
private fun HeroNumber(value: Int) {
    Text(
        "$value",
        style = MaterialTheme.typography.displayMedium.copy(
            fontSize = 168.sp,
            lineHeight = 152.sp,
            letterSpacing = (-0.045).em,
        ),
        // The design nudges it 6 px left so the digit's edge lines up with the text above.
        modifier = Modifier
            .padding(top = Space.s2)
            .offset(x = (-6).dp),
    )
}

// Every planned day, ten to a row (design 09). Days never reached are drawn
// as empty wells, the same as a future day. One TalkBack item for the grid.
@Composable
private fun DaysGrid(days: List<DayState?>, description: String) {
    StreakCard(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            days.chunked(10).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(10) { i ->
                        // Always ten slots, so a short last row stays in the same columns.
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (i < row.size) {
                                DayDisc(state = row[i] ?: DayState.FUTURE, isToday = false, size = 22.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- Previews ----------

private val previewShowedUp = RecapCard.ShowedUp(
    arcName = "Winter Arc", dateRange = "1 Dec – 28 Feb", plannedDays = 90,
    completeDays = 72, countedDays = 84, hadRestDays = true,
)

private val previewDays: List<DayState?> = List(18) { DayState.COMPLETE } + DayState.MISSED + List(11) { null }

private val previewMadeItTo = RecapCard.MadeItTo(
    arcName = "Morning Run", strictness = "Strict", dateRange = "6 Jan – 4 Feb", plannedDays = 30,
    dayReached = 19, completeDays = 18, countedDays = 19, failureDate = "24 January", failureWasMissed = true,
    days = previewDays, daysDescription = daysDescription(previewDays),
)

@PreviewLightDark
@Composable
private fun ShowedUpCardPreview() {
    StreakTheme {
        RecapScreen(
            RecapUiState.Loaded(listOf(previewShowedUp)),
            onRunAgain = {},
            onStartNew = {},
            onClose = {})
    }
}

@PreviewLightDark
@Composable
private fun MadeItToCardPreview() {
    StreakTheme {
        RecapScreen(RecapUiState.Loaded(listOf(previewMadeItTo)), onRunAgain = {}, onStartNew = {}, onClose = {})
    }
}