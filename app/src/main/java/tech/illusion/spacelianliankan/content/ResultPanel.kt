package tech.illusion.spacelianliankan.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.HorizontalDivider
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.haptic.controllerHapticFeedback
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.graphics.SpatialHoverStyle

/** [titleColor] is semantic (`passable` for a win, `error` for a timeout) so the outcome reads at a glance
 * before the player even reaches the stat rows — distinct from the theme's fixed accent (`interaction`),
 * which stays reserved for ordinary buttons/links. */
private data class ResultHeader(val title: String, val rows: List<Pair<String, String>>, val buttonLabel: String, val titleColor: Color)

/** design-contract.md §2/§3: one component, three outcomes — the row set and button label are the only
 * things that differ. Kept as a single sealed result rather than three composables so the shared layout
 * (title, rows, divider, button) can't drift between outcomes. */
sealed class ResultOutcome {
    data class Cleared(val elapsedSeconds: Int, val moves: Int, val score: Int) : ResultOutcome()
    data class AllClear(val totalElapsedSeconds: Int, val totalScore: Int) : ResultOutcome()
    data class Failed(val pairsCleared: Int, val pairsTotal: Int, val score: Int) : ResultOutcome()
}

private fun formatSeconds(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return "%02d:%02d".format(m, s)
}

@Composable
fun ResultPanelContent(outcome: ResultOutcome, onPrimaryAction: () -> Unit) {
    val (title, rows, buttonLabel, titleColor) = when (outcome) {
        is ResultOutcome.Cleared -> ResultHeader(
            "过关！",
            listOf("用时" to formatSeconds(outcome.elapsedSeconds), "步数" to outcome.moves.toString(), "分值" to outcome.score.toString()),
            "下一关",
            PicoTheme.colorScheme.passable,
        )
        is ResultOutcome.AllClear -> ResultHeader(
            "全部通关！",
            listOf("总用时" to formatSeconds(outcome.totalElapsedSeconds), "总分值" to outcome.totalScore.toString()),
            "回到开始页",
            PicoTheme.colorScheme.passable,
        )
        is ResultOutcome.Failed -> ResultHeader(
            "时间到！",
            listOf("已消除" to "${outcome.pairsCleared} / ${outcome.pairsTotal}", "分值" to outcome.score.toString()),
            "重新挑战",
            PicoTheme.colorScheme.error,
        )
    }

    Column(
        modifier = Modifier
            .width(280.dp)
            .spacePanel(20.dp)
            .padding(22.dp),
    ) {
        Text(
            text = title,
            style = PicoTheme.typography.titleSmall,
            color = titleColor,
            modifier = Modifier.padding(bottom = 14.dp),
        )
        rows.forEachIndexed { index, (label, value) ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                Text(
                    text = label,
                    style = PicoTheme.typography.bodyMedium,
                    color = PicoTheme.colorScheme.labelSecondary,
                    modifier = Modifier.fillMaxWidth(0.5f),
                )
                Text(
                    text = value,
                    style = PicoTheme.typography.titleMedium,
                    color = PicoTheme.colorScheme.labelPrimary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(color = PicoTheme.colorScheme.dividerLine)
            }
        }
        Button(
            onClick = onPrimaryAction,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .spatialHoverEffect(SpatialHoverStyle.Highlight)
                .controllerHapticFeedback(),
        ) {
            Text(text = buttonLabel, style = PicoTheme.typography.labelLarge)
        }
    }
}
