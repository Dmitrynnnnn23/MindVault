package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhiteAccent

/**
 * Offline native LaTeX / math expression AST and compiler for instant formula rendering.
 */
sealed interface MathNode {
    data class RowGroup(val children: List<MathNode>) : MathNode
    data class Symbol(
        val text: String,
        val italic: Boolean = false,
        val bold: Boolean = false,
        val isAccentColor: Boolean = false
    ) : MathNode

    data class Fraction(val numerator: MathNode, val denominator: MathNode) : MathNode
    data class Sqrt(val radicand: MathNode, val degree: MathNode? = null) : MathNode
    data class Script(val base: MathNode, val sub: MathNode?, val sup: MathNode?) : MathNode
    data class BigOp(val symbol: String, val lower: MathNode?, val upper: MathNode?) : MathNode
    data class Accent(val base: MathNode, val mark: String) : MathNode
}

object MathFormulaCompiler {
    private val symbolMap = mapOf(
        // Greek lowercase
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ",
        "epsilon" to "ε", "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η",
        "theta" to "θ", "vartheta" to "ϑ", "iota" to "ι", "kappa" to "κ",
        "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ",
        "pi" to "π", "varpi" to "ϖ", "rho" to "ρ", "sigma" to "σ",
        "tau" to "τ", "upsilon" to "υ", "phi" to "φ", "varphi" to "ϕ",
        "chi" to "χ", "psi" to "ψ", "omega" to "ω",
        // Greek uppercase
        "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ",
        "Xi" to "Ξ", "Pi" to "Π", "Sigma" to "Σ", "Upsilon" to "Υ",
        "Phi" to "Φ", "Psi" to "Ψ", "Omega" to "Ω",
        // Operators & relations
        "pm" to "±", "mp" to "∓", "times" to "×", "cdot" to "·", "div" to "÷",
        "ast" to "∗", "star" to "⋆", "circ" to "∘", "bullet" to "•",
        "le" to "≤", "leq" to "≤", "ge" to "≥", "geq" to "≥",
        "ne" to "≠", "neq" to "≠", "approx" to "≈", "equiv" to "≡",
        "sim" to "∼", "simeq" to "≃", "cong" to "≅", "propto" to "∝",
        "ll" to "≪", "gg" to "≫",
        // Arrows
        "to" to "→", "rightarrow" to "→", "leftarrow" to "←",
        "leftrightarrow" to "↔", "Rightarrow" to "⇒", "Leftarrow" to "⇐",
        "Leftrightarrow" to "⇔", "iff" to "⟺", "implies" to "⟹",
        "mapsto" to "↦", "uparrow" to "↑", "downarrow" to "↓",
        // Sets & logic
        "in" to "∈", "notin" to "∉", "ni" to "∋", "subset" to "⊂",
        "subseteq" to "⊆", "supset" to "⊃", "supseteq" to "⊇",
        "cup" to "∪", "cap" to "∩", "emptyset" to "∅", "varnothing" to "∅",
        "forall" to "∀", "exists" to "∃", "neg" to "¬", "lnot" to "¬",
        "land" to "∧", "lor" to "∨", "wedge" to "∧", "vee" to "∨",
        // Calculus & misc
        "infty" to "∞", "partial" to "∂", "nabla" to "∇", "hbar" to "ℏ",
        "ell" to "ℓ", "Re" to "ℜ", "Im" to "ℑ", "aleph" to "ℵ",
        "ldots" to "…", "dots" to "…", "cdots" to "⋯", "vdots" to "⋮",
        "angle" to "∠", "perp" to "⊥", "parallel" to "∥", "degree" to "°",
        "therefore" to "∴", "because" to "∵", "oplus" to "⊕", "otimes" to "⊗",
        "langle" to "⟨", "rangle" to "⟩", "lceil" to "⌈", "rceil" to "⌉",
        "lfloor" to "⌊", "rfloor" to "⌋", "quad" to "  ", "qquad" to "    ",
        "," to " ", ";" to " ", "!" to ""
    )

    private val functionNames = setOf(
        "sin", "cos", "tan", "cot", "sec", "csc", "arcsin", "arccos", "arctan",
        "sinh", "cosh", "tanh", "log", "ln", "exp", "max", "min", "sup", "inf",
        "arg", "argmax", "argmin", "det", "dim", "gcd", "ker", "Pr", "deg", "mod"
    )

