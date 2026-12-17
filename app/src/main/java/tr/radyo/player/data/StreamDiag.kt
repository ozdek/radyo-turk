package tr.radyo.player.data

import kotlinx.coroutines.flow.MutableStateFlow

/** What the player heard from the stream about the song, for the "Tanılama" box on the About page (service and app share the process). */
object StreamDiag {
    /** The stream's ICY header: whether the station offers song titles at all (metaint > 0). */
    val header = MutableStateFlow("—")
    /** The last song title the stream sent (ICY), as the player read it. */
    val icy = MutableStateFlow("—")
    /** The title the player's metadata holds now (what the app, the notification and the car show). */
    val title = MutableStateFlow("—")
    fun reset() { header.value = "—"; icy.value = "—"; title.value = "—" }
}
