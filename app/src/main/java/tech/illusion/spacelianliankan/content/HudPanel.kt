package tech.illusion.spacelianliankan.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.HorizontalDivider
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.haptic.controllerHapticFeedback
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.graphics.SpatialHoverStyle

/** design-contract.md: level / countdown / score, always visible while playing, plus a restart-current
 * -level button. Countdown text turns `error` at <=10s (state list: not blinking, just recolored). */
@Composable
fun HudPanelContent(
    level: Int,
    levelCount: Int,
    remainingTimeText: String,
    isLowTime: Boolean,
    score: Int,
    onRestart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(200.dp)
            .spacePanel(18.dp)
            .padding(18.dp),
    ) {
        Text(
            text = "航行状态",
            style = PicoTheme.typography.labelMedium,
            color = PicoTheme.colorScheme.labelTertiary,
        )
        HudRow(label = "关卡", value = "$level/$levelCount", modifier = Modifier.padding(top = 12.dp))
        HudRow(
            label = "剩余时间",
            value = remainingTimeText,
            valueColor = if (isLowTime) PicoTheme.colorScheme.error else PicoTheme.colorScheme.labelPrimary,
        )
        HudRow(label = "分值", value = score.toString())
        HorizontalDivider(color = PicoTheme.colorScheme.dividerLine, modifier = Modifier.padding(vertical = 10.dp))
        Button(
            onClick = onRestart,
            colors = ButtonDefaults.buttonColors(containerColor = PicoTheme.colorScheme.fillLight),
            modifier = Modifier
                .fillMaxWidth()
                .spatialHoverEffect(SpatialHoverStyle.Highlight)
                .controllerHapticFeedback(),
        ) {
            Text(text = "↺ 重新开始", style = PicoTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun HudRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = PicoTheme.colorScheme.labelPrimary,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.padding(vertical = 6.dp)) {
        Text(
            text = label,
            style = PicoTheme.typography.bodyMedium,
            color = PicoTheme.colorScheme.labelSecondary,
            modifier = Modifier.size(width = 76.dp, height = 20.dp),
        )
        Text(
            text = value,
            style = PicoTheme.typography.titleMedium,
            color = valueColor,
            textAlign = TextAlign.End,
        )
    }
}
