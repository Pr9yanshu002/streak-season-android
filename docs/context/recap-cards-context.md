# Context snapshot: recap cards (task 21, piece 6)

Taken 2026-12-09 on branch `task-21-recap-redesign`, commit `5e2539e`.
A snapshot for reading, not a spec. Code only, as asked: no rules or design
tables. Files are copied verbatim from disk at that commit.

Contents:
1. Theme: everything in `ui/theme/`
2. Components a recap card might reuse
3. `formatAmount`'s signature
4. Drawables and fonts
5. How TodayScreen draws its big numbers and the intention
6. Odd things

## 1. Theme: everything in `ui/theme/`

There is no `Dimens` file: spacing is `object Space` in `Shape.kt`. The
user's-own-words style is `StreakTheme.type.voice` (`Type.kt`).

### `app/src/main/java/dev/priyanshu/arc/ui/theme/Color.kt`

```kotlin
package dev.priyanshu.arc.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Streak Season colour tokens, copied exactly from contract/design/tokens.json.
// One constant per theme. Light is listed first and is the fallback.

// frost — page background
val FrostLight = Color(0xFFF3F5F0)
val FrostDark = Color(0xFF0F1612)

// surface — cards and sheets on frost
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceDark = Color(0xFF17201B)

// sunken — wells below the surface: inputs, stepper tracks, future days
val SunkenLight = Color(0xFFE7ECE4)
val SunkenDark = Color(0xFF1F2A24)

// line — decorative hairlines
val LineLight = Color(0xFFCBD3C6)
val LineDark = Color(0xFF34433A)

// line-strong — meaningful borders (unchecked box, input edge, missed ring)
val LineStrongLight = Color(0xFF7A877E)
val LineStrongDark = Color(0xFF6E7E74)

// ink — primary text
val InkLight = Color(0xFF13201A)
val InkDark = Color(0xFFE6EDE7)

// ink-muted — secondary text
val InkMutedLight = Color(0xFF526158)
val InkMutedDark = Color(0xFF9DAAA1)

// evergreen — the brand: primary actions, done things
val EvergreenLight = Color(0xFF1E5B3F)
val EvergreenDark = Color(0xFF74C597)

// evergreen-soft — tint behind evergreen text
val EvergreenSoftLight = Color(0xFFD8E9DE)
val EvergreenSoftDark = Color(0xFF1C3628)

// on-evergreen — text/icons on an evergreen fill (never plain white in dark)
val OnEvergreenLight = Color(0xFFFFFFFF)
val OnEvergreenDark = Color(0xFF0F1612)

// larch — accent: milestones, today marker, partial days
val LarchLight = Color(0xFF8F5C08)
val LarchDark = Color(0xFFE6AA4E)

// larch-soft — tint behind larch text
val LarchSoftLight = Color(0xFFF6E7C8)
val LarchSoftDark = Color(0xFF3B2C13)

// missed — a missed day or failed arc (not an error; always with a hollow ring)
val MissedLight = Color(0xFFA2482D)
val MissedDark = Color(0xFFE39176)

// rest — a sanctioned pause (not a failure; always with the small-dot mark)
val RestLight = Color(0xFF3F6683)
val RestDark = Color(0xFF93B7D0)

/**
 * Every Streak Season colour token, resolved for one theme.
 *
 * Material 3 has slots for most of these (see [StreakColorScheme]); the ones it
 * has no slot for — [missed], [rest], [sunken], [lineStrong], [larch],
 * [larchSoft] and the grounds we also want by name — live here and are reached
 * through [StreakTheme.colors]. [missed] and [rest] are deliberately *not*
 * mapped to Material's `error`.
 *
 * `focus-ring` in tokens.json is an alias of `evergreen`, so [focusRing] simply
 * holds the same value and follows the theme.
 */
@Immutable
data class StreakColors(
    val frost: Color,
    val surface: Color,
    val sunken: Color,
    val line: Color,
    val lineStrong: Color,
    val ink: Color,
    val inkMuted: Color,
    val evergreen: Color,
    val evergreenSoft: Color,
    val onEvergreen: Color,
    val larch: Color,
    val larchSoft: Color,
    val missed: Color,
    val rest: Color,
    val focusRing: Color,
)

val LightStreakColors = StreakColors(
    frost = FrostLight,
    surface = SurfaceLight,
    sunken = SunkenLight,
    line = LineLight,
    lineStrong = LineStrongLight,
    ink = InkLight,
    inkMuted = InkMutedLight,
    evergreen = EvergreenLight,
    evergreenSoft = EvergreenSoftLight,
    onEvergreen = OnEvergreenLight,
    larch = LarchLight,
    larchSoft = LarchSoftLight,
    missed = MissedLight,
    rest = RestLight,
    focusRing = EvergreenLight,
)

val DarkStreakColors = StreakColors(
    frost = FrostDark,
    surface = SurfaceDark,
    sunken = SunkenDark,
    line = LineDark,
    lineStrong = LineStrongDark,
    ink = InkDark,
    inkMuted = InkMutedDark,
    evergreen = EvergreenDark,
    evergreenSoft = EvergreenSoftDark,
    onEvergreen = OnEvergreenDark,
    larch = LarchDark,
    larchSoft = LarchSoftDark,
    missed = MissedDark,
    rest = RestDark,
    focusRing = EvergreenDark,
)
```

