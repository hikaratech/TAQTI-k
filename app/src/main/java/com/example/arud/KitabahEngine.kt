package com.example.arud

object KitabahEngine {
    const val FA = '\u064E' // َ
    const val DA = '\u064F' // ُ
    const val KA = '\u0650' // ِ
    const val SU = '\u0652' // ْ
    const val SH = '\u0651' // ّ
    const val DAG = '\u0670' // ٰ
    const val HZB = '\u0655' // ٕ

    private val TWN = mapOf('\u064B' to "a", '\u064C' to "u", '\u064D' to "i")
    private val VOWC = mapOf(FA to "a", DA to "u", KA to "i")
    private const val PFX = "وفبكلت"

    private val VMARK = mapOf(
        "a" to FA.toString(),
        "u" to DA.toString(),
        "i" to KA.toString(),
        "0" to SU.toString(),
        "?" to "",
        "M" to SU.toString(),
        "O" to SU.toString()
    )

    private val SPEC = mapOf(
        "هذا" to 0,
        "هذه" to 0,
        "هذان" to 0,
        "هذين" to 0,
        "ذلك" to 0,
        "ذلكم" to 0,
        "ذلكما" to 0,
        "لكن" to 0,
        "هؤلاء" to 0,
        "هكذا" to 0,
        "الرحمن" to 3
    )

    private val QURANIC_ZERO_REGEX = Regex("[ء-ي][ً-ٰٟۖ-ۭ]*۟[ً-ٰٟۖ-ۭ]*")
    private val STRIP_EXTRAS_REGEX = Regex("[ٓٔۖ-ۤۧ-ۭ]")
    private val NON_ARABIC_REGEX = Regex("[^ء-يً-ْٰٕ\\s]")
    private val VOWEL_MARKS_REGEX = Regex("[َُِ]")
    private val TANWIN_MARKS_REGEX = Regex("[ًٌٍ]")
    private val ALEF_VARIANTS_REGEX = Regex("[أإآ]")

    fun isArabicLetter(c: Char): Boolean = c in 'ء'..'ي'

    fun normalizeInput(text: String): String {
        var t = text.replace("ـ", "")
        t = t.replace(QURANIC_ZERO_REGEX, "")
        t = t.replace("آ", "آ")
        t = t.replace('ٱ', 'ا').replace('ی', 'ي').replace('ک', 'ك').replace('ۀ', 'ة')
        t = t.replace('ۡ', SU).replace('ۥ', 'و').replace('ۦ', 'ي')
            .replace("\u0656", "${KA}ي").replace("\u0657", "${DA}و")
        t = t.replace(STRIP_EXTRAS_REGEX, "")
        t = t.replace(NON_ARABIC_REGEX, " ")
        return t
    }

    fun parseWord(word: String): List<CharUnit> {
        val units = mutableListOf<CharUnit>()
        var i = 0
        while (i < word.length) {
            val c = word[i]
            if (isArabicLetter(c)) {
                val m = StringBuilder()
                var j = i + 1
                while (j < word.length && !isArabicLetter(word[j])) {
                    m.append(word[j])
                    j++
                }
                units.add(CharUnit(c.toString(), m.toString()))
                i = j
            } else {
                i++
            }
        }
        return units
    }

    private fun hasVow(u: CharUnit): Boolean = VOWEL_MARKS_REGEX.containsMatchIn(u.m)
    private fun hasTw(u: CharUnit): Boolean = TANWIN_MARKS_REGEX.containsMatchIn(u.m)

    private data class Marks(
        val v: String?,
        val shd: Boolean,
        val suk: Boolean,
        val tw: String?,
        val dag: Boolean
    )

    private fun marksOf(u: CharUnit): Marks {
        var v: String? = null
        var tw: String? = null
        var shd = false
        var suk = false
        var dag = false
        for (x in u.m) {
            when {
                VOWC.containsKey(x) -> v = VOWC[x]
                TWN.containsKey(x) -> tw = TWN[x]
                x == SH -> shd = true
                x == SU -> suk = true
                x == DAG -> dag = true
            }
        }
        return Marks(v, shd, suk, tw, dag)
    }

    private fun applySpecials(units: List<CharUnit>): List<CharUnit> {
        val sk = units.joinToString("") { it.c }.replace(ALEF_VARIANTS_REGEX, "ا")
        if (units.any { it.m.contains(DAG) }) return units
        for ((key, pos) in SPEC) {
            val off = when {
                sk == key -> 0
                sk.length == key.length + 1 && PFX.contains(sk[0]) && sk.substring(1) == key -> 1
                sk.length == key.length + 2 && "وف".contains(sk[0]) && "بكل".contains(sk[1]) && sk.substring(2) == key -> 2
                else -> -1
            }
            if (off >= 0) {
                val at = off + pos
                val out = units.subList(0, at + 1).toMutableList()
                out.add(CharUnit("ا", ""))
                out.addAll(units.subList(at + 1, units.size))
                return out
            }
        }
        return units
    }

