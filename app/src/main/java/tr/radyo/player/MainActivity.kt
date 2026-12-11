package tr.radyo.player

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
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
}