### `app/src/main/java/dev/priyanshu/arc/ui/theme/Type.kt`

```kotlin
package dev.priyanshu.arc.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.priyanshu.arc.R

// Bricolage Grotesque — the app's voice: every label, number, heading, button.
// Static weights (400 / 600 / 700) rather than the variable font, per
// docs/tasks/16, so there is no optical-size or weight axis at runtime.
val Bricolage = FontFamily(
    Font(R.font.bricolage_grotesque_regular, FontWeight.Normal),
    Font(R.font.bricolage_grotesque_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_grotesque_bold, FontWeight.Bold),
)

// Literata — only ever the italic 400, only ever for words the user wrote.
// Exposed only as StreakTheme.type.voice so no screen mistakes it for body text.
val Literata = FontFamily(
    Font(R.font.literata_italic, FontWeight.Normal, FontStyle.Italic),
)

// The six ss-* styles from tokens.json. All Bricolage.
// tokens.json asks weight 650 on ss-title; 600 (SemiBold) is the nearest static
// weight shipped — see the task report.
private val SsDisplay = TextStyle(
    fontFamily = Bricolage,
    fontWeight = FontWeight.Bold,        // 700
    fontSize = 56.sp,
    lineHeight = 56.sp,
    letterSpacing = (-0.02).em,
)
private val SsTitle = TextStyle(
    fontFamily = Bricolage,
    fontWeight = FontWeight.SemiBold,    // 650 → 600
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.01).em,
)
private val SsHeading = TextStyle(
    fontFamily = Bricolage,
    fontWeight = FontWeight.SemiBold,    // 600
    fontSize = 20.sp,
    lineHeight = 26.sp,
    letterSpacing = 0.em,
)
private val SsBody = TextStyle(
    fontFamily = Bricolage,
    fontWeight = FontWeight.Normal,      // 400
    fontSize = 16.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.em,
)
private val SsLabel = TextStyle(
    fontFamily = Bricolage,
    fontWeight = FontWeight.SemiBold,    // 600
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.02.em,
)
private val SsCaption = TextStyle(
    fontFamily = Bricolage,
    fontWeight = FontWeight.Normal,      // 400
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.em,
)

// The ss-* styles mapped onto Material slots. The six the brief lists are exact;
// every other slot falls back to the assigned member of its own Material role
// family (display* → ss-display, headline* → ss-title, title* → ss-heading,
// body* → ss-body, label* → ss-label) so no slot is ever left on Roboto. See
// the task report for the full table.
val Typography = Typography(
    // display family → ss-display
    displayLarge = SsDisplay,
    displayMedium = SsDisplay,   // ss-display (listed)
    displaySmall = SsDisplay,
    // headline family → ss-title
    headlineLarge = SsTitle,
    headlineMedium = SsTitle,    // ss-title (listed)
    headlineSmall = SsTitle,
    // title family → ss-heading
    titleLarge = SsHeading,      // ss-heading (listed)
    titleMedium = SsHeading,
    titleSmall = SsHeading,
    // body family → ss-body, except bodySmall which the brief pins to ss-caption
    bodyLarge = SsBody,          // ss-body (listed)
    bodyMedium = SsBody,
    bodySmall = SsCaption,       // ss-caption (listed)
    // label family → ss-label
    labelLarge = SsLabel,        // ss-label (listed)
    labelMedium = SsLabel,
    labelSmall = SsLabel,
)

/**
 * Streak Season type that Material's [Typography] has no slot for.
 *
 * [voice] is `ss-voice`: Literata italic, for words the user wrote — the day-1
 * intention, reflections, notes. Reached through [StreakTheme.type] so it can
 * never be mistaken for an ordinary text style.
 */
@Immutable
data class StreakType(
    val voice: TextStyle,
)

val StreakTypography = StreakType(
    voice = TextStyle(
        fontFamily = Literata,
        fontWeight = FontWeight.Normal,
        fontStyle = FontStyle.Italic,
        fontSize = 18.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.em,
    ),
)
```

### `app/src/main/java/dev/priyanshu/arc/ui/theme/Shape.kt`

```kotlin
package dev.priyanshu.arc.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// radius-sm (6) and radius-md (16) from tokens.json. radius-full (999 ≈
// CircleShape) is not a Material Shapes slot — use CircleShape directly for
// pills, day discs and stepper buttons.
val StreakShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
)

// Spacing scale from tokens.json. A plain object, not a CompositionLocal:
// spacing never changes with the theme.
object Space {
    val s1 = 4.dp
    val s2 = 8.dp
    val s4 = 16.dp
    val s6 = 24.dp
    val s10 = 40.dp
}
```

### `app/src/main/java/dev/priyanshu/arc/ui/theme/Theme.kt`

