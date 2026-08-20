package tech.illusion.spacelianliankan.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.VerticalDivider

/** Shared with [tech.illusion.spacelianliankan.content.BoardStage]'s window auto-size calc — a fixed height
 * (rather than measuring this bar's actual rendered size) keeps the WindowContainer's pinned size in
 * lockstep with what this bar actually occupies, the same reasoning as `SIDE_COLUMN_WIDTH` before it. */
val TOP_STATUS_BAR_HEIGHT = 64.dp

/** design-contract.md: level / countdown / score, always visible while playing, plus a restart-current
 * -level button. Docked above the board as a horizontal bar (2026-08-18) rather than a side column — the
 * side column was retired so the result outcome could become a centered popup instead of competing for the
 * same rail. [onRestart] is `null` while a result outcome is showing (the popup owns the only action then);
 * passing `null` hides the button rather than disabling it, so there's nothing left under the popup's scrim
 * that could still intercept a stray tap. Countdown text turns `error` at <=10s (state list: not blinking,
 * just recolored). */
@Composable
fun TopStatusBarContent(
    level: Int,
    levelCount: Int,
    remainingTimeText: String,
    isLowTime: Boolean,
    score: Int,
    onRestart: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(TOP_STATUS_BAR_HEIGHT)
            .spacePanel(18.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusStat(label = "关卡", value = "$level/$levelCount")
        StatusDivider()
        StatusStat(
            label = "剩余时间",
            value = remainingTimeText,
            valueColor = if (isLowTime) PicoTheme.colorScheme.error else PicoTheme.colorScheme.labelPrimary,
        )
        StatusDivider()
        StatusStat(label = "分值", value = score.toString())
        Spacer(modifier = Modifier.weight(1f))
        if (onRestart != null) {
            Button(
                onClick = onRestart,
                colors = ButtonDefaults.buttonColors(containerColor = PicoTheme.colorScheme.fillLight),
            ) {
                Text(text = "↺ 重新开始", style = PicoTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun StatusStat(label: String, value: String, valueColor: Color = PicoTheme.colorScheme.labelPrimary) {
    Column {
        Text(text = label, style = PicoTheme.typography.bodyMedium, color = PicoTheme.colorScheme.labelTertiary)
        Text(text = value, style = PicoTheme.typography.titleMedium, color = valueColor)
    }
}

@Composable
private fun StatusDivider() {
    VerticalDivider(
        color = PicoTheme.colorScheme.dividerLine,
        modifier = Modifier.height(28.dp).padding(horizontal = 18.dp),
    )
}
