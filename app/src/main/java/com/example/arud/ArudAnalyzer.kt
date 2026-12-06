package com.example.arud

import kotlin.math.min

object ArudAnalyzer {
    private val EVN = mapOf(
        "itlaq" to "akhir bait dipanjangkan (iṭlāq)",
        "waqf" to "akhir bait dibaca waqaf (disukunkan)",
        "alif" to "tanwīn fatḥ dibaca alif"
    )
    private const val MADL = "اويى"
    private val SEP_REGEX = Regex("\\s*(?:\\*+|…|\\.{3,}|‖|\\|{1,2})\\s*")

    private val cacheH = mutableMapOf<String, List<List<CompiledFoot>>>()
    private val cacheE = mutableMapOf<String, List<CompiledArud>>()

    private fun hashwOpts(v: BahrVariant, relaxed: Boolean): List<List<CompiledFoot>> {
        return v.feet.dropLast(1).mapIndexed { p, bn ->
            val lists = v.hashw[p].toMutableList()
            if (relaxed) lists.addAll(v.rh)
            val out = mutableListOf<CompiledFoot>()
            val seen = mutableSetOf<String>()
            for (ops in lists) {
                val f = ArudTables.buildForm(bn, ops)
                if (f != null && seen.add(f.bits + f.name)) {
                    out.add(f)
                }
            }
            out
        }
    }

    private fun endForms(v: BahrVariant, relaxed: Boolean): List<CompiledArud> {
        val last = v.feet.last()
        val result = mutableListOf<CompiledArud>()
        for (a in v.arud) {
            data class VarOp(val n: String, val ops: List<String>, val rel: Boolean)
            val variants = mutableListOf(VarOp(a.n, a.ops, false))
            if (relaxed) {
                for (z in v.rz) {
                    if (!a.ops.contains(z)) {
                        variants.add(VarOp("${a.n} + ${ArudTables.OP_META[z]?.pt ?: z}", a.ops + z, true))
                    }
                }
            }
            for (av in variants) {
                val f = ArudTables.buildForm(last, av.ops) ?: continue
                val darbs = mutableListOf<CompiledDarb>()
                for (d in a.darb) {
                    val dv = mutableListOf(VarOp(d.n, d.ops, false))
                    if (relaxed) {
                        for (z in v.rz) {
                            if (!d.ops.contains(z)) {
                                dv.add(VarOp("${d.n} + ${ArudTables.OP_META[z]?.pt ?: z}", d.ops + z, true))
                            }
                        }
                    }
                    for (x in dv) {
                        val g = ArudTables.buildForm(last, x.ops)
                        if (g != null) darbs.add(CompiledDarb(x.n, g, x.rel))
                    }
                }
                result.add(CompiledArud(av.n, f, av.rel, darbs))
            }
        }
        return result
    }

    private fun getHashw(b: BahrDef, v: BahrVariant, relaxed: Boolean): List<List<CompiledFoot>> {
        val k = "${b.id}_${v.key}_$relaxed"
        return cacheH.getOrPut(k) { hashwOpts(v, relaxed) }
    }

    private fun getEnd(b: BahrDef, v: BahrVariant, relaxed: Boolean): List<CompiledArud> {
        val k = "${b.id}_${v.key}_$relaxed"
        return cacheE.getOrPut(k) { endForms(v, relaxed) }
    }

    private data class WalkStep(val p: Int, val used: List<Int>)
    private data class FootStep(val f: CompiledFoot, val start: Int, val end: Int, val used: List<Int>)
    private data class HemiMatch(val path: List<FootStep>, val cost: Int)

    private fun walk(sym: String, p: Int, pat: String, k: Int, used: List<Int>): List<WalkStep> {
        if (k == pat.length) return listOf(WalkStep(p, used))
        if (p >= sym.length) return emptyList()
        val s = sym[p]
        val res = mutableListOf<WalkStep>()
        if (s == 'O') {
            res.addAll(walk(sym, p + 1, pat, k, used))
            if (pat[k] == '0') res.addAll(walk(sym, p + 1, pat, k + 1, used + p))
            return res
        }
        if (s == '?' || s == pat[k]) {
            res.addAll(walk(sym, p + 1, pat, k + 1, used))
        }
        return res
    }

