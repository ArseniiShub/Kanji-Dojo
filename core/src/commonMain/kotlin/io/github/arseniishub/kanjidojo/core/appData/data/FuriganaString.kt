package io.github.arseniishub.kanjidojo.core.appData.data

import kotlinx.serialization.Serializable

@Serializable
data class FuriganaString(val compounds: List<FuriganaStringCompound>) {

    operator fun plus(string: String): FuriganaString = FuriganaString(compounds.plus(FuriganaStringCompound(string)))
}

@Serializable
data class FuriganaStringCompound(val text: String, val annotation: String? = null)

class FuriganaStringBuilder {

    private val list = mutableListOf<FuriganaStringCompound>()

    fun append(character: String, annotation: String? = null) = list.add(FuriganaStringCompound(character, annotation))

    fun append(furiganaString: FuriganaString) {
        list.addAll(furiganaString.compounds)
    }

    fun build() = FuriganaString(list)
}

fun buildFuriganaString(scope: FuriganaStringBuilder.() -> Unit): FuriganaString {
    val builder = FuriganaStringBuilder()
    builder.scope()
    return builder.build()
}

private const val ENCODED_SYMBOL = "◯"
fun FuriganaString.withEncodedText(text: String): FuriganaString = FuriganaString(
    compounds = compounds.map {
        FuriganaStringCompound(
            text = it.text.replace(text, ENCODED_SYMBOL),
            annotation = it.annotation?.replace(text, ENCODED_SYMBOL),
        )
    },
)

fun FuriganaString.withEmptyFurigana(): FuriganaString = FuriganaString(
    compounds.map { it.copy(annotation = it.annotation?.let { "" }) },
)

fun FuriganaString.withoutAnnotations(): String = compounds.joinToString("") { it.text }

fun String.toFurigana() = buildFuriganaString { append(this@toFurigana) }