```kotlin
package dev.priyanshu.arc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

// Streak Season's own colours only — no dynamic (wallpaper-derived) colour.
// Tokens map onto Material 3 slots exactly as contract/design/README.md
// specifies. Slots left unset keep Material's default (see the task report).
private val LightColorScheme = lightColorScheme(
    primary = EvergreenLight,
    onPrimary = OnEvergreenLight,
    primaryContainer = EvergreenSoftLight,
    onPrimaryContainer = EvergreenLight,
    background = FrostLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = SunkenLight,
    onSurfaceVariant = InkMutedLight,
    outline = LineStrongLight,
    outlineVariant = LineLight,
    tertiary = LarchLight,
    tertiaryContainer = LarchSoftLight,
    onTertiaryContainer = LarchLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = EvergreenDark,
    onPrimary = OnEvergreenDark,
    primaryContainer = EvergreenSoftDark,
    onPrimaryContainer = EvergreenDark,
    background = FrostDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SunkenDark,
    onSurfaceVariant = InkMutedDark,
    outline = LineStrongDark,
    outlineVariant = LineDark,
    tertiary = LarchDark,
    tertiaryContainer = LarchSoftDark,
    onTertiaryContainer = LarchDark,
)

// Static, not dynamic: these change only when the theme flips, so there is no
// reason to track reads of them in every composable that uses a colour. Default
// to the light values — light is the fallback, per tokens.json.
val LocalStreakColors = staticCompositionLocalOf { LightStreakColors }
val LocalStreakType = staticCompositionLocalOf { StreakTypography }

/**
 * The Streak Season tokens that live outside Material's own objects, reached the
 * same way Material exposes `MaterialTheme.colorScheme`:
 *
 *   StreakTheme.colors.missed
 *   StreakTheme.type.voice
 */
object StreakTheme {
    val colors: StreakColors
        @Composable @ReadOnlyComposable
        get() = LocalStreakColors.current

    val type: StreakType
        @Composable @ReadOnlyComposable
        get() = LocalStreakType.current
}

@Composable
fun StreakTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val streakColors = if (darkTheme) DarkStreakColors else LightStreakColors

    CompositionLocalProvider(
        LocalStreakColors provides streakColors,
        LocalStreakType provides StreakTypography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = StreakShapes,
            content = content,
        )
    }
}
```

### `app/src/main/java/dev/priyanshu/arc/ui/theme/ThemePreview.kt`

```kotlin
package dev.priyanshu.arc.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// A by-eye check of the design system in Android Studio, without running the
// app. Every colour token with its name, and every text style with a sample.
// This file draws nothing the real screens use — it is only a reference card.

private data class Swatch(val name: String, val color: Color)

@Composable
private fun swatches(c: StreakColors): List<Swatch> = listOf(
    Swatch("frost", c.frost),
    Swatch("surface", c.surface),
    Swatch("sunken", c.sunken),
    Swatch("line", c.line),
    Swatch("line-strong", c.lineStrong),
    Swatch("ink", c.ink),
    Swatch("ink-muted", c.inkMuted),
    Swatch("evergreen", c.evergreen),
    Swatch("evergreen-soft", c.evergreenSoft),
    Swatch("on-evergreen", c.onEvergreen),
    Swatch("larch", c.larch),
    Swatch("larch-soft", c.larchSoft),
    Swatch("missed", c.missed),
    Swatch("rest", c.rest),
    Swatch("focus-ring", c.focusRing),
)

private data class Sample(val name: String, val sample: String, val style: TextStyle)

@Composable
private fun samples(): List<Sample> {
    val t = MaterialTheme.typography
    return listOf(
        Sample("ss-display · displayMedium", "Day 12", t.displayMedium),
        Sample("ss-title · headlineMedium", "Winter Arc", t.headlineMedium),
        Sample("ss-heading · titleLarge", "Your toughest week", t.titleLarge),
        Sample("ss-body · bodyLarge", "Three of four done. Reading is left.", t.bodyLarge),
        Sample("ss-label · labelLarge", "Required", t.labelLarge),
        Sample("ss-caption · bodySmall", "13–19 Jan · 3 of 6 days", t.bodySmall),
        Sample("ss-voice · StreakTheme.type.voice", "I want to finish this winter stronger than I started it.", StreakTheme.type.voice),
    )
}

@Composable
private fun DesignSystemSheet() {
    val colors = StreakTheme.colors
    Column(
        modifier = Modifier
            .background(colors.frost)
            .verticalScroll(rememberScrollState())
            .padding(Space.s6),
        verticalArrangement = Arrangement.spacedBy(Space.s6),
    ) {
        Text("Colour", style = MaterialTheme.typography.titleLarge, color = colors.ink)
        Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
            swatches(colors).forEach { swatch ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s4),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(swatch.color, RoundedCornerShape(6.dp))
                            .border(1.dp, colors.lineStrong, RoundedCornerShape(6.dp)),
                    )
                    Text(swatch.name, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                }
            }
        }

        Text("Type", style = MaterialTheme.typography.titleLarge, color = colors.ink)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Space.s4),
        ) {
            samples().forEach { s ->
                Column(verticalArrangement = Arrangement.spacedBy(Space.s1)) {
                    Text(s.name, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    Text(s.sample, style = s.style, color = colors.ink)
                }
            }
        }
    }
}

@Preview(name = "Design system — light", showBackground = true)
@Composable
private fun DesignSystemLightPreview() {
    StreakTheme(darkTheme = false) { DesignSystemSheet() }
}

@Preview(name = "Design system — dark", showBackground = true)
@Composable
private fun DesignSystemDarkPreview() {
    StreakTheme(darkTheme = true) { DesignSystemSheet() }
}
```

