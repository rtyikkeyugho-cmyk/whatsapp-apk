package com.example.data

enum class SocialCategory(val label: String) {
    ALL("All"),
    SOCIAL("Social"),
    VIDEO("Video"),
    MUSIC("Music"),
    BUSINESS("Business"),
    MESSAGING("Messaging"),
    CREATOR("Creator")
}

data class SocialPlatform(
    val id: String,
    val name: String,
    val placeholder: String,
    val urlPrefix: String,
    val colorHex: String,
    val category: SocialCategory,
    val shortCode: String
)

/**
 * Curated catalog of exactly 36 social link platforms for Profiles, Groups, and Channels.
 */
object SocialLinksCatalog {
    val platforms: List<SocialPlatform> = listOf(
        SocialPlatform("website", "Website", "https://yoursite.com", "https://", "#008069", SocialCategory.BUSINESS, "WEB"),
        SocialPlatform("instagram", "Instagram", "@username or URL", "https://instagram.com/", "#E1306C", SocialCategory.SOCIAL, "IG"),
        SocialPlatform("facebook", "Facebook", "facebook.com/page", "https://facebook.com/", "#1877F2", SocialCategory.SOCIAL, "FB"),
        SocialPlatform("x", "X (Twitter)", "@handle or URL", "https://x.com/", "#111827", SocialCategory.SOCIAL, "X"),
        SocialPlatform("youtube", "YouTube", "youtube.com/@channel", "https://youtube.com/", "#FF0000", SocialCategory.VIDEO, "YT"),
        SocialPlatform("tiktok", "TikTok", "@username or URL", "https://tiktok.com/@", "#010101", SocialCategory.VIDEO, "TT"),
        SocialPlatform("linkedin", "LinkedIn", "linkedin.com/in/name", "https://linkedin.com/in/", "#0A66C2", SocialCategory.BUSINESS, "IN"),
        SocialPlatform("github", "GitHub", "github.com/username", "https://github.com/", "#24292F", SocialCategory.BUSINESS, "GH"),
        SocialPlatform("snapchat", "Snapchat", "@username", "https://snapchat.com/add/", "#C9B400", SocialCategory.SOCIAL, "SC"),
        SocialPlatform("pinterest", "Pinterest", "pinterest.com/name", "https://pinterest.com/", "#E60023", SocialCategory.CREATOR, "PT"),
        SocialPlatform("reddit", "Reddit", "r/community or u/name", "https://reddit.com/", "#FF4500", SocialCategory.SOCIAL, "RD"),
        SocialPlatform("telegram", "Telegram", "@channel or t.me/link", "https://t.me/", "#26A5E4", SocialCategory.MESSAGING, "TG"),
        SocialPlatform("discord", "Discord", "discord.gg/invite", "https://discord.gg/", "#5865F2", SocialCategory.MESSAGING, "DC"),
        SocialPlatform("twitch", "Twitch", "twitch.tv/channel", "https://twitch.tv/", "#9146FF", SocialCategory.VIDEO, "TW"),
        SocialPlatform("threads", "Threads", "@username", "https://threads.net/@", "#1F2937", SocialCategory.SOCIAL, "TH"),
        SocialPlatform("whatsapp_channel", "WhatsApp Channel", "whatsapp.com/channel/...", "https://whatsapp.com/channel/", "#25D366", SocialCategory.MESSAGING, "WA"),
        SocialPlatform("spotify", "Spotify", "open.spotify.com/...", "https://open.spotify.com/", "#1DB954", SocialCategory.MUSIC, "SP"),
        SocialPlatform("soundcloud", "SoundCloud", "soundcloud.com/artist", "https://soundcloud.com/", "#FF5500", SocialCategory.MUSIC, "SL"),
        SocialPlatform("apple_music", "Apple Music", "music.apple.com/...", "https://music.apple.com/", "#FA243C", SocialCategory.MUSIC, "AM"),
        SocialPlatform("behance", "Behance", "behance.net/name", "https://behance.net/", "#1769FF", SocialCategory.CREATOR, "BE"),
        SocialPlatform("dribbble", "Dribbble", "dribbble.com/name", "https://dribbble.com/", "#EA4C89", SocialCategory.CREATOR, "DR"),
        SocialPlatform("figma", "Figma", "figma.com/@name", "https://figma.com/@", "#A259FF", SocialCategory.CREATOR, "FG"),
        SocialPlatform("medium", "Medium", "@author or URL", "https://medium.com/@", "#12100E", SocialCategory.CREATOR, "MD"),
        SocialPlatform("substack", "Substack", "name.substack.com", "https://", "#FF6719", SocialCategory.CREATOR, "SS"),
        SocialPlatform("patreon", "Patreon", "patreon.com/creator", "https://patreon.com/", "#FF424D", SocialCategory.CREATOR, "PA"),
        SocialPlatform("etsy", "Etsy", "etsy.com/shop/name", "https://etsy.com/shop/", "#F1641E", SocialCategory.BUSINESS, "ET"),
        SocialPlatform("shopify", "Shopify", "store.myshopify.com", "https://", "#5E8E3E", SocialCategory.BUSINESS, "SH"),
        SocialPlatform("amazon_store", "Amazon Store", "amazon.com/shop/...", "https://", "#FF9900", SocialCategory.BUSINESS, "AZ"),
        SocialPlatform("mastodon", "Mastodon", "@user@instance.social", "https://", "#6364FF", SocialCategory.SOCIAL, "MA"),
        SocialPlatform("bluesky", "Bluesky", "handle.bsky.social", "https://bsky.app/profile/", "#0285FF", SocialCategory.SOCIAL, "BS"),
        SocialPlatform("tumblr", "Tumblr", "name.tumblr.com", "https://", "#35465C", SocialCategory.SOCIAL, "TB"),
        SocialPlatform("vimeo", "Vimeo", "vimeo.com/channel", "https://vimeo.com/", "#1AB7EA", SocialCategory.VIDEO, "VM"),
        SocialPlatform("flickr", "Flickr", "flickr.com/photos/...", "https://flickr.com/photos/", "#0063DC", SocialCategory.CREATOR, "FL"),
        SocialPlatform("linktree", "Linktree", "linktr.ee/username", "https://linktr.ee/", "#43E55E", SocialCategory.SOCIAL, "LT"),
        SocialPlatform("email", "Email", "hello@example.com", "mailto:", "#00695C", SocialCategory.MESSAGING, "EM"),
        SocialPlatform("phone", "Phone", "+1 555 0100", "tel:", "#00897B", SocialCategory.MESSAGING, "PH")
    )

    private val byId = platforms.associateBy { it.id }

    fun find(id: String): SocialPlatform? = byId[id]

    fun formatLaunchUrl(platform: SocialPlatform, rawInput: String): String {
        val clean = rawInput.trim()
        if (clean.isEmpty()) return ""
        return when {
            clean.startsWith("http://", ignoreCase = true) ||
                clean.startsWith("https://", ignoreCase = true) ||
                clean.startsWith("mailto:", ignoreCase = true) ||
                clean.startsWith("tel:", ignoreCase = true) -> clean
            platform.id == "email" -> "mailto:$clean"
            platform.id == "phone" -> "tel:${clean.filter { it.isDigit() || it == '+' }}"
            clean.contains(".") -> "https://$clean"
            else -> platform.urlPrefix + clean.removePrefix("@")
        }
    }

    fun isSafeUri(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("https://") ||
            lower.startsWith("http://") ||
            lower.startsWith("mailto:") ||
            lower.startsWith("tel:")
    }
}
