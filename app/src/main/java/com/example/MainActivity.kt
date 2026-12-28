package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.VoxMeshApp
import com.example.ui.theme.VoxMeshTheme
import com.example.ui.viewmodel.VoxMeshViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: VoxMeshViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoxMeshTheme {
                VoxMeshApp(viewModel = viewModel)
            }
        }
    }

    /**
     * Hardware Volume-Key PTT: press & hold Volume Up or Volume Down to transmit instantly
     * like a rugged industrial walkie-talkie.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isVolumeKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (isVolumeKey && viewModel.audioSettings.value.volumeKeyPttEnabled && viewModel.profile.value.isOnboarded) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0) viewModel.startPtt()
                    return true
                }
                KeyEvent.ACTION_UP -> {
                    viewModel.stopPtt()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