## 2. Components a recap card might reuse

`DayDisc.kt` in full. `StreakCard` is in `Primitives.kt`, `BonusChip` in
`Chips.kt`, `LargeButton` in `Forms.kt`; each file is given in full, since
they're short and share helpers (`PreviewFrame`, `StrokeIcon`, `StreakPill`,
`ReflectionField`). `ProgressPie.kt` is included too: design 01 draws
quarter, half, three-quarter and full pies.

### `app/src/main/java/dev/priyanshu/arc/ui/components/DayDisc.kt`

```kotlin
package dev.priyanshu.arc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.ui.theme.Space
import dev.priyanshu.arc.ui.theme.StreakTheme
import java.time.LocalDate
import java.util.Locale
import java.time.format.TextStyle as DateTextStyle

/**
 * One day as a disc (docs/design/today, `disc()`). The shape carries the
 * meaning, so it still reads in greyscale or for someone who can't tell the
 * colours apart:
 *
 * - complete: filled evergreen
 * - partial: bottom half larch, top half larch-soft
 * - missed: hollow ring
 * - rest: small dot in the centre of a sunken disc
 * - future / pending: plain sunken disc
 * - out of range: nothing (an empty slot the same size)
 *
 * [isToday] adds the larch ring on top of whichever of those applies.
 * Stateless: the caller passes the engine's DayState as is.
 *
 * [reversed] draws for an evergreen background (design 02's "Day N done"
 * card): the same shapes, all in on-evergreen, with the faint parts at 45%
 * as the design's `opacity: 0.45`. Today's mark becomes a ring around the
 * outside of the disc instead of inside it.
 */
@Composable
fun DayDisc(
    state: DayState,
    isToday: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    reversed: Boolean = false,
) {
    if (state == DayState.OUT_OF_RANGE) {
        Spacer(modifier.size(size))
        return
    }
    if (reversed) {
        ReversedDayDisc(state, isToday, modifier, size)
        return
    }
    val colors = StreakTheme.colors
    val evergreen = MaterialTheme.colorScheme.primary
    val larch = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        when (state) {
            DayState.COMPLETE -> drawCircle(color = evergreen, radius = radius)
            DayState.PARTIAL -> {
                drawCircle(color = colors.larchSoft, radius = radius)
                // Angles run clockwise from 3 o'clock, so 0..180 is the bottom half.
                drawArc(color = larch, startAngle = 0f, sweepAngle = 180f, useCenter = true)
            }
            DayState.MISSED -> {
                val ring = 1.5.dp.toPx()
                drawCircle(color = colors.missed, radius = radius - ring / 2f, style = Stroke(width = ring))
            }
            DayState.REST -> {
                drawCircle(color = colors.sunken, radius = radius)
                drawCircle(color = colors.rest, radius = radius * 0.42f)
            }
            DayState.FUTURE, DayState.PENDING -> drawCircle(color = colors.sunken, radius = radius)
            DayState.OUT_OF_RANGE -> Unit // returned early above
        }
        if (isToday) {
            val ring = 2.5.dp.toPx()
            drawCircle(color = larch, radius = radius - ring / 2f, style = Stroke(width = ring))
        }
    }
}

@Composable
private fun ReversedDayDisc(state: DayState, isToday: Boolean, modifier: Modifier, size: Dp) {
    val solid = MaterialTheme.colorScheme.onPrimary
    val faint = solid.copy(alpha = 0.45f)

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val ring = 1.5.dp.toPx()
        when (state) {
            DayState.COMPLETE -> drawCircle(color = solid, radius = radius)
            DayState.PARTIAL -> {
                drawCircle(color = faint, radius = radius)
                drawArc(color = solid, startAngle = 0f, sweepAngle = 180f, useCenter = true)
            }
            DayState.MISSED -> drawCircle(color = solid, radius = radius - ring / 2f, style = Stroke(width = ring))
            DayState.REST -> {
                drawCircle(color = faint, radius = radius)
                drawCircle(color = solid, radius = radius * 0.42f)
            }
            DayState.FUTURE, DayState.PENDING ->
                drawCircle(color = faint, radius = radius - ring / 2f, style = Stroke(width = ring))
            DayState.OUT_OF_RANGE -> Unit // handled by DayDisc
        }
        if (isToday) {
            // Design: a 3 dp gap in the card colour, then a 2 dp on-evergreen
            // ring, both outside the disc. Canvas doesn't clip, so it can draw
            // past its own bounds.
            val todayRing = 2.dp.toPx()
            drawCircle(
                color = solid,
                radius = radius + 3.dp.toPx() + todayRing / 2f,
                style = Stroke(width = todayRing),
            )
        }
    }
}

// One slot in the week strip. state is the engine's DayState for that date,
// OUT_OF_RANGE for a date outside the arc (drawn as an empty slot).
data class WeekStripDay(
    val date: LocalDate,
    val state: DayState,
    val isToday: Boolean,
)

/**
 * Monday–Sunday row of [DayDisc]s with day letters (design 01). Today's letter
 * is bold larch. Each column is one TalkBack item, read as e.g.
 * "Monday, complete" — the disc and letter are not read separately.
 *
 * [reversed] is design 02's version for the evergreen "Day N done" card: no
 * card of its own, 28 dp discs drawn in on-evergreen, letters in on-evergreen
 * (today bold, the rest at 85%).
 */
@Composable
fun WeekStrip(days: List<WeekStripDay>, modifier: Modifier = Modifier, reversed: Boolean = false) {
    if (reversed) {
        WeekStripRow(days, reversed = true, modifier = modifier.fillMaxWidth())
        return
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, StreakTheme.colors.line),
    ) {
        WeekStripRow(
            days,
            reversed = false,
            modifier = Modifier.padding(vertical = Space.s4, horizontal = Space.s2),
        )
    }
}

@Composable
private fun WeekStripRow(days: List<WeekStripDay>, reversed: Boolean, modifier: Modifier) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Row(modifier = modifier) {
        days.forEach { day ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics { contentDescription = dayDiscDescription(day) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.s2),
            ) {
                DayDisc(
                    state = day.state,
                    isToday = day.isToday,
                    size = if (reversed) 28.dp else 30.dp,
                    reversed = reversed,
                )
                Text(
                    text = day.date.dayOfWeek.getDisplayName(DateTextStyle.NARROW, Locale.getDefault()),
                    style = if (day.isToday) {
                        MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    color = when {
                        reversed && day.isToday -> onPrimary
                        reversed -> onPrimary.copy(alpha = 0.85f)
                        day.isToday -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

// "Monday, complete" / "Wednesday, today, in progress". Pure, so it's unit
// tested without Compose.
fun dayDiscDescription(day: WeekStripDay): String {
    val dayName = day.date.dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale.getDefault())
    val stateText = when (day.state) {
        DayState.COMPLETE -> "complete"
        DayState.PARTIAL -> "partial"
        DayState.MISSED -> "missed"
        DayState.REST -> "rest day"
        DayState.PENDING -> "in progress"
        DayState.FUTURE -> "still to come"
        DayState.OUT_OF_RANGE -> "not part of this arc"
    }
    return if (day.isToday) "$dayName, today, $stateText" else "$dayName, $stateText"
}

@PreviewLightDark
@Composable
private fun DayDiscPreview() {
    PreviewFrame {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
            DayDisc(DayState.COMPLETE, isToday = false)
            DayDisc(DayState.PARTIAL, isToday = false)
            DayDisc(DayState.MISSED, isToday = false)
            DayDisc(DayState.REST, isToday = false)
            DayDisc(DayState.FUTURE, isToday = false)
            DayDisc(DayState.PENDING, isToday = true)
            DayDisc(DayState.REST, isToday = true)
            DayDisc(DayState.COMPLETE, isToday = true)
        }
    }
}

// Design 01's week: Mon, Tue complete, Wed today in progress, Thu–Sun to come.
@PreviewLightDark
@Composable
private fun WeekStripPreview() {
    val monday = LocalDate.of(2026, 1, 19)
    val states = listOf(
        DayState.COMPLETE, DayState.COMPLETE, DayState.PENDING,
        DayState.FUTURE, DayState.FUTURE, DayState.FUTURE, DayState.FUTURE,
    )
    PreviewFrame {
        WeekStrip(
            days = states.mapIndexed { i, state ->
                WeekStripDay(date = monday.plusDays(i.toLong()), state = state, isToday = i == 2)
            },
        )
    }
}

// Every shape in one week, with the arc starting mid-week so the first slots
// are empty.
@PreviewLightDark
@Composable
private fun WeekStripMixedPreview() {
    val monday = LocalDate.of(2026, 1, 19)
    val states = listOf(
        DayState.OUT_OF_RANGE, DayState.COMPLETE, DayState.PARTIAL,
        DayState.MISSED, DayState.REST, DayState.PENDING, DayState.FUTURE,
    )
    PreviewFrame {
        WeekStrip(
            days = states.mapIndexed { i, state ->
                WeekStripDay(date = monday.plusDays(i.toLong()), state = state, isToday = i == 5)
            },
        )
    }
}

// Design 02: the reversed strip on the evergreen "Day N done" card. Mon, Tue
// and today complete; the rest of the week still to come. The second row shows
// every other shape reversed, for reference.
@PreviewLightDark
@Composable
private fun WeekStripReversedPreview() {
    val monday = LocalDate.of(2026, 1, 19)
    val design02 = listOf(
        DayState.COMPLETE, DayState.COMPLETE, DayState.COMPLETE,
        DayState.FUTURE, DayState.FUTURE, DayState.FUTURE, DayState.FUTURE,
    )
    val mixed = listOf(
        DayState.OUT_OF_RANGE, DayState.PARTIAL, DayState.MISSED,
        DayState.REST, DayState.COMPLETE, DayState.FUTURE, DayState.FUTURE,
    )
    PreviewFrame {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primary) {
            Column(
                modifier = Modifier.padding(Space.s4 + Space.s1),
                verticalArrangement = Arrangement.spacedBy(Space.s4),
            ) {
                WeekStrip(
                    days = design02.mapIndexed { i, state ->
                        WeekStripDay(date = monday.plusDays(i.toLong()), state = state, isToday = i == 2)
                    },
                    reversed = true,
                )
                WeekStrip(
                    days = mixed.mapIndexed { i, state ->
                        WeekStripDay(date = monday.plusDays(i.toLong()), state = state, isToday = i == 4)
                    },
                    reversed = true,
                )
            }
        }
    }
}
```

