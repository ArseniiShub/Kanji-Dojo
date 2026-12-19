package io.github.arseniishub.kanjidojo.core.appData.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

data class FuriganaDBEntity(val text: String, val annotation: String? = null)

object FuriganaDBEntityCreator {
    // stored format: [["text", "reading"], ["plain"]] — a segment is a
    // [text] pair, or a [text, reading] pair
    fun fromJsonString(string: String): List<FuriganaDBEntity> = Json.decodeFromString<List<List<String>>>(string)
        .map { FuriganaDBEntity(text = it[0], annotation = it.getOrNull(1)) }
}
