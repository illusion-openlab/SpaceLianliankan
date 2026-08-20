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

/** Shared with [tech.illusion.spacelianliankan.content.BoardStage]'s window auto-size calc, so the
 * WindowContainer's target size on the start screen can't drift out of sync with this panel's actual size. */
internal val START_PANEL_WIDTH = 480.dp
internal val START_PANEL_HEIGHT = 300.dp

/** design-contract.md: title + best-score line (only when a run has ever finished) + start button.
 * Occupies the slot the board will appear in once started. */
@Composable
fun StartPanelContent(bestScore: Int?, onStart: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = START_PANEL_WIDTH, height = START_PANEL_HEIGHT)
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
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().padding(top = 22.dp)) {
                Text(text = "开始游戏", style = PicoTheme.typography.labelLarge)
            }
        }
    }
}