### `app/src/main/java/dev/priyanshu/arc/ui/components/Primitives.kt`

```kotlin
package dev.priyanshu.arc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.priyanshu.arc.ui.theme.Space
import dev.priyanshu.arc.ui.theme.StreakTheme
import java.text.NumberFormat

// Small building blocks shared by the Today components (docs/tasks/18). Not
// public API: each is internal to ui/components.

// Every round button in the designs is 44 dp — the minimum touch target.
internal val TouchTarget = 44.dp

// The design's three icons (tick, plus, minus) are single stroked paths on a
// 24-unit grid. Drawn here rather than pulling in an icon library — the
// constraints say no new dependencies.
internal enum class StrokeGlyph { TICK, PLUS, MINUS }

@Composable
internal fun StrokeIcon(glyph: StrokeGlyph, color: Color, size: Dp, strokeWidth: Float) {
    Canvas(modifier = Modifier.size(size)) {
        // One design unit in pixels: the SVGs are drawn on a 24 x 24 grid.
        val u = this.size.width / 24f
        val path = Path().apply {
            when (glyph) {
                // M5 12.5 l4.5 4.5 L19 7.5
                StrokeGlyph.TICK -> {
                    moveTo(5f * u, 12.5f * u)
                    lineTo(9.5f * u, 17f * u)
                    lineTo(19f * u, 7.5f * u)
                }
                // M6 12 h12, plus M12 6 v12 for the plus sign
                StrokeGlyph.PLUS, StrokeGlyph.MINUS -> {
                    moveTo(6f * u, 12f * u)
                    lineTo(18f * u, 12f * u)
                    if (glyph == StrokeGlyph.PLUS) {
                        moveTo(12f * u, 6f * u)
                        lineTo(12f * u, 18f * u)
                    }
                }
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeWidth * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

// The 44 dp round button used by the steppers: filled evergreen for "add",
// outlined for "remove" (designs 01–03).
@Composable
internal fun RoundIconButton(
    glyph: StrokeGlyph,
    filled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (filled) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (filled) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .size(TouchTarget)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Box(contentAlignment = Alignment.Center) {
            StrokeIcon(
                glyph = glyph,
                color = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                size = 18.dp,
                strokeWidth = 2.2f,
            )
        }
    }
}

// The card shell every commitment row and the rest card share: 16 dp corners
// (shapes.medium), surface fill, 1 dp hairline.
@Composable
internal fun StreakCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = BorderStroke(1.dp, StreakTheme.colors.line),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = color,
        border = border,
    ) {
        Column(modifier = Modifier.padding(Space.s4), content = content)
    }
}

// "2,100", "72.5" — grouped, at most two decimals, no trailing ".0". Display
// only; never parsed back.
fun formatAmount(value: Double): String =
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(value)

// What a number field shows for a stored value: "72.5", "70" — no grouping, so
// it parses straight back with toDoubleOrNull().
fun formatInputAmount(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

// Wraps a preview in the theme on the page background, so light and dark
// previews show the real ground colour instead of the preview's default white.
@Composable
internal fun PreviewFrame(content: @Composable ColumnScope.() -> Unit) {
    StreakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(Space.s6), content = content)
        }
    }
}
```

