package com.kongeskog.inkai

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

sealed interface Block {
    data class Prose(val text: AnnotatedString) : Block
    data class Code(val text: String) : Block
}

private val BOLD = SpanStyle(fontWeight = FontWeight.Bold)
private val MONO = SpanStyle(fontFamily = FontFamily.Monospace)

// Groups: 1 bold, 2 bold, 3 code, 4 emphasis, 5 link text.
private val INLINE = Regex(
    """\*\*(.+?)\*\*|__(.+?)__|`([^`\n]+)`|(?<![\w*])\*(\S(?:[^*\n]*\S)?)\*(?![\w*])|\[([^\]\n]+)]\([^)\s]+\)""",
)
private val HEADING = Regex("""^#{1,6}\s+(.*)$""")
private val BULLET = Regex("""^(\s*)[-*+]\s+(.*)$""")

/** Models send markdown despite being asked not to, so never show the raw markers. */
fun parseReply(text: String): List<Block> {
    val blocks = mutableListOf<Block>()
    val prose = mutableListOf<String>()
    val code = StringBuilder()
    var inCode = false

    fun flushProse() {
        val joined = prose.joinToString("\n").trim('\n')
        prose.clear()
        if (joined.isNotBlank()) blocks += Block.Prose(renderProse(joined))
    }

    text.lines().forEach { line ->
        when {
            line.trimStart().startsWith("```") -> {
                if (inCode) {
                    blocks += Block.Code(code.toString().trimEnd('\n'))
                    code.clear()
                } else {
                    flushProse()
                }
                inCode = !inCode
            }
            inCode -> code.append(line).append('\n')
            else -> prose += line
        }
    }
    if (inCode) blocks += Block.Code(code.toString().trimEnd('\n'))
    flushProse()
    return blocks
}

private fun renderProse(text: String) = buildAnnotatedString {
    text.lines().forEachIndexed { i, raw ->
        if (i > 0) append('\n')
        val heading = HEADING.find(raw)
        if (heading != null) {
            withStyle(BOLD) { appendInline(heading.groupValues[1]) }
        } else {
            val bullet = BULLET.find(raw)
            appendInline(if (bullet != null) "${bullet.groupValues[1]}• ${bullet.groupValues[2]}" else raw)
        }
    }
}

private fun AnnotatedString.Builder.appendInline(line: String) {
    var at = 0
    INLINE.findAll(line).forEach { m ->
        append(line.substring(at, m.range.first))
        val (b1, b2, mono, emphasis, link) = m.destructured
        when {
            b1.isNotEmpty() || b2.isNotEmpty() -> withStyle(BOLD) { append(b1 + b2) }
            mono.isNotEmpty() -> withStyle(MONO) { append(mono) }
            emphasis.isNotEmpty() -> withStyle(BOLD) { append(emphasis) } // no italics on e-ink
            else -> append(link)
        }
        at = m.range.last + 1
    }
    append(line.substring(at))
}
