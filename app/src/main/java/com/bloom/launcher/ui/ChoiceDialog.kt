package com.bloom.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.bloom.launcher.R

@Composable
internal fun ChoiceDialog(
    title: Int,
    options: List<String>,
    selection: Int?,
    dismiss: () -> Unit,
    choose: (Int) -> Unit,
) {
    val heading = stringResource(title)
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val colors = MaterialTheme.colorScheme
        val corner = MaterialTheme.shapes.extraLarge
        val start = selection ?: 0
        val input = LocalInputModeManager.current
        val requester = remember { FocusRequester() }
        var needsFocus by remember { mutableStateOf(true) }
        val state = rememberLazyListState(initialFirstVisibleItemIndex = start)
        Column(
            Modifier.fillMaxHeight(.84f).wrapContentHeight().widthIn(max = 430.dp).padding(horizontal = 14.dp)
                .background(colors.surface.copy(alpha = .98f), corner)
                .border(1.dp, colors.outlineVariant, corner).padding(18.dp),
        ) {
            Text(heading, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                color = colors.onSurface, style = MaterialTheme.typography.titleLargeEmphasized)
            LazyColumn(state = state, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(options, key = { index, _ -> index }) { index, option ->
                    var focused by remember { mutableStateOf(false) }
                    val foreground = if (focused) colors.onPrimary else colors.onSurface
                    val initial = if (index == start) Modifier.focusRequester(requester) else Modifier
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).then(initial)
                            .onFocusChanged { focused = it.isFocused }
                            .clip(MaterialTheme.shapes.large)
                            .background(if (focused) colors.primary else colors.surface)
                            .selectable(
                                selected = selection == index,
                                role = if (selection == null) Role.Button else Role.RadioButton,
                                onClick = { choose(index) },
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(option, Modifier.weight(1f), color = foreground, style = MaterialTheme.typography.titleMedium)
                        if (index == selection) {
                            Icon(painterResource(R.drawable.ic_check), null, tint = foreground)
                        }
                    }
                    if (index == start && needsFocus) LaunchedEffect(Unit) {
                        input.requestInputMode(InputMode.Keyboard)
                        requester.requestFocus()
                        needsFocus = false
                    }
                }
            }
        }
    }
}