### `app/src/main/java/dev/priyanshu/arc/ui/components/Chips.kt`

```kotlin
package dev.priyanshu.arc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.priyanshu.arc.ui.theme.Space
import dev.priyanshu.arc.ui.theme.StreakTheme

/**
 * "N-day streak" (design 01 header). Evergreen on evergreen-soft. The caller
 * decides whether to show it at all (task 18 hides it at 0); this only draws.
 */
@Composable
fun StreakPill(days: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        Text(
            text = "$days-day streak",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = Space.s2 + Space.s1, vertical = Space.s1),
        )
    }
}

/**
 * "Bonus" — marks a commitment that isn't required (is_required = 0). Larch on
 * larch-soft (design 01, Reading and Weight).
 */
@Composable
fun BonusChip(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = StreakTheme.colors.larchSoft,
        contentColor = MaterialTheme.colorScheme.tertiary,
    ) {
        Text(
            text = "Bonus",
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = MaterialTheme.typography.labelLarge.letterSpacing,
            ),
            modifier = Modifier.padding(horizontal = Space.s2, vertical = 2.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun ChipsPreview() {
    PreviewFrame {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
            StreakPill(days = 7)
            BonusChip()
        }
    }
}
```

### `app/src/main/java/dev/priyanshu/arc/ui/components/Forms.kt`