    private fun matchHemi(sym: String, feetOpts: List<List<CompiledFoot>>, cap: Int = 300): HemiMatch? {
        val out = mutableListOf<HemiMatch>()
        fun rec(i: Int, p: Int, path: List<FootStep>, cost: Int) {
            if (out.size >= cap) return
            if (i == feetOpts.size) {
                var q = p
                while (q < sym.length && sym[q] == 'O') q++
                if (q == sym.length) out.add(HemiMatch(path, cost))
                return
            }
            for (f in feetOpts[i]) {
                for (r in walk(sym, p, f.bits, 0, emptyList())) {
                    rec(i + 1, r.p, path + FootStep(f, p, r.p, r.used), cost + f.cost)
                }
            }
        }
        rec(0, 0, emptyList(), 0)
        return out.minByOrNull { it.cost }
    }

    private fun fitBest(sym: String, b: BahrDef, v: BahrVariant, relaxed: Boolean, form: CompiledFoot): HemiMatch? {
        val h = getHashw(b, v, relaxed)
        return matchHemi(sym, h + listOf(listOf(form)))
    }

    private fun flatItems(words: List<List<KitabahItem>>): List<KitabahItem> {
        val list = mutableListOf<KitabahItem>()
        words.forEachIndexed { wi, w ->
            w.forEach { x -> list.add(x.copy(wi = wi)) }
        }
        return list
    }

    private fun symsOfItems(items: List<KitabahItem>): String =
        items.joinToString("") { KitabahEngine.symOf(it.v) }

    private fun wordsTextFromItems(items: List<KitabahItem>, path: List<FootStep>): String {
        val used = mutableSetOf<Int>()
        path.forEach { r -> used.addAll(r.used) }
        val out = StringBuilder()
        var wi = -1
        items.forEachIndexed { i, it ->
            if (it.v == "O" && !used.contains(i)) return@forEachIndexed
            if (wi != -1 && it.wi != wi) out.append(' ')
            wi = it.wi
            out.append(KitabahEngine.itemStr(it))
        }
        return out.toString()
    }

    private fun qafiya(items: List<KitabahItem>, ev: String): QafiyahInfo? {
        val list = items.filter { it.v != "O" }
        if (list.isEmpty()) return null
        val last = list.last()
        var rawi: KitabahItem? = null
        var type = ""
        var wasl: KitabahItem? = null
        when {
            ev == "itlaq" && last.ith && list.size >= 2 -> {
                rawi = list[list.size - 2]
                type = "مطلقة"
                wasl = last
            }
            last.tw && list.size >= 2 -> {
                rawi = list[list.size - 2]
                type = "مقيدة (تنوين)"
            }
            last.v == "0" && MADL.contains(last.c) && list.size >= 2 && "aui".contains(list[list.size - 2].v) -> {
                rawi = last
                type = "مقيدة (حرف مد)"
            }
            else -> {
                rawi = last
                type = "مقيدة"
            }
        }
        val idx = list.indexOf(rawi)
        var rdf: KitabahItem? = null
        var tas: String? = null
        val p1 = if (idx - 1 >= 0) list[idx - 1] else null
        if (p1 != null && p1.v == "0" && MADL.contains(p1.c)) rdf = p1
        val p2 = if (idx - 2 >= 0) list[idx - 2] else null
        if (p2 != null && p2.v == "0" && p2.c == "ا" && p1 != null && "aui".contains(p1.v)) {
            tas = "تأسيس (ألف)"
        }
        return QafiyahInfo(rawi.c, type, wasl?.c, rdf?.c, tas)
    }

    private data class CompSpan(
        val ci: Int,
        val type: String,
        val n: Int,
        val added: Boolean,
        val changed: List<String>
    )

    private fun compsOf(f: CompiledFoot): List<CompSpan> {
        val groups = mutableListOf<Pair<Int, MutableList<FootUnit>>>()
        for (u in f.units) {
            val last = groups.lastOrNull()
            if (last == null || last.first != u.comp) {
                groups.add(u.comp to mutableListOf(u))
            } else {
                last.second.add(u)
            }
        }
        return groups.map { (ci, units) ->
            CompSpan(
                ci = ci,
                type = f.comps[ci].type,
                n = units.size,
                added = f.comps[ci].added,
                changed = f.ev.filter { it.comp == ci }.map { it.t }
            )
        }
    }

