package com.github.andreyasadchy.xtra.player.lowlatency

/** Twitch playlist host rules shared by Media3 sources and the HTTP data sources. */
object TwitchHlsRequestRules {
    const val MULTIVARIANT_PLAYLIST_REGEX = "^usher\\.ttvnw\\.net$"
    const val MEDIA_PLAYLIST_REGEX = "^(?:[a-z0-9-]+\\.playlist\\.(?:live-video|ttvnw)\\.net|video-weaver\\.[a-z0-9-]+\\.hls\\.ttvnw\\.net)$"

    private val mediaPlaylistHosts = Regex(MEDIA_PLAYLIST_REGEX)

    /** Media3 uses the same HLS data source for manifests and media segments. */
    @JvmStatic
    fun isMediaPlaylist(host: String?, path: String?): Boolean =
        host != null && mediaPlaylistHosts.matches(host) && path?.endsWith(".m3u8", ignoreCase = true) == true
}