    private val bigOps = mapOf(
        "sum" to "∑",
        "prod" to "∏",
        "int" to "∫",
        "iint" to "∬",
        "oint" to "∮",
        "bigcup" to "⋃",
        "bigcap" to "⋂",
        "lim" to "lim"
    )

    private val blackboardMap = mapOf(
        'R' to "ℝ", 'N' to "ℕ", 'Z' to "ℤ", 'Q' to "ℚ",
        'C' to "ℂ", 'E' to "𝔼", 'P' to "ℙ", 'F' to "𝔽", 'H' to "ℍ"
    )

    private val accents = mapOf(
        "hat" to "^",
        "bar" to "¯",
        "overline" to "¯",
        "vec" to "→",
        "tilde" to "~",
        "dot" to "·"
    )

    fun parse(latex: String): MathNode {
        val parser = Parser(latex.trim())
        return parser.parseExpression()
    }

    /**
     * Extracts all formulas inside $$...$$ or $...$ from a note text for live auto-compilation preview.
     */
    fun extractFormulas(text: String): List<String> {
        val results = mutableListOf<String>()
        val regex = Regex("""\$\$(.+?)\$\$|\$([^$\n]+?)\$""", RegexOption.DOT_MATCHES_ALL)
        regex.findAll(text).forEach { match ->
            val expr = (match.groupValues[1].ifBlank { match.groupValues[2] }).trim()
            if (expr.isNotEmpty()) results.add(expr)
        }
        return results
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun parseExpression(stopChar: Char? = null): MathNode {
            val items = mutableListOf<MathNode>()
            while (pos < input.length) {
                val ch = input[pos]
                if (stopChar != null && ch == stopChar) {
                    pos++
                    break
                }
                if (ch.isWhitespace()) {
                    pos++
                    continue
                }
                val atom = parseAtom() ?: continue
                val withScripts = attachScripts(atom)
                items.add(withScripts)
            }
            return when (items.size) {
                0 -> MathNode.Symbol("")
                1 -> items.first()
                else -> MathNode.RowGroup(items)
            }
        }

        private fun parseAtom(): MathNode? {
            skipSpaces()
            if (pos >= input.length) return null
            val ch = input[pos]
            return when (ch) {
                '{' -> {
                    pos++
                    parseExpression(stopChar = '}')
                }
                '\\' -> parseCommand()
                '+', '-', '=', '<', '>' -> {
                    pos++
                    val display = if (ch == '-') "−" else ch.toString()
                    MathNode.Symbol(" $display ")
                }
                ',' -> {
                    pos++
                    MathNode.Symbol(", ")
                }
                '(', ')', '[', ']', '|', '/', ':', '!', '\'' -> {
                    pos++
                    MathNode.Symbol(ch.toString())
                }
                else -> {
                    if (ch.isDigit()) {
                        val start = pos
                        while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                        MathNode.Symbol(input.substring(start, pos))
                    } else if (ch.isLetter()) {
                        pos++
                        MathNode.Symbol(ch.toString(), italic = true)
                    } else {
                        pos++
                        MathNode.Symbol(ch.toString())
                    }
                }
            }
        }

        private fun parseCommand(): MathNode? {
            pos++ // skip '\'
            if (pos >= input.length) return null
            val first = input[pos]
            if (!first.isLetter()) {
                pos++
                val sym = symbolMap[first.toString()] ?: first.toString()
                return MathNode.Symbol(sym)
            }
            val start = pos
            while (pos < input.length && input[pos].isLetter()) pos++
            val cmd = input.substring(start, pos)

            return when (cmd) {
                "frac", "dfrac", "tfrac" -> {
                    val num = parseGroupOrAtom()
                    val den = parseGroupOrAtom()
                    MathNode.Fraction(num, den)
                }
                "sqrt" -> {
                    skipSpaces()
                    val degree = if (pos < input.length && input[pos] == '[') {
                        pos++
                        parseExpression(stopChar = ']')
                    } else null
                    val radicand = parseGroupOrAtom()
                    MathNode.Sqrt(radicand, degree)
                }
                "left", "right" -> {
                    skipSpaces()
                    if (pos < input.length) {
                        val delim = input[pos]
                        if (delim == '.') {
                            pos++
                            null
                        } else if (delim == '\\') {
                            parseCommand()
                        } else {
                            pos++
                            MathNode.Symbol(delim.toString())
                        }
                    } else null
                }
                "text", "mathrm", "operatorname" -> {
                    val raw = parseRawGroupText()
                    MathNode.Symbol(raw, italic = false)
                }
                "mathbf", "textbf", "boldsymbol" -> {
                    val raw = parseRawGroupText()
                    MathNode.Symbol(raw, italic = false, bold = true)
                }
                "mathbb" -> {
                    val raw = parseRawGroupText()
                    val mapped = raw.map { blackboardMap[it] ?: it.toString() }.joinToString("")
                    MathNode.Symbol(mapped, bold = true, isAccentColor = true)
                }
                in accents -> {
                    val base = parseGroupOrAtom()
                    MathNode.Accent(base, accents[cmd] ?: "^")
                }
                in bigOps -> {
                    val sym = bigOps[cmd] ?: cmd
                    var lower: MathNode? = null
                    var upper: MathNode? = null
                    while (true) {
                        skipSpaces()
                        if (pos >= input.length) break
                        when (input[pos]) {
                            '_' -> {
                                pos++
                                lower = parseGroupOrAtom()
                            }
                            '^' -> {
                                pos++
                                upper = parseGroupOrAtom()
                            }
                            else -> return MathNode.BigOp(sym, lower, upper)
                        }
                    }
                    MathNode.BigOp(sym, lower, upper)
                }
                in functionNames -> MathNode.Symbol(cmd, italic = false)
                in symbolMap -> {
                    val mapped = symbolMap[cmd] ?: cmd
                    val padded = if (mapped in setOf("±", "∓", "×", "·", "÷", "≤", "≥", "≠", "≈", "≡", "→", "←", "↔", "⇒", "⇔", "∈", "∉", "⊂", "⊆", "∪", "∩")) {
                        " $mapped "
                    } else mapped
                    MathNode.Symbol(padded)
                }
                else -> MathNode.Symbol(cmd)
            }
        }

        private fun attachScripts(base: MathNode): MathNode {
            if (base is MathNode.BigOp) return base
            var sub: MathNode? = null
            var sup: MathNode? = null
            while (true) {
                skipSpaces()
                if (pos >= input.length) break
                when (input[pos]) {
                    '_' -> {
                        pos++
                        sub = parseGroupOrAtom()
                    }
                    '^' -> {
                        pos++
                        sup = parseGroupOrAtom()
                    }
                    else -> break
                }
            }
            return if (sub != null || sup != null) {
                MathNode.Script(base, sub, sup)
            } else {
                base
            }
        }

        private fun parseGroupOrAtom(): MathNode {
            skipSpaces()
            if (pos >= input.length) return MathNode.Symbol("")
            return if (input[pos] == '{') {
                pos++
                parseExpression(stopChar = '}')
            } else {
                parseAtom() ?: MathNode.Symbol("")
            }
        }

        private fun parseRawGroupText(): String {
            skipSpaces()
            if (pos >= input.length) return ""
            return if (input[pos] == '{') {
                pos++
                val start = pos
                var depth = 1
                while (pos < input.length && depth > 0) {
                    when (input[pos]) {
                        '{' -> depth++
                        '}' -> depth--
                    }
                    pos++
                }
                input.substring(start, (pos - 1).coerceAtLeast(start))
            } else {
                val c = input[pos]
                pos++
                c.toString()
            }
        }

        private fun skipSpaces() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }
    }
}

