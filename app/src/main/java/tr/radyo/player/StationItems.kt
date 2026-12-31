package tr.radyo.player

import tr.radyo.core.tx
import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import tr.radyo.core.CarIds
import tr.radyo.core.RadioStation

/** Shown as the title until the station tells which song it is playing. */
val LIVE get() = tx("Canlı yayın")

/** Key of the station's own logo in an item's extras: the artwork becomes the song's cover while one is known. */
const val LOGO = "logo"

object StationItems {
    const val ROOT = CarIds.ROOT
    const val FAVORITES = CarIds.FAVORITES
    const val TOP = CarIds.TOP
    const val TAGS = CarIds.TAGS
    const val COUNTRIES = CarIds.COUNTRIES
    const val ALL_COUNTRIES = CarIds.ALL_COUNTRIES

    /** What gets played: the link plus the title/artist that the notification and the car show (the song replaces the title). */
    fun play(s: RadioStation): MediaItem = MediaItem.Builder()
        .setMediaId(s.uuid)
        .setUri(s.url)
        .apply { if (s.hls) setMimeType(MimeTypes.APPLICATION_M3U8) }
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(LIVE).setArtist(s.name).setStation(s.name)
                .setExtras(Bundle().apply { putString(LOGO, s.logo) })
                .setArtworkUri(s.logo?.toUri()).setIsBrowsable(false).setIsPlayable(true).build(),
        )
        .build()

    /** A station in a list in the car: its name and genre, no link (picking it asks the service to resolve the id). */
    fun browse(s: RadioStation): MediaItem = MediaItem.Builder()
        .setMediaId(s.uuid)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(s.name).setArtist(s.tags.split(',').firstOrNull()?.takeIf { it.isNotBlank() })
                .setArtworkUri(s.logo?.toUri()).setIsBrowsable(false).setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION).build(),
        )
        .build()

    fun folder(id: String, title: String): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setIsBrowsable(true).setIsPlayable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED).build(),
        )
        .build()

    val folders: Map<String, String> = mapOf(ROOT to "Dayı Radyo", FAVORITES to tx("Favoriler"), TOP to tx("En çok dinlenenler"), TAGS to tx("Türler"),
        COUNTRIES to tx("Ülkeler"), ALL_COUNTRIES to tx("Tüm ülkeler (A–Z)"))
}
