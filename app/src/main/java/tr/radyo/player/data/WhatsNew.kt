package tr.radyo.player.data

import tr.radyo.core.L10n
import tr.radyo.core.key
import tr.radyo.core.tx

/** What each version brings, for the window shown once after an update. A version without lines shows nothing. */
object WhatsNew {
    /** In a language other than Turkish only the lines that were translated are shown (older news is Turkish only). */
    fun of(version: String): List<String> =
        NEWS[version.substringBefore('-')].orEmpty().map { it to tx(it) }.filter { (turkish, shown) -> L10n.code == "tr" || shown != turkish }.map { it.second }

    private val NEWS = mapOf(
        "2.2.0" to listOf(
            key("Uygulama artık 14 dilde. Ayarlar > Dil'den seç."),
        ),
        "2.1.7" to listOf(
            "Ana sayfadaki hoparlörler artık üç boyutlu ve radyo adına bakıyor.",
        ),
        "2.1.6" to listOf(
            "Ayarlar'dan selamlama hitabını yaz, ana sayfa sana adınla selam versin. TV'de de selamlama var.",
            "Ana sayfadaki büyük karta hoparlörler geldi.",
            "Ülkeler sayfasından ülke seçince o ülkenin tüm radyoları geliyor.",
        ),
        "2.1.4" to listOf(
            "Uygulamadan çıkıp girince kaldığın sayfadan ve seçtiğin türden devam ediyorsun.",
        ),
        "2.1.3" to listOf(
            "TV: OK'a basılı tutunca açılan menü artık seçiminizi bekliyor ve yalnızca kumandayla işe yarayanları gösteriyor.",
        ),
        "2.1.2" to listOf(
            "Favoriler ikon görünümünde de tutup sürükleyerek sıralanıyor; sürüklemeden bırakırsan menü açılır.",
        ),
        "2.1.1" to listOf(
            "Keşfet'te radyoları A-Z sıralayabilirsin: Filtre > Sıralama.",
            "Ana sayfada hangi türlerin duracağını Ayarlar'dan seç.",
            "Haber, Türkü, Klasik, Dini ve Spor türlerinde artık 50 radyodan fazlası da geliyor.",
        ),
        "2.1.0" to listOf(
            "Yeni ana sayfa: kaldığın radyodan devam et, favorilerin ve Türkiye'de trend olanlar bir arada.",
            "Oynatıcı renklerini çalan şarkının kapağından alıyor; kapak, bilgi, şarkılar ve sözler sekmelerde.",
            "Açık tema geldi. Ayarlar'dan Koyu, Açık, Siyah ya da Sistem seçebilirsin.",
            "Favorileri tutup sürükleyerek sırala. Bölünmüş ekranı seviyorsan Ayarlar'dan aç.",
            "Güncellemeler daha hızlı ulaşıyor: arka planda iniyor, hazır olunca soruluyor.",
        ),
    )
}
