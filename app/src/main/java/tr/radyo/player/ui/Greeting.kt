package tr.radyo.player.ui

import tr.radyo.core.tx
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Calendar
import tr.radyo.core.Played
import tr.radyo.player.MainViewModel

/** What the home page says right now. */
@Composable
internal fun greetingLine(vm: MainViewModel): String {
    val name by vm.hail.collectAsStateWithLifecycle()
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    return Played.greeting(hour, name)
}

/** Where the listener types what to be called. */
@Composable
internal fun HailField(vm: MainViewModel, modifier: Modifier = Modifier, ground: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.background, focus: FocusRequester? = null, onDone: (() -> Unit)? = null) {
    val value by vm.hail.collectAsStateWithLifecycle()
    val fm = LocalFocusManager.current
    BasicTextField(
        value, vm::setHail,
        (if (focus != null) modifier.focusRequester(focus) else modifier).fillMaxWidth().onPreviewKeyEvent { e ->
            // A remote's up and down leave the field.
            val way = when (e.key) { Key.DirectionUp -> FocusDirection.Up; Key.DirectionDown -> FocusDirection.Down; else -> null }
            way != null && (e.type != KeyEventType.KeyDown || fm.moveFocus(way) || true)
        },
        singleLine = true,
        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontFamily = Figtree), cursorBrush = SolidColor(Red),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (onDone != null) onDone() else fm.clearFocus() }),
        decorationBox = { field ->
            Box(Modifier.clip(CircleShape).background(ground).heightIn(min = 50.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(tx("Adın (örnek: Aykut)"), color = Quiet, fontSize = 16.sp, maxLines = 1)
                field()
            }
        },
    )
}