    private fun convWord(rawUnits: List<CharUnit>): List<KitabahItem> {
        var units = rawUnits
        val sk = units.joinToString("") { it.c }
        val skp = if (sk.length > 4 && PFX.contains(sk[0])) sk.substring(1) else sk
        val skpn = skp.replace(ALEF_VARIANTS_REGEX, "ا")

        if (skpn in listOf("مائة", "مائتين", "مائتان")) {
            val idx = sk.length - skp.length + 1
            units = units.filterIndexed { k, u -> !(u.c == "ا" && k == idx) }
        }
        if (skpn in listOf("اولئك", "اولاء", "اولي", "اولو", "اولات") || sk in listOf("اولئك", "أولئك", "اولاء", "أولاء")) {
            val ofs = sk.length - skp.length
            val hadDag = units.any { it.m.contains(DAG) }
            units = units.filterIndexed { k, u -> !(u.c == "و" && k == ofs + 1) }
            if ((skpn == "اولئك" || sk == "اولئك" || sk == "أولئك") && !hadDag) {
                val foundLi = (ofs + 1 until units.size).firstOrNull { units[it].c == "ل" } ?: -1
                if (foundLi >= 0) {
                    units = units.subList(0, foundLi + 1) + CharUnit("ا", "") + units.subList(foundLi + 1, units.size)
                }
            }
        }
        if (sk in listOf("اولي", "أولي", "اولو", "أولو")) {
            units = units.filterIndexed { k, u -> !(u.c == "و" && k == 1) }
        }

        val n = units.size
        var art: Int? = null
        for (k in 0 until minOf(3, n - 1)) {
            if (k == 1 && !PFX.contains(units[0].c)) continue
            if (k == 2 && !("وف".contains(units[0].c) && "بكل".contains(units[1].c) && hasVow(units[1]))) continue
            if (units[k].c == "ا" && units[k].m.isEmpty() && k + 1 < n && units[k + 1].c == "ل" && !hasVow(units[k + 1]) && !hasTw(units[k + 1])) {
                art = k
                break
            }
        }

        var wasl: Int? = null
        if (art == null && n > 1 && units[0].c == "ا" && units[0].m.isEmpty() && (units[1].m.contains(SU) || units[1].m.contains(SH))) {
            wasl = 0
        }

        var drop: Int? = null
        if (art == null && wasl == null && n > 2 && PFX.contains(units[0].c) && hasVow(units[0]) && units[1].c == "ا" && units[1].m.isEmpty()) {
            val u2 = units[2]
            if ("وف".contains(units[0].c) && (u2.m.contains(SU) || u2.m.contains(SH))) drop = 1
            else if ("وف".contains(units[0].c) && u2.m.isEmpty() && !"اويىء".contains(u2.c) && n > 3 && hasVow(units[3])) drop = 1
            else if (u2.c == "ل" && u2.m.contains(SH)) drop = 1
        }

        val seq = mutableListOf<KitabahItem>()
        var i = 0
        while (i < n) {
            val u = units[i]
            val c = u.c
            val mk = marksOf(u)
            if (drop != null && i == drop) {
                i++
                continue
            }
            if (art != null && i == art) {
                if (i == 0) seq.add(KitabahItem("WASL", "M"))
                i++
                val lu = units[i]
                val lm = marksOf(lu)
                val nxt = if (i + 1 < n) units[i + 1] else null
                if (!lm.shd && nxt != null && nxt.m.contains(SH) && lu.m.isEmpty()) {
                    i++
                    continue
                }
                if (!lm.shd && lu.m.isEmpty() && nxt == null) {
                    i++
                    continue
                }
                continue
            }
            if (wasl != null && i == wasl) {
                val third = if (n > 2) units[2] else null
                val wv = if (third != null && third.m.contains(DA)) "u" else "i"
                seq.add(KitabahItem("WASL", wv))
                i++
                continue
            }
            if (c == "ل" && u.m.isEmpty() && i + 1 < n && units[i + 1].m.contains(SH) && i > 0) {
                i++
                continue
            }
            if (c == "ا" && u.m.isEmpty() && i == n - 1 && i > 0 && units[i - 1].c == "و" && (units[i - 1].m.contains(SU) || !VOWEL_MARKS_REGEX.containsMatchIn(units[i - 1].m))) {
                i++
                continue
            }
            if ("اى".contains(c) && u.m.isEmpty() && i > 0 && units[i - 1].m.contains('ً')) {
                i++
                continue
            }
            if (c == "آ") {
                seq.add(KitabahItem("ا", "a"))
                seq.add(KitabahItem("ا", "0"))
                i++
                continue
            }
            if (c == "ا" && mk.dag && mk.v == null && mk.tw == null && i == 0) {
                seq.add(KitabahItem("ا", "a"))
                seq.add(KitabahItem("ا", "0"))
                i++
                continue
            }
            if ("ىي".contains(c) && u.m.isEmpty() && i == n - 1 && i > 0 && units[i - 1].m.contains(DAG)) {
                i++
                continue
            }
            if ("ىي".contains(c) && mk.dag && i == n - 1 && mk.tw == null) {
                seq.add(KitabahItem("ا", "M"))
                i++
                continue
            }
            if (c == "ى" && u.m.isEmpty() && i == n - 1 && i > 0 && units[i - 1].m.contains(FA) && !units[i - 1].m.contains(SU)) {
                seq.add(KitabahItem("ا", "M"))
                i++
                continue
            }
            var ch = c
            var tm = false
            if (ch == "ة") {
                ch = "ت"
                tm = true
            }
            if ("ىي".contains(c) && u.m.contains(HZB)) ch = "ئ"
            if (ch == "ى") ch = "ي"
            var vv = mk.tw ?: mk.v
            if (mk.dag && vv == null && !mk.suk && mk.tw == null) vv = "a"
            val twVal = mk.tw
            if (mk.shd) {
                seq.add(KitabahItem(ch, "0"))
                seq.add(KitabahItem(ch, vv ?: "?"))
                if (twVal != null) seq.add(KitabahItem("ن", "0"))
            } else if (twVal != null) {
                seq.add(KitabahItem(ch, twVal, tm = tm))
                seq.add(KitabahItem("ن", "0", tw = true))
            } else {
                when {
                    vv != null -> seq.add(KitabahItem(ch, vv, tm = tm))
                    mk.suk -> seq.add(KitabahItem(ch, "0"))
                    else -> seq.add(KitabahItem(ch, "M"))
                }
            }
            if (mk.dag) seq.add(KitabahItem("ا", "M"))
            i++
        }

        val seq2 = mutableListOf<KitabahItem>()
        for (k in seq.indices) {
            seq2.add(seq[k])
            if (seq[k].c == "ل" && seq[k].v == "a" && k >= 1 && seq[k - 1].c == "ل" && seq[k - 1].v == "0" && k + 1 < seq.size && seq[k + 1].c == "ه" && sk.replace("ا", "").takeLast(3) == "لله") {
                seq2.add(KitabahItem("ا", "M"))
            }
        }
        return seq2
    }