    private fun footView(rec: FootStep, items: List<KitabahItem>, roleLabel: String?): FootView {
        val f = rec.f
        val letters = mutableListOf<KitabahItem>()
        for (i in rec.start until rec.end) {
            val it = items[i]
            if (it.v == "O" && !rec.used.contains(i)) continue
            letters.add(it)
        }
        val comps = compsOf(f)
        var pos = 0
        val cv = comps.map { c ->
            val endPos = min(pos + c.n, letters.size)
            val ls = if (pos < endPos) letters.subList(pos, endPos) else emptyList()
            val rz = if (pos + c.n <= f.bits.length) f.bits.substring(pos, pos + c.n) else f.bits.drop(pos)
            pos += c.n
            val indo = ArudTables.COMPONENT_INDO[c.type] ?: (ComponentCategory.SABAB to c.type)
            ComponentView(
                type = c.type,
                labelIndo = indo.second,
                category = indo.first,
                text = ls.joinToString("") { KitabahEngine.itemStr(it) },
                bits = rz,
                ramzArabic = rz.toArabicRamz(spaced = true),
                changed = c.changed,
                added = c.added
            )
        }
        val base = ArudTables.BASE_FEET.getValue(f.base)
        val ops = if (ArudTables.flatOps(f.ops).isNotEmpty()) {
            f.ops.mapNotNull { ArudTables.OP_META[it] }
        } else {
            emptyList()
        }
        return FootView(
            name = f.name,
            literal = f.literal,
            asl = base.first,
            aslKey = f.base,
            bits = f.bits,
            ramzArabic = f.bits.toArabicRamz(spaced = true),
            text = letters.joinToString("") { KitabahEngine.itemStr(it) },
            comps = cv,
            ops = ops,
            label = f.label,
            illa = f.illa,
            cost = f.cost,
            roleLabel = roleLabel
        )
    }

    private data class RawCandidate(
        val bahr: BahrDef,
        val variant: BahrVariant,
        val arud: CompiledArud?,
        val darb: CompiledDarb?,
        val singleKind: String?, // "arud" or "darb" when single shatr
        val singleName: String?,
        val paths: List<HemiMatch>,
        val cost: Double,
        val ev: List<String>,
        val ph: String,
        val items: List<List<KitabahItem>>,
        val isShatr: Boolean
    )

    private fun buildCandidateView(c: RawCandidate): CandidateView {
        val sides = c.paths.mapIndexed { si, p ->
            val n = p.path.size
            val title = if (c.isShatr) "Satu syatar" else if (si == 0) "Syatar 1 (ṣadr)" else "Syatar 2 (ʿajuz)"
            val feet = p.path.mapIndexed { i, r ->
                val role = if (i == n - 1) {
                    if (c.isShatr) {
                        if (c.singleKind == "arud") "ʿarūḍ · ${c.singleName}" else "ḍarb · ${c.singleName}"
                    } else {
                        if (si == 0) "ʿarūḍ · ${c.arud?.n ?: ""}" else "ḍarb · ${c.darb?.n ?: ""}"
                    }
                } else null
                footView(r, c.items[si], role)
            }
            ShatrView(
                title = title,
                kitabahText = wordsTextFromItems(c.items[si], p.path),
                ramzArabic = feet.joinToString("   ") { it.ramzArabic },
                tafilahText = feet.joinToString(" - ") { it.name },
                feet = feet
            )
        }
        var nz = 0
        var ni = 0
        var ns = 0
        sides.forEach { s ->
            s.feet.forEach { f ->
                if (f.ops.isEmpty()) ns++
                f.ops.forEach { o -> if (o.kind == "علة") ni++ else nz++ }
            }
        }
        val notes = mutableListOf<String>()
        c.ev.forEachIndexed { i, e ->
            if (e != "asis") {
                val prefix = if (c.isShatr) "" else "syatar ${i + 1}: "
                notes.add(prefix + (EVN[e] ?: e))
            }
        }
        if (c.ph == "sep") {
            notes.add("ʿajuz dibaca terpisah dari ṣadr (tanpa penyambungan antar syatar)")
        }
        val qaf = qafiya(c.items.last(), c.ev.last())
        val aName = if (c.isShatr) (if (c.singleKind == "arud") c.singleName else null) else c.arud?.n
        val dName = if (c.isShatr) (if (c.singleKind == "darb") c.singleName else null) else c.darb?.n
        return CandidateView(
            bahr = c.bahr,
            variant = c.variant,
            arudName = aName,
            darbName = dName,
            isShatr = c.isShatr,
            cost = c.cost,
            sides = sides,
            qafiyah = qaf,
            notes = notes,
            salimCount = ns,
            zihafCount = nz,
            illahCount = ni
        )
    }

