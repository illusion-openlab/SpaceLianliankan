package tech.illusion.spacelianliankan.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.ColorScheme
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.defaultColorScheme
import kotlin.random.Random

/**
 * The original approved mockup ([.spatialsdk/design-ref/design-mockup.html]) specified a deep-space dark
 * glassmorphism identity — its `:root` tokens are quoted verbatim below. The actual Compose build never
 * carried that over: it just used `PicoTheme`'s system-adaptive default scheme, which reads as generic
 * light UI with no accent (2026-08-13 user call: "看起来没有主题色彩，页面布局也丑"). Fixed values, not the
 * system-adaptive Vibrant scheme, for the same reason as `StockQuote`'s `StockQuoteColorScheme` — this
 * game's identity shouldn't shift with the room's ambient light.
 */
val SpaceLianliankanColorScheme: ColorScheme = defaultColorScheme(
    // fillPrimary: mockup --room-bg-1, small/important surfaces (e.g. the blocked-match hint banner sits
    // one step lighter than this — see fillLight below).
    fillPrimary = Color(0xFF12161F),
    // fillSecondary: mockup --room-bg-0, the deep-space canvas large areas sit on.
    fillSecondary = Color(0xFF080A10),
    // fillTertiary: mockup --glass-fill, the least-emphasized surface — tile-slot backgrounds. Low alpha
    // on purpose: TileCell derives its "empty/hidden" look as a fraction of THIS alpha, not an absolute
    // value, so it stays correctly fainter than the occupied look no matter what this is set to.
    fillTertiary = Color(0x11FFFFFF),
    // fillLight: one step lighter than fillPrimary — an explicitly "raised" dark surface (the hint banner),
    // not literally light. A dark theme's "light" fill is still dark, just less dark than its surroundings.
    fillLight = Color(0xFF1E2430),
    // labelPrimaryLight: mockup --ring-select, purpose-built as a selection/connect-line glow color.
    labelPrimaryLight = Color(0xFFEAF6FF),
    labelPrimary = Color(0xFFF2F5FA), // mockup --label-primary
    labelSecondary = Color(0xA3F2F5FA), // mockup --label-secondary (rgba(...,0.64))
    labelTertiary = Color(0x61F2F5FA), // mockup --label-tertiary (rgba(...,0.38))
    labelQuaternary = Color(0x3DF2F5FA), // further-muted quaternary, not in the mockup — same hue, ~24% alpha
    lightenHover = Color(0x14FFFFFF), // ~8% white lift on hover
    lightenPressed = Color(0x24FFFFFF), // ~14% white lift on press
    error = Color(0xFFFF6161), // mockup --accent-error
    alert = Color(0xFFE8A23D), // warm amber, deliberately distinct from the marigold tile hue
    passable = Color(0xFF3FCF7A), // green, deliberately distinct from the jade tile hue
    interaction = Color(0xFF4C8DFF), // mockup --accent-action — default Button/link accent
    dividerLine = Color(0x1FFFFFFF), // mockup --divider (rgba(...,0.12))
)

/** Cheap atmosphere for the deep-space canvas — no image assets in this project, so a scattering of static
 * dots stands in for a starfield. Generated once per composition (bare `remember`, no key) so it doesn't
 * reshuffle on every `tick` bump elsewhere in the screen; fractional coordinates so it scales to whatever
 * size the window actually is instead of assuming a fixed canvas. */
/** Every card in this app (board / HUD / start / result) shares this surface instead of the system's
 * ambient-adaptive `Material.Regular` glass: an adaptive surface defeats the whole point of the fixed
 * `SpaceLianliankanColorScheme` above, since its color would still drift with room lighting/content behind
 * it while every label and button on top of it stayed fixed — the exact "no theme identity" complaint this
 * theme was built to fix. `fillPrimary` + a faint `dividerLine` edge stands in for glass without an actual
 * blur (Compose has no cheap backdrop-blur tied to arbitrary content behind it). */
fun Modifier.spacePanel(cornerRadius: Dp = 26.dp): Modifier = composed {
    val shape = RoundedCornerShape(cornerRadius)
    this
        .clip(shape)
        .background(PicoTheme.colorScheme.fillPrimary)
        .border(1.dp, PicoTheme.colorScheme.dividerLine, shape)
}

@Composable
fun StarfieldBackground(modifier: Modifier = Modifier, starCount: Int = 160) {
    val stars = remember { List(starCount) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) } }
    Canvas(modifier = modifier) {
        stars.forEach { (fx, fy, seed) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.25f + seed * 0.55f),
                radius = 0.6f + seed * 1.6f,
                center = Offset(fx * size.width, fy * size.height),
            )
        }
    }
}