/**
 * Renders a compiled LaTeX expression natively with stacked fractions, radical signs,
 * big operator limits, subscripts, and superscripts.
 */
@Composable
fun CompiledMathFormula(
    latex: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    color: Color = TextPrimary
) {
    val ast = remember(latex) { MathFormulaCompiler.parse(latex) }
    Box(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        contentAlignment = Alignment.CenterStart
    ) {
        RenderMathNode(node = ast, fontSize = fontSize, color = color)
    }
}

@Composable
private fun RenderMathNode(
    node: MathNode,
    fontSize: TextUnit,
    color: Color
) {
    when (node) {
        is MathNode.RowGroup -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                node.children.forEach { child ->
                    RenderMathNode(node = child, fontSize = fontSize, color = color)
                }
            }
        }
        is MathNode.Symbol -> {
            if (node.text.isNotEmpty()) {
                Text(
                    text = node.text,
                    fontSize = fontSize,
                    lineHeight = (fontSize.value * 1.25f).sp,
                    fontStyle = if (node.italic) FontStyle.Italic else FontStyle.Normal,
                    fontWeight = if (node.bold) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (node.isAccentColor) CyanAccent else color,
                    softWrap = false
                )
            }
        }
        is MathNode.Fraction -> {
            val childSize = (fontSize.value * 0.80f).coerceAtLeast(10f).sp
            Column(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .width(IntrinsicSize.Max),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RenderMathNode(node = node.numerator, fontSize = childSize, color = color)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.1.dp)
                        .background(color.copy(alpha = 0.85f))
                )
                Box(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RenderMathNode(node = node.denominator, fontSize = childSize, color = color)
                }
            }
        }
        is MathNode.Sqrt -> {
            val degSize = (fontSize.value * 0.62f).coerceAtLeast(9f).sp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                if (node.degree != null) {
                    Box(modifier = Modifier.offset(x = 3.dp, y = (-5).dp)) {
                        RenderMathNode(node = node.degree, fontSize = degSize, color = color)
                    }
                }
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(12.dp)
                            .fillMaxHeight()
                    ) {
                        val path = Path().apply {
                            moveTo(1f, size.height * 0.56f)
                            lineTo(size.width * 0.36f, size.height * 0.52f)
                            lineTo(size.width * 0.62f, size.height * 0.92f)
                            lineTo(size.width, 1.5f)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(
                                width = 2.2f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                    Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.2.dp)
                                .background(color.copy(alpha = 0.9f))
                        )
                        Box(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                            RenderMathNode(node = node.radicand, fontSize = fontSize, color = color)
                        }
                    }
                }
            }
        }
        is MathNode.Script -> {
            val scriptSize = (fontSize.value * 0.70f).coerceAtLeast(9.5f).sp
            Row(verticalAlignment = Alignment.CenterVertically) {
                RenderMathNode(node = node.base, fontSize = fontSize, color = color)
                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.padding(start = 1.dp)
                ) {
                    if (node.sup != null) {
                        Box(modifier = Modifier.offset(y = (-4).dp)) {
                            RenderMathNode(node = node.sup, fontSize = scriptSize, color = color)
                        }
                    }
                    if (node.sub != null) {
                        Box(modifier = Modifier.offset(y = if (node.sup == null) 4.dp else 1.dp)) {
                            RenderMathNode(node = node.sub, fontSize = scriptSize, color = color)
                        }
                    }
                }
            }
        }
        is MathNode.BigOp -> {
            val limitSize = (fontSize.value * 0.66f).coerceAtLeast(9.5f).sp
            val opSize = if (node.symbol == "lim") fontSize else (fontSize.value * 1.38f).sp
            Column(
                modifier = Modifier.padding(horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (node.upper != null) {
                    RenderMathNode(node = node.upper, fontSize = limitSize, color = color)
                }
                Text(
                    text = node.symbol,
                    fontSize = opSize,
                    lineHeight = (opSize.value * 1.05f).sp,
                    color = CyanAccent,
                    fontWeight = FontWeight.Normal,
                    softWrap = false
                )
                if (node.lower != null) {
                    RenderMathNode(node = node.lower, fontSize = limitSize, color = color)
                }
            }
        }
        is MathNode.Accent -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = node.mark,
                    fontSize = (fontSize.value * 0.72f).coerceAtLeast(9f).sp,
                    lineHeight = (fontSize.value * 0.65f).sp,
                    color = CyanAccent,
                    modifier = Modifier.offset(y = 3.dp)
                )
                RenderMathNode(node = node.base, fontSize = fontSize, color = color)
            }
        }
    }
}