```kotlin
package dev.priyanshu.arc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.priyanshu.arc.ui.theme.Space
import dev.priyanshu.arc.ui.theme.StreakTheme

/**
 * The milestone reflection box (designs 04/05): "<label> · optional", a
 * three-line field in the user's-own-words voice (Literata italic) on sunken,
 * and a helper line. The text is held by the caller.
 */
@Composable
fun ReflectionField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    helper: String,
    modifier: Modifier = Modifier,
    placeholder: String = "How is it going?",
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val voice = StreakTheme.type.voice
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s2)) {
        Text(
            buildAnnotatedString {
                append(label)
                withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = muted)) { append(" · optional") }
            },
            style = MaterialTheme.typography.labelLarge,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            minLines = 3,
            textStyle = voice.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .background(StreakTheme.colors.sunken, MaterialTheme.shapes.small)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                        .padding(Space.s4),
                ) {
                    if (value.isEmpty()) Text(placeholder, style = voice, color = muted)
                    innerTextField()
                }
            },
        )
        Text(helper, style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

/**
 * The full-width 56 dp pill button the designs use for a screen's main
 * actions (Continue, Start an arc, See your recap). [filled] = evergreen;
 * otherwise outlined with a line-strong edge.
 */
@Composable
fun LargeButton(text: String, onClick: () -> Unit, filled: Boolean, modifier: Modifier = Modifier) {
    val buttonModifier = modifier.fillMaxWidth().height(56.dp)
    val textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
    if (filled) {
        Button(onClick = onClick, shape = CircleShape, modifier = buttonModifier) {
            Text(text, style = textStyle)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = CircleShape,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = buttonModifier,
        ) {
            Text(text, style = textStyle)
        }
    }
}

@PreviewLightDark
@Composable
private fun FormsPreview() {
    var text by remember { mutableStateOf("") }
    PreviewFrame {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            ReflectionField(
                value = text,
                onValueChange = { text = it },
                label = "A line for later",
                helper = "You'll see it again in your recap.",
            )
            ReflectionField(
                value = "Slow week, but I kept going.",
                onValueChange = {},
                label = "A line for later",
                helper = "You'll see it again in your recap.",
            )
            LargeButton(text = "Continue", onClick = {}, filled = true)
            LargeButton(text = "Start something new", onClick = {}, filled = false)
        }
    }
}
```

### `app/src/main/java/dev/priyanshu/arc/ui/components/ProgressPie.kt`

```kotlin
package dev.priyanshu.arc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.priyanshu.arc.ui.theme.Space
import dev.priyanshu.arc.ui.theme.StreakTheme

/**
 * A pie filled clockwise from 12 o'clock to [fraction] (0..1). Two looks from
 * the designs:
 *
 * - [track] given (designs 04/05, milestones): a solid [track] disc with the
 *   [color] wedge on top — larch on larch-soft.
 * - [track] null (design 07, the no-arc row): an outline ring in [color] with
 *   the wedge inside it — evergreen, and a full disc at 1.
 *
 * Decorative: it carries no content description. The text beside it says the
 * same thing.
 */
@Composable
fun ProgressPie(
    fraction: Float,
    color: Color,
    track: Color?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        if (track != null) {
            drawCircle(color = track, radius = radius)
        } else {
            // The design's ring: 2 units wide on a 36-unit icon.
            val ring = this.size.minDimension * 2f / 36f
            drawCircle(color = color, radius = radius - ring / 2f, style = Stroke(width = ring))
        }
        val sweep = 360f * fraction.coerceIn(0f, 1f)
        if (sweep > 0f) {
            drawArc(color = color, startAngle = -90f, sweepAngle = sweep, useCenter = true)
        }
    }
}

@PreviewLightDark
@Composable
private fun ProgressPiePreview() {
    PreviewFrame {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s2 + Space.s1)) {
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach {
                ProgressPie(fraction = it, color = MaterialTheme.colorScheme.primary, track = null, size = 36.dp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s2 + Space.s1)) {
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach {
                ProgressPie(
                    fraction = it,
                    color = MaterialTheme.colorScheme.tertiary,
                    track = StreakTheme.colors.larchSoft,
                    size = 32.dp,
                )
            }
        }
    }
}
```

## 3. `formatAmount`'s signature

`app/src/main/java/dev/priyanshu/arc/ui/components/Primitives.kt`:

```kotlin

// "2,100", "72.5" — grouped, at most two decimals, no trailing ".0". Display
// only; never parsed back.
fun formatAmount(value: Double): String =
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(value)
```

## 4. Drawables and fonts

`app/src/main/res/drawable/`:

```
ic_add.xml
ic_calendar.xml
ic_close.xml
ic_edit.xml
ic_expand_more.xml
ic_info.xml
ic_launcher_background.xml
ic_launcher_foreground.xml
```

`app/src/main/res/font/`:

```
bricolage_grotesque_bold.ttf
bricolage_grotesque_regular.ttf
bricolage_grotesque_semibold.ttf
literata_italic.ttf
```

## 5. How TodayScreen draws its big numbers and the intention

Excerpts from `app/src/main/java/dev/priyanshu/arc/ui/today/TodayScreen.kt`, verbatim, with their line numbers.

