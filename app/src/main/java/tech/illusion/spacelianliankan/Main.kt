package tech.illusion.spacelianliankan

import tech.illusion.spacelianliankan.content.BoardStage
import tech.illusion.spacelianliankan.content.SpaceLianliankanColorScheme
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        DefaultWindowContainer {
            PicoTheme(colorScheme = SpaceLianliankanColorScheme) {
                BoardStage()
            }
        }
    }

