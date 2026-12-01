package com.aquiila.hideandseek

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.aquiila.hideandseek.match.JoinSession
import com.aquiila.hideandseek.match.PreferenceSavedMatch
import com.aquiila.hideandseek.match.openMatchRemote
import com.aquiila.hideandseek.ui.JoinScreen
import com.aquiila.hideandseek.ui.theme.HideAndSeekTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val session = JoinSession(
            remote = openMatchRemote(this),
            saved = PreferenceSavedMatch(this),
        )
        setContent {
            HideAndSeekTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    JoinScreen(
                        session = session,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