    private fun nearest(itemsList: List<List<KitabahItem>>, bayt: Boolean): List<NearBahrMatch> {
        fun lev(a: String, b: String): Int {
            val m = a.length
            val n = b.length
            val d = Array(m + 1) { IntArray(n + 1) }
            for (i in 0..m) d[i][0] = i
            for (j in 0..n) d[0][j] = j
            for (i in 1..m) {
                for (j in 1..n) {
                    val cost = if (a[i - 1] == '?' || a[i - 1] == b[j - 1]) 0 else 1
                    d[i][j] = min(min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost)
                }
            }
            return d[m][n]
        }

        val res = mutableListOf<NearBahrMatch>()
        for (b in ArudTables.BAHRS) {
            for (v in b.variants) {
                if (bayt && v.shatr) continue
                val h = getHashw(b, v, false).joinToString("") { it[0].bits }
                val ends = getEnd(b, v, false)
                val firstA = ends.firstOrNull() ?: continue
                val firstD = firstA.darb.firstOrNull() ?: continue
                val tS = h + firstA.form.bits
                val tA = h + firstD.form.bits
                val s0 = symsOfItems(itemsList[0]).replace("O", "")
                val d = if (bayt && itemsList.size >= 2) {
                    val s1 = symsOfItems(itemsList[1]).replace("O", "")
                    lev(s0, tS) + lev(s1, tA)
                } else {
                    lev(s0, tS)
                }
                res.add(NearBahrMatch(b, v, d, if (bayt) tS.length + tA.length else tS.length))
            }
        }
        return res.sortedBy { it.distance }.take(3)
    }

    fun parseInput(txt: String, mode: String): List<List<String>> {
        val lines = txt.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val out = mutableListOf<List<String>>()
        if (mode == "shatr") {
            lines.forEach { l ->
                out.add(listOf(l.split(SEP_REGEX).filter { it.isNotEmpty() }.joinToString(" ")))
            }
            return out
        }
        var pend: String? = null
        for (l in lines) {
            val p = l.split(SEP_REGEX).filter { it.isNotEmpty() }
            if (p.size >= 2) {
                if (pend != null) {
                    out.add(listOf(pend))
                    pend = null
                }
                out.add(listOf(p[0], p.drop(1).joinToString(" ")))
            } else if (pend != null) {
                out.add(listOf(pend, l))
                pend = null
            } else {
                pend = l
            }
        }
        if (pend != null) out.add(listOf(pend))
        return out
    }

    fun analyzeLines(
        lines: List<String>,
        mode: String = "bayt",
        relaxed: Boolean = true,
        silah: Boolean = true,
        isKitabah: Boolean = false
    ): BaytAnalysisResult {
        return if (isKitabah) {
            analyzeKit(lines, mode, relaxed)
        } else {
            analyzeNormal(lines, mode, relaxed, silah)
        }
    }

