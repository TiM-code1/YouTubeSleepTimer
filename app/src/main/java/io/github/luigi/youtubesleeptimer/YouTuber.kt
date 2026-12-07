package io.github.luigi.youtubesleeptimer

data class YouTuber(
    val name: String,
    val channelUrl: String,
    val searchUrl: String,
    var avatarUrl: String = ""
)