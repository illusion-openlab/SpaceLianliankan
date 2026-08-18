package tech.illusion.spacelianliankan.content

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.haptic.controllerHapticFeedback
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.graphics.SpatialHoverStyle

/** design-contract.md: title + best-score line (only when a run has ever finished) + start button.
 * Occupies the slot the board will appear in once started. */
@Composable
fun StartPanelContent(bestScore: Int?, onStart: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 480.dp, height = 300.dp)
            .spacePanel(26.dp)
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "✦ 空间连连看",
                style = PicoTheme.typography.headlineSmall,
                color = PicoTheme.colorScheme.labelPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "拖拽拼图，穿越星域",
                style = PicoTheme.typography.bodyMedium,
                color = PicoTheme.colorScheme.interaction,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (bestScore != null) {
                Text(
                    text = "历史最高分：$bestScore",
                    style = PicoTheme.typography.bodyMedium,
                    color = PicoTheme.colorScheme.labelSecondary,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp)
                    .spatialHoverEffect(SpatialHoverStyle.Highlight)
                    .controllerHapticFeedback(),
            ) {
                Text(text = "开始游戏", style = PicoTheme.typography.labelLarge)
            }
        }
    }
}