    private fun genRaw(text: String, sepStart: Set<Int> = emptySet()): List<MutableList<KitabahItem>> {
        val words = normalizeInput(text).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val seqs = mutableListOf<List<KitabahItem>>()
        for (w in words) {
            var units = parseWord(w)
            if (units.isEmpty()) continue
            units = applySpecials(units)
            seqs.add(convWord(units))
        }
        val finalList = mutableListOf<MutableList<KitabahItem>>()
        seqs.forEachIndexed { wi, s0 ->
            var s = s0.map { it.copy() }.toMutableList()
            if (s.isNotEmpty() && s[0].c == "WASL") {
                if (wi == 0 || sepStart.contains(wi)) {
                    val existingV = s[0].v
                    s[0] = KitabahItem("ا", if (existingV == "M") "a" else existingV)
                } else {
                    s = s.drop(1).toMutableList()
                    val pw = finalList.lastOrNull()
                    if (pw != null && pw.size >= 2) {
                        val lastItem = pw[pw.size - 1]
                        if (lastItem.c == "ن" && lastItem.v == "0" && s.isNotEmpty() && s[0].v == "0" && "aui".contains(pw[pw.size - 2].v)) {
                            lastItem.v = "i"
                        }
                    }
                }
            }
            if (finalList.isNotEmpty() && s.isNotEmpty() && s[0].v == "0" && s[0].c != "ا") {
                val pw = finalList.last()
                if (pw.isNotEmpty()) {
                    val lastItem = pw.last()
                    if (lastItem.v == "M") {
                        pw.removeAt(pw.lastIndex)
                    } else if (pw.size >= 2 && lastItem.v == "0" && "اويى".contains(lastItem.c) && "aui".contains(pw[pw.size - 2].v)) {
                        pw.removeAt(pw.lastIndex)
                    }
                }
            }
            finalList.add(s)
        }
        return finalList
    }

