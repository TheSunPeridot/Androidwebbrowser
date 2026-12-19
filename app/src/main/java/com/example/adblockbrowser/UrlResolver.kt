package com.example.adblockbrowser

import java.net.URLEncoder

/**
 * 入力文字列が「URL」か「検索語」かを判定して、開くべきURLを返す。
 * 検索エンジンはGoogle固定。
 */
object UrlResolver {

    // example.com / www.example.co.jp / example.com/path?x=1 など
    private val domainLike = Regex("^([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}(:\\d+)?([/?#].*)?$")

    // 192.168.0.1:8080 など
    private val ipLike = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?([/?#].*)?$")

    // localhost:3000 など
    private val localhostLike =
        Regex("^localhost(:\\d+)?([/?#].*)?$", RegexOption.IGNORE_CASE)

    /** 空文字のときは null（何もしない）を返す。 */
    fun resolve(rawInput: String): String? {
        val input = rawInput.trim()
        if (input.isEmpty()) return null

        val hasSpace = input.any { it.isWhitespace() }
        val lower = input.lowercase()

        // すでに http:// または https:// で始まる（空白なし・中身あり）→ そのまま開く
        if (!hasSpace) {
            if (lower.startsWith("https://") && input.length > 8) return input
            if (lower.startsWith("http://") && input.length > 7) return input
        }

        // URLらしい形 → https:// を補って開く
        if (!hasSpace &&
            (domainLike.matches(input) || ipLike.matches(input) || localhostLike.matches(input))
        ) {
            return "https://$input"
        }

        // それ以外 → Google検索
        val query = URLEncoder.encode(input, "UTF-8")
        return "https://www.google.com/search?q=$query"
    }
}
