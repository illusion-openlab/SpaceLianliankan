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
 * 2026-08-18 reskin ("Neon Grid" cyberpunk direction, user-approved from a 3-option palette preview):
 * replaces the original deep-space mockup identity below with a violet-black base + magenta selection glow
 * + cyan action accent. The original mockup's exact `:root` tokens no longer apply — this is a deliberate
 * palette swap, not a bugfix, so don't "restore" the old hex values expecting them to match any doc.
 * Still fixed values, not the system-adaptive Vibrant scheme, for the same reason as `StockQuote`'s
 * `StockQuoteColorScheme` — this game's identity shouldn't shift with the room's ambient light.
 */
val SpaceLianliankanColorScheme: ColorScheme = defaultColorScheme(
    // fillPrimary: panel surface (board/HUD/start/result cards) — deep violet-black.
    fillPrimary = Color(0xFF150C24),
    // fillSecondary: the window-root canvas large areas (and the starfield) sit on — darker than fillPrimary.
    fillSecondary = Color(0xFF0A0612),
    // fillTertiary: tile-slot backgrounds. Unchanged mechanism from the space theme — a low-alpha white
    // overlay, not a solid hex, so TileCell's "empty/hidden" look (a fraction of THIS alpha) still derives
    // correctly no matter what sits underneath it.
    fillTertiary = Color(0x11FFFFFF),
    // fillLight: the one deliberately BRIGHT/saturated surface in this theme — button fills (reshuffle,
    // hint, HUD restart) and the info-banner background. A saturated mid-tone cyan rather than the
    // brightest possible neon: bright enough to read as an energetic accent, dark enough that labelPrimary
    // text sitting on top of it (the banner text) stays legible — a near-white-luminance cyan would have
    // washed that text out.
    fillLight = Color(0xFF00A8C4),
    // labelPrimaryLight: the signature neon — candidate/hint highlight ring, connect-line glow, carried-tile
    // outline. Hot magenta, the theme's single boldest color, reserved for this "look here" role only.
    labelPrimaryLight = Color(0xFFFF2E9A),
    labelPrimary = Color(0xFFF2ECFF), // near-white with a violet tint
    labelSecondary = Color(0xA3F2ECFF), // same hue as labelPrimary at ~64% alpha (unchanged alpha-family mechanism)
    labelTertiary = Color(0x61F2ECFF), // ~38% alpha
    labelQuaternary = Color(0x3DF2ECFF), // ~24% alpha
    lightenHover = Color(0x14FFFFFF), // ~8% white lift on hover — unchanged, works over any base
    lightenPressed = Color(0x24FFFFFF), // ~14% white lift on press — unchanged
    error = Color(0xFFFF4655), // hot red-pink, distinct from both the magenta accent and the alert amber
    alert = Color(0xFFE8A23D), // unchanged warm amber — still reads clearly as "warning" against the new base
    passable = Color(0xFF2EE6A8), // nudged toward teal (was 0xFF3FCF7A) — away from the new neon-green tile hue
    interaction = Color(0xFF4C8DFF), // unchanged — not exercised anywhere in this app's current UI
    dividerLine = Color(0x1FFFFFFF), // unchanged mechanism: translucent white overlay, not a solid hex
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
