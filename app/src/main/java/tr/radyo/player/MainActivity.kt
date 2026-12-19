package tr.radyo.player

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
import android.view.KeyEvent
import tr.radyo.player.ui.PlayerFocus
import tr.radyo.player.ui.RadioApp
import tr.radyo.player.ui.isTvDevice

class MainActivity : ComponentActivity() {
    // Android 13+: the media notification (play/pause, station, song) needs this permission.
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        val tv = isTvDevice(this)
        setContent { RadioApp(viewModel<MainViewModel>(), tv) }
    }

    // Safety net for the remote: if a D-pad key arrives while the full-screen player is open but nothing in it holds the
    // focus any more, put the focus back on the play button instead of leaving the screen unresponsive.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val dpad = event.keyCode == KeyEvent.KEYCODE_DPAD_UP || event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
            event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
        if (dpad && event.action == KeyEvent.ACTION_DOWN && PlayerFocus.open && !PlayerFocus.has) {
            PlayerFocus.rescue?.invoke()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