    private fun analyzeNormal(
        lines: List<String>,
        mode: String,
        relaxed: Boolean,
        silah: Boolean
    ): BaytAnalysisResult {
        val bayt = mode == "bayt" && lines.size == 2
        val textAll = lines.joinToString(" ")
        val counts = lines.map { KitabahEngine.normalizeInput(it).trim().split(Regex("\\s+")).filter { s -> s.isNotEmpty() }.size }
        val nS = counts.firstOrNull() ?: 0

        data class Phrase(val lab: String, val cost: Double, val w: List<MutableList<KitabahItem>>)
        val phrases = mutableListOf(Phrase("joined", 0.0, KitabahEngine.wordsFromText(textAll)))
        if (bayt) {
            val sep = KitabahEngine.wordsFromText(textAll, setOf(nS))
            if (KitabahEngine.wordsStr(sep) != KitabahEngine.wordsStr(phrases[0].w)) {
                phrases.add(Phrase("sep", 0.3, sep))
            }
        }

        val cands = mutableListOf<RawCandidate>()
        for (ph in phrases) {
            val wAll = ph.w.map { it.map { x -> x.copy() }.toMutableList() }
            if (silah) KitabahEngine.addSilah(wAll, if (bayt) nS else 0)
            val parts = if (bayt) listOf(wAll.take(nS), wAll.drop(nS)) else listOf(wAll)
            if (parts.any { it.isEmpty() }) continue
            val roles = if (bayt) listOf("s", "a") else listOf("a")
            val evs = parts.mapIndexed { i, p ->
                val v = KitabahEngine.endVariants(p, roles[i]).toMutableList()
                if (!bayt) {
                    val v2 = KitabahEngine.endVariants(p, "s").filter { it.lab == "itlaq" || it.lab == "waqf" }
                    v2.forEach { x ->
                        if (v.none { y -> y.lab == x.lab && KitabahEngine.wordsStr(y.w) == KitabahEngine.wordsStr(x.w) }) {
                            v.add(x.copy(cost = x.cost + 0.3, asS = true))
                        }
                    }
                }
                v
            }
            val combos = if (bayt) {
                evs[0].flatMap { a -> evs[1].map { b -> listOf(a, b) } }
            } else {
                evs[0].map { listOf(it) }
            }

            for (cb in combos) {
                val items = cb.map { flatItems(it.w) }
                val syms = items.map { symsOfItems(it) }
                val vcost = cb.sumOf { it.cost } + ph.cost
                for (b in ArudTables.BAHRS) {
                    for (v in b.variants) {
                        if (bayt && v.shatr) continue
                        val forms = getEnd(b, v, relaxed)
                        if (bayt) {
                            for (a in forms) {
                                val ms = fitBest(syms[0], b, v, relaxed, a.form) ?: continue
                                for (d in a.darb) {
                                    val ma = fitBest(syms[1], b, v, relaxed, d.form) ?: continue
                                    val totalCost = ms.cost + ma.cost + (if (a.rel) 0.8 else 0.0) + (if (d.rel) 0.8 else 0.0) + vcost
                                    cands.add(RawCandidate(b, v, a, d, null, null, listOf(ms, ma), totalCost, cb.map { it.lab }, ph.lab, items, false))
                                }
                            }
                        } else {
                            val seen = mutableSetOf<String>()
                            data class SingleEnd(val n: String, val form: CompiledFoot, val rel: Boolean, val kind: String)
                            val pool = mutableListOf<SingleEnd>()
                            forms.forEach { a ->
                                pool.add(SingleEnd(a.n, a.form, a.rel, "arud"))
                                a.darb.forEach { d -> pool.add(SingleEnd(d.n, d.form, d.rel, "darb")) }
                            }
                            for (f in pool) {
                                val k = "${f.kind}_${f.form.bits}_${f.form.name}_${f.n}"
                                if (!seen.add(k)) continue
                                val ms = fitBest(syms[0], b, v, relaxed, f.form) ?: continue
                                val totalCost = ms.cost + (if (f.rel) 0.8 else 0.0) + vcost + (if (v.shatr) 0.0 else 0.2)
                                cands.add(RawCandidate(b, v, null, null, f.kind, f.n, listOf(ms), totalCost, cb.map { it.lab }, ph.lab, items, true))
                            }
                        }
                    }
                }
            }
        }

        cands.sortBy { it.cost }
        val seenBv = mutableSetOf<String>()
        val top = mutableListOf<CandidateView>()
        for (c in cands) {
            if (seenBv.add(c.bahr.id + c.variant.key)) {
                top.add(buildCandidateView(c))
                if (top.size >= 6) break
            }
        }

        val wDef = phrases[0].w.map { it.map { x -> x.copy() }.toMutableList() }
        if (silah) KitabahEngine.addSilah(wDef, if (bayt) nS else 0)
        val partsDef = if (bayt) listOf(wDef.take(nS), wDef.drop(nS)) else listOf(wDef)
        val rolesDef = if (bayt) listOf("s", "a") else listOf("a")
        val itemsDefault = partsDef.mapIndexedNotNull { i, p ->
            if (p.isEmpty()) null
            else flatItems(KitabahEngine.endVariants(p, rolesDef[i]).minByOrNull { it.cost }?.w ?: p)
        }

        val defKit = itemsDefault.map { wordsTextFromItems(it, emptyList()) }
        val defRamz = itemsDefault.map { items ->
            items.filter { it.v != "O" }.joinToString(" ") {
                when {
                    "aui".contains(it.v) -> "ا"
                    it.v == "?" -> "؟"
                    else -> "ه"
                }
            }
        }
        val near = if (top.isEmpty() && itemsDefault.isNotEmpty()) nearest(itemsDefault, bayt) else emptyList()

        return BaytAnalysisResult(
            lines = lines,
            isBayt = bayt,
            candidates = top,
            selectedIndex = 0,
            defaultKitabah = defKit,
            defaultRamzArabic = defRamz,
            nearestMatches = near,
            fromManualKitabah = false
        )
    }

