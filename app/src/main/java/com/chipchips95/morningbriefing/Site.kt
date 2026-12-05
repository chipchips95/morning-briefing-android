package com.chipchips95.morningbriefing

import android.net.Uri

object Site {
    const val HOST = "chipchips95.github.io"
    const val PATH = "/-morning-briefing"
    const val BASE_URL = "https://$HOST$PATH/"
    const val INDEX_URL = "${BASE_URL}data/index.json"
    const val ORIGIN = "https://$HOST"

    /** 사이트 하위 경로만 앱 안에서 엽니다. 나머지는 기본 브라우저로 보냅니다. */
    fun isInternal(uri: Uri): Boolean {
        if (uri.scheme != "https" || uri.host != HOST) return false
        val path = uri.path ?: return false
        return path == PATH || path.startsWith("$PATH/")
    }

    fun dateUrl(date: String) = "$BASE_URL#d-$date"

    private val DATE = Regex("""\d{4}-\d{2}-\d{2}""")
    fun isDate(s: String?) = s != null && DATE.matches(s)
}