Styles used, in short:
- Big number: `MaterialTheme.typography.displayMedium` ("Day 52", the
  countdown, "You showed up"'s count). The countdown is `tertiary`, the
  showed-up count `primary`.
- The words under a big number: `titleLarge` ("of 90", muted with
  `onSurfaceVariant` in `DayCount`) or `headlineMedium` ("days to go",
  "You showed up", "Ninety days, done.").
- The intention: `StreakTheme.type.voice`, under a `bodySmall`
  `onSurfaceVariant` "You wrote" label, inside a `surface` card with a
  1 dp `StreakTheme.colors.line` border and `MaterialTheme.shapes.medium`.

#### `app/src/main/java/dev/priyanshu/arc/ui/today/TodayScreen.kt` lines 271–283 — DayCount: "Day 52" over "of 90"

```kotlin
// "Day 52" large, "of 90" smaller and muted, sharing a baseline.
@Composable
private fun DayCount(dayNumber: Int, totalDays: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
        Text("Day $dayNumber", style = MaterialTheme.typography.displayMedium, modifier = Modifier.alignByBaseline())
        Text(
            "of $totalDays",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alignByBaseline(),
        )
    }
}
```

#### `app/src/main/java/dev/priyanshu/arc/ui/today/TodayScreen.kt` lines 451–451 — dayCount helper

```kotlin
private fun dayCount(n: Int): String = if (n == 1) "1 day" else "$n days"
```

#### `app/src/main/java/dev/priyanshu/arc/ui/today/TodayScreen.kt` lines 677–678 — LONG_DATE_FORMAT

```kotlin
// "Monday 6 April" / "Saturday 28 February"
private val LONG_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM")
```

#### `app/src/main/java/dev/priyanshu/arc/ui/today/TodayScreen.kt` lines 680–737 — NotStartedContent: the countdown number and the intention

```kotlin
// Design 06 — the arc exists but hasn't started. Countdown, the user's own
// "why" in their voice, and what they signed up for.
@Composable
private fun NotStartedContent(state: TodayUiState.NotStarted, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.s6),
        verticalArrangement = Arrangement.spacedBy(Space.s4 + Space.s1),
    ) {
        Column {
            Text(state.arcName, style = MaterialTheme.typography.labelLarge)
            Text(
                "Starts ${state.startDate.format(LONG_DATE_FORMAT)} · ${dayCount(state.totalDays)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(modifier = Modifier.padding(top = Space.s6)) {
            Text(
                "${state.daysToGo}",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(Modifier.height(Space.s2))
            Text(
                if (state.daysToGo == 1) "day to go" else "days to go",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(Space.s2))
            Text(
                "Nothing to check in yet.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Only when the user wrote one — the create flow allows skipping it.
        if (state.intention != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, StreakTheme.colors.line),
            ) {
                Column(
                    modifier = Modifier.padding(Space.s4 + Space.s1),
                    verticalArrangement = Arrangement.spacedBy(Space.s2),
                ) {
                    Text(
                        "You wrote",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(state.intention, style = StreakTheme.type.voice)
                }
            }
        }
```

#### `app/src/main/java/dev/priyanshu/arc/ui/today/TodayScreen.kt` lines 798–822 — EndedContent: "You showed up" and its count

```kotlin
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (state.completed) {
                        Text("${spellOut(state.totalDays)} days, done.", style = MaterialTheme.typography.headlineMedium)
                    }
                    // Shown once the recap's counts have loaded.
                    if (state.daysShowedUp != null && state.daysCounted != null) {
                        Text("You showed up", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(Space.s2 + Space.s1))
                        Text(
                            "${state.daysShowedUp}",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(Space.s2))
                        Text("of ${dayCount(state.daysCounted)}", style = MaterialTheme.typography.titleLarge)
                    }
                }
                Spacer(Modifier.width(Space.s4))
                SeasonGrid(arcName = state.arcName, season = state.season)
            }
```

#### `app/src/main/java/dev/priyanshu/arc/ui/today/TodayScreen.kt` lines 842–858 — SeasonGrid (design 08's grid of discs; card 07 draws a similar one)

```kotlin
// Every day of the arc as a 12 dp disc, seven to a row from the start date
// (design 08). One TalkBack item for the whole grid.
@Composable
private fun SeasonGrid(arcName: String, season: List<DayState>) {
    Column(
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = "All ${dayCount(season.size)} of $arcName, one row per week."
        },
        verticalArrangement = Arrangement.spacedBy(Space.s1),
    ) {
        season.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s1)) {
                week.forEach { state -> DayDisc(state = state, isToday = false, size = 12.dp) }
            }
        }
    }
}
```

## 6. Odd things

Report only; nothing was changed.

1. `Primitives.kt` says its pieces are "internal to ui/components", but Kotlin
   `internal` means the whole `:app` module, so `StreakCard`, `StrokeIcon` and
   `PreviewFrame` can already be used from `ui/recap/`.
2. `TodayScreen.kt:678`: `LONG_DATE_FORMAT` is a top-level `val`, so it reads
   the locale once when the file loads. That's the B12 pattern the recap's
   `RecapFormat.kt` deliberately avoids.
3. `SeasonGrid` and `dayCount` are `private` to `TodayScreen.kt`. Card 07 needs
   a similar grid, and the recap's `plural()` does the same job as `dayCount`.
   Reusing them would mean moving them to `ui/components`.
4. TodayScreen draws big numbers with `MaterialTheme.typography.displayMedium`
   from `Type.kt`; any recap card needing a size between the Material styles
   would need a new token (task 18's open item about missing display sizes,
   in `STATUS.md`'s backlog).