    private fun analyzeKit(lines: List<String>, mode: String, relaxed: Boolean): BaytAnalysisResult {
        val bayt = lines.size == 2 && mode == "bayt"
        val items = lines.map { flatItems(KitabahEngine.wordsFromKitabah(it)) }
        if (items.any { it.isEmpty() }) {
            return BaytAnalysisResult(lines, bayt, emptyList(), fromManualKitabah = true)
        }
        val syms = items.map { symsOfItems(it) }
        val cands = mutableListOf<RawCandidate>()

        for (b in ArudTables.BAHRS) {
            for (v in b.variants) {
                if (bayt && v.shatr) continue
                val forms = getEnd(b, v, relaxed)
                if (bayt) {
                    for (a in forms) {
                        val ms = fitBest(syms[0], b, v, relaxed, a.form) ?: continue
                        for (d in a.darb) {
                            val ma = fitBest(syms[1], b, v, relaxed, d.form) ?: continue
                            val totalCost = ms.cost + ma.cost + (if (a.rel) 0.8 else 0.0) + (if (d.rel) 0.8 else 0.0)
                            cands.add(RawCandidate(b, v, a, d, null, null, listOf(ms, ma), totalCost, listOf("asis", "asis"), "joined", items, false))
                        }
                    }
                } else {
                    data class SingleEnd(val n: String, val form: CompiledFoot, val rel: Boolean, val kind: String)
                    val pool = mutableListOf<SingleEnd>()
                    forms.forEach { a ->
                        pool.add(SingleEnd(a.n, a.form, a.rel, "arud"))
                        a.darb.forEach { d -> pool.add(SingleEnd(d.n, d.form, d.rel, "darb")) }
                    }
                    for (f in pool) {
                        val ms = fitBest(syms[0], b, v, relaxed, f.form) ?: continue
                        val totalCost = ms.cost + (if (f.rel) 0.8 else 0.0)
                        cands.add(RawCandidate(b, v, null, null, f.kind, f.n, listOf(ms), totalCost, listOf("asis"), "joined", items, true))
                    }
                }
            }
        }
        cands.sortBy { it.cost }
        val seen = mutableSetOf<String>()
        val top = mutableListOf<CandidateView>()
        for (c in cands) {
            if (seen.add(c.bahr.id + c.variant.key)) {
                top.add(buildCandidateView(c))
                if (top.size >= 6) break
            }
        }
        val defKit = items.map { wordsTextFromItems(it, emptyList()) }
        val defRamz = items.map { list ->
            list.filter { it.v != "O" }.joinToString(" ") {
                when {
                    "aui".contains(it.v) -> "ا"
                    it.v == "?" -> "؟"
                    else -> "ه"
                }
            }
        }
        val near = if (top.isEmpty()) nearest(items, bayt) else emptyList()
        return BaytAnalysisResult(
            lines = lines,
            isBayt = bayt,
            candidates = top,
            selectedIndex = 0,
            defaultKitabah = defKit,
            defaultRamzArabic = defRamz,
            nearestMatches = near,
            fromManualKitabah = true
        )
    }

    fun needsHarakatWarning(text: String): Boolean {
        val letters = text.count { it in 'ء'..'ي' }
        val harak = text.count { it in '\u064B'..'\u0652' || it == '\u0670' }
        return letters > 8 && harak < letters / 3
    }
}
