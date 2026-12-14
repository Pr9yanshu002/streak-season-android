package dev.priyanshu.arc.ui.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.ui.components.DayDisc
import dev.priyanshu.arc.ui.components.ProgressPie
import dev.priyanshu.arc.ui.components.StreakCard
import dev.priyanshu.arc.ui.nav.AppRoute
import dev.priyanshu.arc.ui.theme.Space
import dev.priyanshu.arc.ui.theme.StreakTheme
import java.time.DayOfWeek
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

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
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // On a short screen a smaller number leaves room for the grid.
        val heroSize = if (maxHeight < 640.dp) 96.dp else 168.dp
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
                HeroNumber(card.dayReached, size = heroSize)
            }

            // Takes the free space, so the texts below it always keep theirs.
            DaysGrid(
                days = card.days,
                description = card.daysDescription,
                modifier = Modifier.weight(1f).padding(top = Space.s4),
            )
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
}

@Composable
internal fun IntentionCard(card: RecapCard.Intention){
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // Over 140 characters the quote steps down a size, so it still fits one screen.
    val quoteSize = if (card.text.length > 140) 24.sp else 32.sp
    Column(
        Modifier.fillMaxSize().padding(start = Space.s6 + Space.s2, end = Space.s6 + Space.s2, bottom = Space.s10 * 2),
        verticalArrangement = Arrangement.spacedBy(Space.s6, Alignment.CenterVertically)
    ){
        Text("On ${card.writtenOn}, you wrote", style = MaterialTheme.typography.labelLarge, color = muted)
        Text(card.text, style = StreakTheme.type.voice.copy(fontSize = quoteSize, lineHeight = quoteSize * 1.3f))
        Box(
            Modifier
                .size(width = 40.dp, height = 2.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary),
        )
        Text("${card.daysLater}, here's what happened.", style = MaterialTheme.typography.bodyLarge, color = muted)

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
// STATUS.md backlog item on a type token for it.
//
// Sized in dp, not sp, so it doesn't grow with the phone's font size: it's
// already huge, and a bigger one would push a three-digit number off the card.
@Composable
private fun HeroNumber(value: Int, size: Dp = 168.dp) {
    val density = LocalDensity.current
    Text(
        "$value",
        style = MaterialTheme.typography.displayMedium.copy(
            fontSize = with(density) { size.toSp() },
            lineHeight = with(density) { (size * 0.9f).toSp() },
            letterSpacing = (-0.045).em,
        ),
        maxLines = 1,
        softWrap = false,
        // The design nudges it 6 px left so the digit's edge lines up with the text above.
        modifier = Modifier
            .padding(top = Space.s2)
            .offset(x = (-6).dp),
    )
}

// Every planned day, ten to a row (design 09), or more when a long arc needs
// it to fit. Days never reached are drawn as empty wells, the same as a future
// day. One TalkBack item for the grid. [modifier] gives it the space it may
// use; it sits at the bottom of that space. If no layout fits, nothing is
// drawn: a cut-off grid could hide the day that ended the arc.
@Composable
private fun DaysGrid(days: List<DayState?>, description: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        // StreakCard pads its content by s4 on every side.
        val padding = Space.s4 * 2
        val layout = daysGridLayout(days.size, width = maxWidth - padding, height = maxHeight - padding)
            ?: return@BoxWithConstraints
        StreakCard(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = description },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(layout.rowGap)) {
                days.chunked(layout.columns).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(layout.columns) { i ->
                            // Always a full row of slots, so a short last row stays in the same columns.
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                if (i < row.size) {
                                    DayDisc(state = row[i] ?: DayState.FUTURE, isToday = false, size = layout.discSize)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Discs in a fixed number of columns, for card 03's streak strip. One TalkBack
// item. Unlike DaysGrid it doesn't shrink to fit, so a long run can overflow.
@Composable
private fun DiscGrid(states: List<DayState?>, columns: Int, discSize: Dp, description: String) {
    StreakCard(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            states.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(columns) { i ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (i < row.size) DayDisc(state = row[i] ?: DayState.FUTURE, isToday = false, size = discSize)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LongestStreakCard(card: RecapCard.LongestStreak){
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize().padding(start = Space.s6, end = Space.s6, top = Space.s10 + Space.s2, bottom = Space.s10 + Space.s4)) {
        Text("Your longest streak", style = MaterialTheme.typography.labelLarge, color = muted)
        Row(
            Modifier.padding(top = Space.s4)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Space.s2 + Space.s1),
        ){
            Text("${card.days}", style = MaterialTheme.typography.displayMedium.copy(fontSize = 120.sp, lineHeight = 108.sp, letterSpacing = (-0.045).em),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.alignByBaseline(),)
            Text(
                if (card.days==1) "day" else "days",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Text(
            card.dateRange,
            style = MaterialTheme.typography.bodyLarge, color = muted, modifier = Modifier.padding(top = Space.s2)
        )
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(Space.s4)){
            DiscGrid(states = card.strip.map{it.state},columns = 9, discSize = 26.dp, description = card.stripDescription)
            card.restNote?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            StateLegend()
        }
    }
}

@Composable
fun ToughestWeekCard(card: RecapCard.ToughestWeek){
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = Space.s6, end = Space.s6, top = Space.s10 + Space.s2, bottom = Space.s10 + Space.s4),
    ){
        Text("Your toughest week", style = MaterialTheme.typography.labelLarge, color = muted)
        Text(card.dateRange, style = MaterialTheme.typography.displayMedium, modifier = Modifier.padding(top = Space.s4))
        Text(
            "${card.completeDays} of ${plural(card.countedDays, "day")}",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = Space.s4),
        )
        card.restNote?.let {Text(it, style = MaterialTheme.typography.bodyLarge, color = muted, modifier = Modifier.padding(top = Space.s2))}
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(Space.s6)) {
            WeekRow(week = card.week, description = card.weekDescription)
            StateLegend()
        }
    }
}

@Composable
private fun WeekRow(week:List<DayState?>, description: String){
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    StreakCard(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = Space.s1)
        ) {
            week.forEachIndexed { index, state ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ){
                    DayDisc(state = state?: DayState.OUT_OF_RANGE, isToday = false,size = 36.dp)
                    Text(
                        DayOfWeek.of(index + 1).getDisplayName(DateTextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun StateLegend(){
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val items = listOf(
        DayState.COMPLETE to "Complete",
        DayState.PARTIAL to "Partly done",
        DayState.MISSED to "Missed",
        DayState.REST to "Rest",
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
        verticalArrangement = Arrangement.spacedBy(Space.s2),
    ) {
        items.forEach { (state, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayDisc(state = state, isToday = false, size = 14.dp)
                Text(label, style = MaterialTheme.typography.bodySmall, color = muted)
            }
        }
    }
}

internal data class DaysGridLayout(val columns: Int, val discSize: Dp, val rowGap: Dp)

// The design's grid is ten columns of 22 dp discs, 10 dp between rows. When
// that's too tall for [height], use more columns and smaller discs: the first
// column count that fits wins. Null if none does.
internal fun daysGridLayout(dayCount: Int, width: Dp, height: Dp): DaysGridLayout? {
    for (columns in listOf(10, 15, 20, 25, 30)) {
        // A disc takes at most 4/5 of its column, so neighbours don't touch.
        val discSize = minOf(22.dp, width / columns * 0.8f)
        val rowGap = discSize * (10f / 22f)
        val rows = (dayCount + columns - 1) / columns // rounded up
        val gridHeight = discSize * rows + rowGap * (rows - 1)
        if (gridHeight <= height) return DaysGridLayout(columns, discSize, rowGap)
    }
    return null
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

private val previewLongDays: List<DayState?> = List(104) { DayState.COMPLETE } + DayState.MISSED + List(15) { null }

// A 120-day arc: three digits, and a grid too long for ten columns.
@PreviewLightDark
@Composable
private fun MadeItToCardLongArcPreview() {
    StreakTheme {
        RecapScreen(
            RecapUiState.Loaded(
                listOf(
                    previewMadeItTo.copy(
                        dateRange = "6 Jan – 5 May", plannedDays = 120,
                        dayReached = 105, completeDays = 104, countedDays = 105, failureDate = "20 April",
                        days = previewLongDays, daysDescription = daysDescription(previewLongDays),
                    ),
                ),
            ),
            onRunAgain = {},
            onStartNew = {},
            onClose = {},
        )
    }
}

// One frost card on its own, inside the recap frame.
@Composable
private fun CardPreview(card: RecapCard) {
    StreakTheme {
        RecapScreen(RecapUiState.Loaded(listOf(card)), onRunAgain = {}, onStartNew = {}, onClose = {})
    }
}

@PreviewLightDark
@Composable
private fun IntentionCardPreview() {
    CardPreview(
        RecapCard.Intention(
            writtenOn = "1 December",
            text = "I want to finish this winter stronger than I started it.",
            daysLater = "Ninety days later",
        ),
    )
}

// 23 run days from 14 January, so index 8 is the rest day on 22 January.
private val previewStrip: List<StripDay> =
    listOf(StripDay(DayState.MISSED, inRun = false)) +
        List(23) { StripDay(if (it == 8) DayState.REST else DayState.COMPLETE, inRun = true) } +
        StripDay(DayState.PARTIAL, inRun = false)

@PreviewLightDark
@Composable
private fun LongestStreakCardPreview() {
    CardPreview(
        RecapCard.LongestStreak(
            days = 23,
            dateRange = "14 January – 5 February",
            restNote = "A rest day on 22 January kept it going.",
            strip = previewStrip,
            stripDescription = "From 13 January to 6 February: a missed day, then 23 days in a row, " +
                "1 rest day among them, then a partly done day.",
        ),
    )
}

@PreviewLightDark
@Composable
private fun ToughestWeekCardPreview() {
    CardPreview(
        RecapCard.ToughestWeek(
            dateRange = "22–28 Dec",
            completeDays = 3,
            countedDays = 6,
            week = listOf(
                DayState.COMPLETE, DayState.MISSED, DayState.COMPLETE, DayState.REST,
                DayState.MISSED, DayState.COMPLETE, DayState.PARTIAL,
            ),
            restNote = "Thursday was a rest day, so the week counts six days, not seven.",
            weekDescription = "Monday complete, Tuesday missed, Wednesday complete, Thursday rest, " +
                "Friday missed, Saturday complete, Sunday partly done.",
        ),
    )
}