    private fun resolveWord(w: MutableList<KitabahItem>): MutableList<KitabahItem> {
        w.forEachIndexed { k, it ->
            if (it.v != "M") return@forEachIndexed
            val pv = if (k > 0) w[k - 1].v else null
            val need = when (it.c) {
                "ا" -> "a"
                "و" -> "u"
                "ي" -> "i"
                "ى" -> "i"
                else -> null
            }
            it.v = if (need != null && (pv == need || (it.c == "ا" && pv == "?"))) "0" else "?"
        }
        return w
    }

    fun wordsFromText(text: String, sepStart: Set<Int> = emptySet()): List<MutableList<KitabahItem>> =
        genRaw(text, sepStart).map { resolveWord(it.map { x -> x.copy() }.toMutableList()) }

    fun wordsFromKitabah(text: String): List<MutableList<KitabahItem>> {
        val toks = normalizeInput(text).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return toks.map { t ->
            val w = parseWord(t).map { u ->
                val mk = marksOf(u)
                val v = when {
                    mk.v != null -> mk.v
                    mk.suk -> "0"
                    else -> "M"
                }
                KitabahItem(u.c, v)
            }.toMutableList()
            resolveWord(w)
        }.filter { it.isNotEmpty() }
    }

    fun itemStr(it: KitabahItem): String = it.c + (VMARK[it.v] ?: "")

    fun wordsStr(words: List<List<KitabahItem>>): String =
        words.joinToString(" ") { w -> w.joinToString("") { itemStr(it) } }

    fun symOf(v: String): String = when (v) {
        "a", "u", "i" -> "1"
        "0" -> "0"
        "?" -> "?"
        else -> "O"
    }

    fun addSilah(wordsAll: List<MutableList<KitabahItem>>, nS: Int) {
        wordsAll.forEachIndexed { wi, w ->
            if (wi == wordsAll.size - 1 || (nS > 0 && wi == nS - 1)) return@forEachIndexed
            if (w.size < 2) return@forEachIndexed
            val last = w[w.size - 1]
            val prev = w[w.size - 2]
            val nx = wordsAll[wi + 1].firstOrNull() ?: return@forEachIndexed
            if (last.c == "ه" && (last.v == "u" || last.v == "i") && !last.tm && "aui".contains(prev.v) && "aui?".contains(nx.v)) {
                w.add(KitabahItem(if (last.v == "u") "و" else "ي", "O", silah = true))
            }
        }
    }

    data class EndVariant(
        val w: List<List<KitabahItem>>,
        val lab: String,
        val cost: Double,
        val asS: Boolean = false
    )

    fun endVariants(words: List<List<KitabahItem>>, role: String): List<EndVariant> {
        val out = mutableListOf(EndVariant(words, "asis", 0.0))
        val last = words.lastOrNull() ?: return out
        val lastItem = last.lastOrNull() ?: return out
        val madOf = mapOf("a" to "ا", "u" to "و", "i" to "ي")
        if (lastItem.tw) {
            val w2 = words.map { it.map { x -> x.copy() }.toMutableList() }.toMutableList()
            val lw = w2.last()
            lw.removeAt(lw.lastIndex)
            if (lw.isNotEmpty()) {
                lw.last().v = "0"
                out.add(EndVariant(w2, "waqf", if (role == "a") 0.4 else 0.6))
            }
            if (last.size >= 2 && last[last.size - 2].v == "a") {
                val w3 = words.map { it.map { x -> x.copy() }.toMutableList() }.toMutableList()
                val l3 = w3.last()
                l3[l3.lastIndex] = KitabahItem("ا", "0")
                out.add(EndVariant(w3, "alif", if (role == "a") 0.3 else 0.7))
            }
        } else if ("aui".contains(lastItem.v)) {
            val w2 = words.map { it.map { x -> x.copy() }.toMutableList() }.toMutableList()
            val l2 = w2.last()
            l2.add(KitabahItem(madOf[lastItem.v] ?: "ا", "0", ith = true))
            out.add(EndVariant(w2, "itlaq", if (role == "a") -0.0001 else 0.8))

            val w3 = words.map { it.map { x -> x.copy() }.toMutableList() }.toMutableList()
            val l3 = w3.last()
            val x = l3.last()
            l3[l3.lastIndex] = x.copy(c = if (x.tm) "ه" else x.c, v = "0")
            out.add(EndVariant(w3, "waqf", if (role == "a") 0.4 else 0.6))
        }
        if (role == "a") out.sortBy { it.cost }
        return out
    }
}
