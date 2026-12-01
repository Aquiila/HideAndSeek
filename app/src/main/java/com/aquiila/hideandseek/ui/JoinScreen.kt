package com.aquiila.hideandseek.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.aquiila.hideandseek.match.JoinCode
import com.aquiila.hideandseek.match.JoinSession
import com.aquiila.hideandseek.match.JoinUi
import com.aquiila.hideandseek.match.Phase
import com.aquiila.hideandseek.match.Side
import kotlinx.coroutines.launch

/**
 * The host picks We hide or We seek. The other phone types the code and takes the other side.
 * There is no map on this screen.
 */
@Composable
fun JoinScreen(session: JoinSession, modifier: Modifier = Modifier) {
    val ui by session.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(session) {
        session.restore()
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Hide and seek", style = MaterialTheme.typography.headlineMedium)
        when (val screen = ui) {
            JoinUi.Loading -> Text("Opening the match")
            JoinUi.Choosing -> Choosing(scope, session)
            is JoinUi.EnterCode -> EnterCode(scope, session, screen.error)
            is JoinUi.InMatch -> InMatch(scope, session, screen)
            is JoinUi.Failed -> {
                Text(screen.message)
                Button(onClick = session::showChoices) { Text("Back") }
            }
        }
    }
}

@Composable
private fun Choosing(scope: kotlinx.coroutines.CoroutineScope, session: JoinSession) {
    Text("One phone starts the match. The other phone types the code.")
    Button(
        onClick = { scope.launch { session.host(Side.Hide) } },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("We hide") }
    Button(
        onClick = { scope.launch { session.host(Side.Seek) } },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("We seek") }
    Button(
        onClick = session::showCodeEntry,
        modifier = Modifier.fillMaxWidth(),
    ) { Text("I have a code") }
}

@Composable
private fun EnterCode(
    scope: kotlinx.coroutines.CoroutineScope,
    session: JoinSession,
    error: String?,
) {
    var typed by remember { mutableStateOf("") }
    Text("Type the five characters the other phone reads aloud.")
    OutlinedTextField(
        value = typed,
        onValueChange = { typed = it.uppercase().take(JoinCode.LENGTH) },
        label = { Text("Code") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth(),
    )
    if (error != null) Text(error)
    Button(
        onClick = { scope.launch { session.join(typed) } },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Join") }
    Button(onClick = session::showChoices, modifier = Modifier.fillMaxWidth()) {
        Text("Back")
    }
}

@Composable
private fun InMatch(
    scope: kotlinx.coroutines.CoroutineScope,
    session: JoinSession,
    screen: JoinUi.InMatch,
) {
    Text(screen.code, style = MaterialTheme.typography.displaySmall)
    Text(
        when (screen.side) {
            Side.Hide -> "We hide"
            Side.Seek -> "We seek"
        },
    )
    Text(
        when (screen.phase) {
            Phase.Waiting -> "Waiting for the other phone"
            Phase.Ready -> "Both phones are in"
            Phase.Hiding -> "Hiding"
            Phase.Seeking -> "Seeking"
        },
    )
    if (screen.phase == Phase.Waiting) {
        Text("Read the code aloud.")
    }
    if (screen.canStart) {
        Button(
            onClick = { scope.launch { session.startHiding() } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Start hiding") }
    }
    Button(onClick = session::showChoices, modifier = Modifier.fillMaxWidth()) {
        Text("Leave this match")
    }
}