private sealed interface InlineSegment {
    data class Plain(val text: String) : InlineSegment
    data class InlineFormula(val latex: String) : InlineSegment
}

private fun parseInlineSegments(line: String): List<InlineSegment> {
    val segments = mutableListOf<InlineSegment>()
    val regex = Regex("""\$([^$\n]+?)\$""")
    var lastIdx = 0
    regex.findAll(line).forEach { match ->
        if (match.range.first > lastIdx) {
            segments.add(InlineSegment.Plain(line.substring(lastIdx, match.range.first)))
        }
        segments.add(InlineSegment.InlineFormula(match.groupValues[1].trim()))
        lastIdx = match.range.last + 1
    }
    if (lastIdx < line.length) {
        segments.add(InlineSegment.Plain(line.substring(lastIdx)))
    }
    return segments
}

/**
 * Renders rich note text with:
 * - Hierarchical notes bullets & nested sub-points (•, ◦, ▪, -, *, 1.)
 * - Block compiled LaTeX formulas ($$ ... $$)
 * - Inline compiled LaTeX formulas ($ ... $)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RichNoteContent(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = TextPrimary,
    maxBlocksToShow: Int = Int.MAX_VALUE
) {
    val parsedLines = remember(text) {
        splitIntoRichElements(text)
    }
    val visible = remember(parsedLines, maxBlocksToShow) {
        if (parsedLines.size > maxBlocksToShow) parsedLines.take(maxBlocksToShow) else parsedLines
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        visible.forEach { elem ->
            when (elem) {
                is RichElement.BlockFormula -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF070D19),
                        border = BorderStroke(0.75.dp, CyanAccent.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CompiledMathFormula(
                                latex = elem.latex,
                                fontSize = 16.sp,
                                color = WhiteAccent
                            )
                        }
                    }
                }
                is RichElement.TextLine -> {
                    val indentDp = (elem.indentLevel * 18).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indentDp),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (elem.bulletMarker != null) {
                            Text(
                                text = elem.bulletMarker,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (elem.indentLevel == 0) CyanAccent else TextSecondary,
                                modifier = Modifier
                                    .widthIn(min = 18.dp)
                                    .padding(end = 6.dp)
                            )
                        }
                        val segments = remember(elem.content) { parseInlineSegments(elem.content) }
                        val hasFormula = remember(segments) {
                            segments.any { it is InlineSegment.InlineFormula }
                        }
                        if (!hasFormula) {
                            Text(
                                text = elem.content,
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                segments.forEach { seg ->
                                    when (seg) {
                                        is InlineSegment.Plain -> {
                                            if (seg.text.isNotEmpty()) {
                                                Text(
                                                    text = seg.text,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = textColor
                                                )
                                            }
                                        }
                                        is InlineSegment.InlineFormula -> {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFF070D19),
                                                border = BorderStroke(0.5.dp, DividerHairline)
                                            ) {
                                                CompiledMathFormula(
                                                    latex = seg.latex,
                                                    fontSize = 14.sp,
                                                    color = WhiteAccent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (parsedLines.size > maxBlocksToShow) {
            Text(
                text = "… ещё ${parsedLines.size - maxBlocksToShow} стр.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

private sealed interface RichElement {
    data class BlockFormula(val latex: String) : RichElement
    data class TextLine(
        val indentLevel: Int,
        val bulletMarker: String?,
        val content: String
    ) : RichElement
}

private fun splitIntoRichElements(rawText: String): List<RichElement> {
    val result = mutableListOf<RichElement>()
    val blockRegex = Regex("""\$\$(.+?)\$\$""", RegexOption.DOT_MATCHES_ALL)
    var cursor = 0
    blockRegex.findAll(rawText).forEach { match ->
        if (match.range.first > cursor) {
            parseTextChunkLines(rawText.substring(cursor, match.range.first), result)
        }
        val latex = match.groupValues[1].trim()
        if (latex.isNotEmpty()) {
            result.add(RichElement.BlockFormula(latex))
        }
        cursor = match.range.last + 1
    }
    if (cursor < rawText.length) {
        parseTextChunkLines(rawText.substring(cursor), result)
    }
    return result
}

private fun parseTextChunkLines(chunk: String, out: MutableList<RichElement>) {
    chunk.split("\n").forEach { rawLine ->
        if (rawLine.isBlank()) return@forEach
        val leadingSpaces = rawLine.takeWhile { it == ' ' || it == '\t' }
            .sumOf { if (it == '\t') 4 else 1 }
        val indentLevel = (leadingSpaces / 2).coerceIn(0, 4)
        val trimmed = rawLine.trimStart()
        val numberedMatch = Regex("""^(\d+[.)])\s+(.*)$""").find(trimmed)
        when {
            trimmed.startsWith("• ") -> out.add(
                RichElement.TextLine(indentLevel, "•", trimmed.removePrefix("• "))
            )
            trimmed.startsWith("◦ ") -> out.add(
                RichElement.TextLine(indentLevel.coerceAtLeast(1), "◦", trimmed.removePrefix("◦ "))
            )
            trimmed.startsWith("▪ ") -> out.add(
                RichElement.TextLine(indentLevel.coerceAtLeast(2), "▪", trimmed.removePrefix("▪ "))
            )
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                val marker = when (indentLevel) {
                    0 -> "•"
                    1 -> "◦"
                    else -> "▪"
                }
                out.add(RichElement.TextLine(indentLevel, marker, trimmed.drop(2)))
            }
            numberedMatch != null -> out.add(
                RichElement.TextLine(
                    indentLevel,
                    numberedMatch.groupValues[1],
                    numberedMatch.groupValues[2]
                )
            )
            else -> out.add(RichElement.TextLine(indentLevel, null, trimmed))
        }
    }
}
