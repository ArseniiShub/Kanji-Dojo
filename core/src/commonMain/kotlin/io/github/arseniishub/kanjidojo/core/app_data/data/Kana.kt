package io.github.arseniishub.kanjidojo.core.app_data.data

/**
 * Converts full-width katakana to hiragana so the two scripts are interchangeable
 * when matching (e.g. "エビ" becomes "えび").
 *
 * Katakana U+30A1-U+30F6 sit exactly 0x60 above their hiragana counterparts
 * U+3041-U+3096 (verified across the whole range), so a single offset pass is enough.
 * The long vowel mark ー (U+30FC) and the middle dot ・ (U+30FB) are outside the
 * range and pass through unchanged — they still match themselves on the other side.
 */
fun String.kanaToHiragana(): String = buildString(length) {
    for (ch in this@kanaToHiragana) {
        append(if (ch in '\u30A1'..'\u30F6') (ch.code - 0x60).toChar() else ch)
    }
}
