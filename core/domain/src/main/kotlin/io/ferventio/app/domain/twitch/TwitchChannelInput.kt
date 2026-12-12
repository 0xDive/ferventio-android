package io.ferventio.app.domain.twitch

private val loginPattern = Regex("[a-z0-9_]{1,25}")
private val linkPattern = Regex("""(?:https?://)?(?:(?:www|m)\.)?twitch\.tv/([a-z0-9_]{1,25})/?(?:[?#].*)?""")

fun twitchChannelLogin(input: String): String? {
    val value = input.trim().lowercase()
    return linkPattern.matchEntire(value)?.groupValues?.get(1)
        ?: value.removePrefix("#").takeIf(loginPattern::matches)
}
