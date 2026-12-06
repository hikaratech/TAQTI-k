package com.example.arud

object ArudTables {
    const val T_SK = "سبب خفيف"
    const val T_ST = "سبب ثقيل"
    const val T_WM = "وتد مجموع"
    const val T_WF = "وتد مفروق"
    const val T_FS = "فاصلة صغرى"
    const val T_FK = "فاصلة كبرى"

    val COMPONENT_INDO = mapOf(
        T_SK to Pair(ComponentCategory.SABAB, "Sabab khafīf"),
        T_ST to Pair(ComponentCategory.SABAB, "Sabab thaqīl"),
        T_WM to Pair(ComponentCategory.WATAD, "Watad majmūʿ"),
        T_WF to Pair(ComponentCategory.WATAD, "Watad mafrūq"),
        T_FS to Pair(ComponentCategory.FASILAH, "Fāṣilah ṣughrā"),
        T_FK to Pair(ComponentCategory.FASILAH, "Fāṣilah kubrā")
    )

    private fun mkFoot(str: String, comps: List<Pair<String, Int>>): FootTemplate {
        val units = mutableListOf<FootUnit>()
        var i = 0
        while (i < str.length) {
            val c = str[i].toString()
            val m = StringBuilder()
            var j = i + 1
            while (j < str.length && !KitabahEngine.isArabicLetter(str[j])) {
                m.append(str[j])
                j++
            }
            val markStr = m.toString()
            units.add(FootUnit(c, markStr, if (markStr == KitabahEngine.SU.toString()) 0 else 1, 0, 0))
            i = j
        }
        var o = 1
        var ci = 0
        var left = comps[0].second
        val resultUnits = units.map { u ->
            if (left == 0) {
                ci++
                left = comps[ci].second
            }
            val updated = u.copy(o = o++, comp = ci)
            left--
            updated
        }.toMutableList()
        return FootTemplate(
            units = resultUnits,
            comps = comps.map { FootCompDef(it.first) }.toMutableList()
        )
    }

    private val BASE_DEF = mapOf(
        "فعولن" to Pair("فَعُوْلُنْ", listOf(T_WM to 3, T_SK to 2)),
        "مفاعيلن" to Pair("مَفَاْعِيْلُنْ", listOf(T_WM to 3, T_SK to 2, T_SK to 2)),
        "مفاعلتن" to Pair("مُفَاْعَلَتُنْ", listOf(T_WM to 3, T_FS to 4)),
        "فاعلن" to Pair("فَاْعِلُنْ", listOf(T_SK to 2, T_WM to 3)),
        "مستفعلن" to Pair("مُسْتَفْعِلُنْ", listOf(T_SK to 2, T_SK to 2, T_WM to 3)),
        "فاعلاتن" to Pair("فَاْعِلَاْتُنْ", listOf(T_SK to 2, T_WM to 3, T_SK to 2)),
        "متفاعلن" to Pair("مُتَفَاْعِلُنْ", listOf(T_FS to 4, T_WM to 3)),
        "مفعولات" to Pair("مَفْعُوْلَاْتُ", listOf(T_SK to 2, T_SK to 2, T_WF to 3))
    )

    val BASE_FEET: Map<String, Pair<String, FootTemplate>> = BASE_DEF.mapValues { (_, pair) ->
        pair.first to mkFoot(pair.first, pair.second)
    }

    private val ALIAS = mapOf(
        "11010" to "فَعُوْلُنْ",
        "1010" to "فَعْلُنْ",
        "1110" to "فَعِلُنْ",
        "10110" to "فَاْعِلُنْ",
        "111010" to "فَعِلَاْتُنْ",
        "101100" to "فَاْعِلَاْتْ",
        "101010" to "مَفْعُوْلُنْ",
        "110" to "فَعَلْ",
        "10" to "فَعْ",
        "1100" to "فَعُوْلْ",
        "1101" to "فَعُوْلُ",
        "1010100" to "مَفْعُوْلَاْنْ",
        "101011" to "فَاْعِلَاْتُ"
    )

    private fun bitsOf(u: List<FootUnit>): String = u.joinToString("") { if (it.b != 0) "1" else "0" }
    private fun unitsStr(u: List<FootUnit>): String = u.joinToString("") { it.c + it.m }

    private fun cloneTemplate(f: FootTemplate): FootTemplate = FootTemplate(
        units = f.units.map { it.copy() }.toMutableList(),
        comps = f.comps.map { it.copy() }.toMutableList(),
        ev = f.ev.toMutableList()
    )

    private fun findO(f: FootTemplate, o: Int): Int = f.units.indexOfFirst { it.o == o }
    private fun lastComp(f: FootTemplate): Int = f.comps.indexOfLast { !it.gone }
    private fun lastType(f: FootTemplate): String? {
        val lc = lastComp(f)
        return if (lc < 0) null else f.comps[lc].type
    }

    private fun delSak(f: FootTemplate, o: Int, txt: String): Boolean {
        val k = findO(f, o)
        if (k < 0 || f.units[k].b != 0) return false
        f.ev.add(FootEvent(f.units[k].comp, txt))
        f.units.removeAt(k)
        return true
    }

    private fun silMut(f: FootTemplate, o: Int, txt: String): Boolean {
        val k = findO(f, o)
        if (k < 0 || f.units[k].b == 0) return false
        f.units[k].m = KitabahEngine.SU.toString()
        f.units[k].b = 0
        f.ev.add(FootEvent(f.units[k].comp, txt))
        return true
    }

    private fun delMut(f: FootTemplate, o: Int, txt: String): Boolean {
        val k = findO(f, o)
        if (k < 0 || f.units[k].b == 0) return false
        f.ev.add(FootEvent(f.units[k].comp, txt))
        f.units.removeAt(k)
        return true
    }

    private fun dropComp(f: FootTemplate, type: String, txt: String): Boolean {
        val lc = lastComp(f)
        if (lc < 0 || f.comps[lc].type != type) return false
        f.ev.add(FootEvent(lc, txt))
        f.units.removeAll { it.comp == lc }
        f.comps[lc].gone = true
        return true
    }

    private fun cutLast(f: FootTemplate, type: String, txt: String): Boolean {
        val lc = lastComp(f)
        if (lc < 0 || f.comps[lc].type != type) return false
        val n = f.units.size
        if (n < 2) return false
        val last = f.units[n - 1]
        val prev = f.units[n - 2]
        if (last.b != 0 || prev.b == 0) return false
        f.units.removeAt(f.units.lastIndex)
        prev.m = KitabahEngine.SU.toString()
        prev.b = 0
        f.ev.add(FootEvent(lc, txt))
        return true
    }

    private fun addTail(f: FootTemplate, type: String, txt: String): Boolean {
        val lc = lastComp(f)
        if (lc < 0 || f.comps[lc].type != type) return false
        val n = f.units.size
        if (n < 2) return false
        val last = f.units[n - 1]
        val prev = f.units[n - 2]
        if (last.b != 0 || prev.b == 0) return false
        prev.m = KitabahEngine.FA.toString()
        f.units.add(n - 1, FootUnit("ا", KitabahEngine.SU.toString(), 0, 0, lc, add = true))
        f.ev.add(FootEvent(lc, txt))
        return true
    }

    private val OPS: Map<String, (FootTemplate) -> Boolean> = mapOf(
        "خبن" to { f -> delSak(f, 2, "حُذف الحرف الثاني الساكن") },
        "طي" to { f -> delSak(f, 4, "حُذف الحرف الرابع الساكن") },
        "قبض" to { f -> delSak(f, 5, "حُذف الحرف الخامس الساكن") },
        "كف" to { f -> delSak(f, 7, "حُذف الحرف السابع الساكن") },
        "عصب" to { f -> silMut(f, 5, "سُكّن الحرف الخامس المتحرك") },
        "عقل" to { f -> delMut(f, 5, "حُذف الحرف الخامس المتحرك") },
        "إضمار" to { f -> silMut(f, 2, "سُكّن الحرف الثاني المتحرك") },
        "وقص" to { f -> delMut(f, 2, "حُذف الحرف الثاني المتحرك") },
        "حذف" to { f ->
            val lc = lastComp(f)
            if (lc >= 0 && f.comps[lc].type == T_FS) {
                val n = f.units.size
                if (n < 2) false
                else {
                    val a = f.units[n - 1]
                    val b = f.units[n - 2]
                    if (a.comp != lc || b.comp != lc || a.b != 0) false
                    else {
                        f.units.removeAt(n - 1)
                        f.units.removeAt(n - 2)
                        f.ev.add(FootEvent(lc, "حُذف السبب الخفيف الأخير"))
                        true
                    }
                }
            } else {
                dropComp(f, T_SK, "حُذف السبب الخفيف الأخير")
            }
        },
        "حذذ" to { f -> dropComp(f, T_WM, "حُذف الوتد المجموع الأخير") },
        "صلم" to { f -> dropComp(f, T_WF, "حُذف الوتد المفروق الأخير") },
        "قطع" to { f -> cutLast(f, T_WM, "حُذف ساكن الوتد المجموع الأخير وسُكّن ما قبله") },
        "قصر" to { f -> cutLast(f, T_SK, "حُذف ساكن السبب الخفيف الأخير وسُكّن ما قبله") },
        "وقف" to { f ->
            if (lastType(f) != T_WF) false
            else {
                val last = f.units.last()
                if (last.b == 0) false
                else {
                    last.m = KitabahEngine.SU.toString()
                    last.b = 0
                    f.ev.add(FootEvent(last.comp, "سُكّن آخر الوتد المفروق"))
                    true
                }
            }
        },
        "كسف" to { f ->
            if (lastType(f) != T_WF) false
            else {
                val last = f.units.last()
                if (last.b == 0) false
                else {
                    f.units.removeAt(f.units.lastIndex)
                    f.ev.add(FootEvent(last.comp, "حُذف آخر الوتد المفروق"))
                    true
                }
            }
        },
        "تذييل" to { f -> addTail(f, T_WM, "زيد حرف ساكن على الوتد المجموع الأخير") },
        "تسبيغ" to { f -> addTail(f, T_SK, "زيد حرف ساكن على السبب الخفيف الأخير") },
        "ترفيل" to { f ->
            val lc = lastComp(f)
            if (lc < 0 || f.comps[lc].type != T_WM) false
            else {
                val n = f.units.size
                val last = f.units[n - 1]
                val prev = f.units[n - 2]
                if (last.b != 0 || prev.b == 0) false
                else {
                    prev.m = KitabahEngine.FA.toString()
                    f.units.add(n - 1, FootUnit("ا", KitabahEngine.SU.toString(), 0, 0, lc, add = true))
                    f.comps.add(FootCompDef(T_SK, added = true))
                    val nc = f.comps.size - 1
                    f.units.add(f.units.size - 1, FootUnit("ت", KitabahEngine.DA.toString(), 1, 0, nc, add = true))
                    last.comp = nc
                    f.ev.add(FootEvent(nc, "زيد سبب خفيف على الوتد المجموع الأخير"))
                    true
                }
            }
        },
        "تشعيث" to { f ->
            val k = findO(f, 3)
            if (k < 0 || f.units[k].b == 0) false
            else {
                f.ev.add(FootEvent(f.units[k].comp, "حُذف أول الوتد المجموع (أو ثانيه)"))
                f.units.removeAt(k)
                true
            }
        }
    )

    private val COMPOSITE = mapOf(
        "شكل" to listOf("خبن", "كف"),
        "خبل" to listOf("خبن", "طي"),
        "نقص" to listOf("عصب", "كف"),
        "خزل" to listOf("إضمار", "طي"),
        "بتر" to listOf("حذف", "قطع"),
        "قطف" to listOf("عصب", "حذف")
    )

    val ILLA_SET = setOf("حذف", "حذذ", "صلم", "قطع", "قصر", "وقف", "كسف", "تذييل", "تسبيغ", "ترفيل", "تشعيث", "بتر", "قطف")

    val OP_META: Map<String, OpMeta> = mapOf(
        "خبن" to OpMeta("خبن", "مخبون", "زحاف", "مفرد", "Menghilangkan huruf ke-2 yang sukun.", "مستفعلن"),
        "طي" to OpMeta("طي", "مطوي", "زحاف", "مفرد", "Menghilangkan huruf ke-4 yang sukun.", "مستفعلن"),
        "قبض" to OpMeta("قبض", "مقبوض", "زحاف", "مفرد", "Menghilangkan huruf ke-5 yang sukun.", "مفاعيلن"),
        "كف" to OpMeta("كف", "مكفوف", "زحاف", "مفرد", "Menghilangkan huruf ke-7 yang sukun.", "فاعلاتن"),
        "شكل" to OpMeta("شكل", "مشكول", "زحاف", "مزدوج", "Khabn + kaff.", "فاعلاتن"),
        "خبل" to OpMeta("خبل", "مخبول", "زحاف", "مزدوج", "Khabn + ṭayy.", "مستفعلن"),
        "عصب" to OpMeta("عصب", "معصوب", "زحاف", "مفرد", "Mensukunkan huruf ke-5 yang berharakat.", "مفاعلتن"),
        "عقل" to OpMeta("عقل", "معقول", "زحاف", "مفرد", "Menghilangkan huruf ke-5 yang berharakat.", "مفاعلتن"),
        "نقص" to OpMeta("نقص", "منقوص", "زحاف", "مزدوج", "ʿAṣb + kaff.", "مفاعلتن"),
        "إضمار" to OpMeta("إضمار", "مضمر", "زحاف", "مفرد", "Mensukunkan huruf ke-2 yang berharakat.", "متفاعلن"),
        "وقص" to OpMeta("وقص", "موقوص", "زحاف", "مفرد", "Menghilangkan huruf ke-2 yang berharakat.", "متفاعلن"),
        "خزل" to OpMeta("خزل", "مخزول", "زحاف", "مزدوج", "Iḍmār + ṭayy.", "متفاعلن"),
        "حذف" to OpMeta("حذف", "محذوف", "علة", "نقص", "Menghilangkan sabab khafīf di akhir tafʿīlah.", "فاعلاتن"),
        "قطع" to OpMeta("قطع", "مقطوع", "علة", "نقص", "Menghilangkan sukun akhir watad majmūʿ dan mensukunkan huruf sebelumnya.", "مستفعلن"),
        "قصر" to OpMeta("قصر", "مقصور", "علة", "نقص", "Menghilangkan sukun akhir sabab khafīf dan mensukunkan huruf sebelumnya.", "فاعلاتن"),
        "بتر" to OpMeta("بتر", "أبتر", "علة", "نقص", "Ḥadhf + qaṭʿ.", "فاعلاتن"),
        "قطف" to OpMeta("قطف", "مقطوف", "علة", "نقص", "ʿAṣb + ḥadhf.", "مفاعلتن"),
        "حذذ" to OpMeta("حذذ", "أحذّ", "علة", "نقص", "Menghilangkan watad majmūʿ di akhir.", "متفاعلن"),
        "صلم" to OpMeta("صلم", "أصلم", "علة", "نقص", "Menghilangkan watad mafrūq di akhir.", "مفعولات"),
        "وقف" to OpMeta("وقف", "موقوف", "علة", "نقص", "Mensukunkan huruf terakhir watad mafrūq.", "مفعولات"),
        "كسف" to OpMeta("كسف", "مكسوف", "علة", "نقص", "Menghilangkan huruf terakhir watad mafrūq.", "مفعولات"),
        "تذييل" to OpMeta("تذييل", "مذيّل", "علة", "زيادة", "Menambah satu huruf sukun pada watad majmūʿ di akhir.", "متفاعلن"),
        "تسبيغ" to OpMeta("تسبيغ", "مسبّغ", "علة", "زيادة", "Menambah satu huruf sukun pada sabab khafīf di akhir.", "فاعلاتن"),
        "ترفيل" to OpMeta("ترفيل", "مرفّل", "علة", "زيادة", "Menambah sabab khafīf pada watad majmūʿ di akhir.", "متفاعلن"),
        "تشعيث" to OpMeta("تشعيث", "مشعّث", "علة", "نقص", "Menghilangkan huruf pertama atau kedua dari watad majmūʿ.", "فاعلاتن")
    )

    fun flatOps(ops: List<String>): List<String> = ops.flatMap { COMPOSITE[it] ?: listOf(it) }

    fun buildForm(baseKey: String, ops: List<String>): CompiledFoot? {
        val base = BASE_FEET[baseKey] ?: return null
        val f = cloneTemplate(base.second)
        for (op in flatOps(ops)) {
            val fn = OPS[op] ?: return null
            if (!fn(f)) return null
        }
        if (f.units.isEmpty()) return null
        val bits = bitsOf(f.units)
        val isIlla = ops.any { it in ILLA_SET }
        val literal = unitsStr(f.units)
        val del = ops.any { it in ILLA_SET && it !in listOf("تذييل", "تسبيغ", "ترفيل") }
        val name = if (del && ALIAS.containsKey(bits)) ALIAS.getValue(bits) else literal
        val zc = ops.sumOf { if (it in ILLA_SET) 0 else flatOps(listOf(it)).size }
        val label = if (ops.isEmpty()) "سالم" else ops.joinToString(" ") { OP_META[it]?.pt ?: it }
        return CompiledFoot(baseKey, ops.toList(), bits, name, literal, f.units, f.comps, f.ev, zc, isIlla, label)
    }

    private val Z3 = listOf(emptyList(), listOf("خبن"), listOf("طي"), listOf("خبل"))

    val BAHRS: List<BahrDef> = listOf(
        BahrDef("tawil", "الطويل", "Thawīl", listOf(
            BahrVariant("tam", "تام", false, listOf("فعولن", "مفاعيلن", "فعولن", "مفاعيلن"),
                listOf(listOf(emptyList(), listOf("قبض")), listOf(emptyList(), listOf("قبض"), listOf("كف")), listOf(emptyList(), listOf("قبض"))),
                arud = listOf(ArudDef("مقبوضة", listOf("قبض"), listOf(DarbDef("صحيح", emptyList()), DarbDef("مقبوض", listOf("قبض")), DarbDef("محذوف", listOf("حذف")))))
            )
        )),
        BahrDef("madid", "المديد", "Madīd", listOf(
            BahrVariant("tam", "تام", false, listOf("فاعلاتن", "فاعلن", "فاعلاتن"),
                listOf(listOf(emptyList(), listOf("خبن"), listOf("كف"), listOf("شكل")), listOf(emptyList(), listOf("خبن"))),
                arud = listOf(
                    ArudDef("صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList()))),
                    ArudDef("محذوفة", listOf("حذف"), listOf(DarbDef("مقصور", listOf("قصر")), DarbDef("محذوف", listOf("حذف")), DarbDef("أبتر", listOf("بتر")))),
                    ArudDef("محذوفة مخبونة", listOf("حذف", "خبن"), listOf(DarbDef("محذوف مخبون", listOf("حذف", "خبن")), DarbDef("أبتر", listOf("بتر"))))
                ),
                rz = listOf("خبن")
            )
        )),
        BahrDef("basit", "البسيط", "Basīṭ", listOf(
            BahrVariant("tam", "تام", false, listOf("مستفعلن", "فاعلن", "مستفعلن", "فاعلن"),
                listOf(Z3, listOf(emptyList(), listOf("خبن")), Z3),
                arud = listOf(ArudDef("مخبونة", listOf("خبن"), listOf(DarbDef("مخبون", listOf("خبن")), DarbDef("مقطوع", listOf("قطع")))))
            ),
            BahrVariant("maj", "مجزوء", false, listOf("مستفعلن", "فاعلن", "مستفعلن"),
                listOf(Z3, listOf(emptyList(), listOf("خبن"))),
                arud = listOf(
                    ArudDef("مجزوءة صحيحة", emptyList(), listOf(DarbDef("مذيّل", listOf("تذييل")), DarbDef("صحيح", emptyList()), DarbDef("مقطوع", listOf("قطع")))),
                    ArudDef("مجزوءة مقطوعة", listOf("قطع"), listOf(DarbDef("مقطوع", listOf("قطع"))))
                ),
                rz = listOf("خبن", "طي")
            )
        )),
        BahrDef("wafir", "الوافر", "Wāfir", listOf(
            BahrVariant("tam", "تام", false, listOf("مفاعلتن", "مفاعلتن", "مفاعلتن"),
                listOf(listOf(emptyList(), listOf("عصب"), listOf("عقل"), listOf("نقص")), listOf(emptyList(), listOf("عصب"), listOf("عقل"), listOf("نقص"))),
                arud = listOf(ArudDef("مقطوفة", listOf("قطف"), listOf(DarbDef("مقطوف", listOf("قطف")))))
            ),
            BahrVariant("maj", "مجزوء", false, listOf("مفاعلتن", "مفاعلتن"),
                listOf(listOf(emptyList(), listOf("عصب"), listOf("عقل"), listOf("نقص"))),
                arud = listOf(ArudDef("مجزوءة صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList()), DarbDef("معصوب", listOf("عصب")))))
            )
        )),
        BahrDef("kamil", "الكامل", "Kāmil", listOf(
            BahrVariant("tam", "تام", false, listOf("متفاعلن", "متفاعلن", "متفاعلن"),
                listOf(listOf(emptyList(), listOf("إضمار"), listOf("وقص"), listOf("خزل")), listOf(emptyList(), listOf("إضمار"), listOf("وقص"), listOf("خزل"))),
                arud = listOf(
                    ArudDef("تامة (صحيحة)", emptyList(), listOf(DarbDef("صحيح", emptyList()), DarbDef("مقطوع", listOf("قطع")), DarbDef("أحذّ مضمر", listOf("حذذ", "إضمار")))),
                    ArudDef("حذّاء", listOf("حذذ"), listOf(DarbDef("أحذّ", listOf("حذذ")), DarbDef("أحذّ مضمر", listOf("حذذ", "إضمار"))))
                ),
                rz = listOf("إضمار")
            ),
            BahrVariant("maj", "مجزوء", false, listOf("متفاعلن", "متفاعلن"),
                listOf(listOf(emptyList(), listOf("إضمار"), listOf("وقص"), listOf("خزل"))),
                arud = listOf(ArudDef("مجزوءة صحيحة", emptyList(), listOf(DarbDef("مرفّل", listOf("ترفيل")), DarbDef("مذيّل", listOf("تذييل")), DarbDef("صحيح", emptyList()), DarbDef("مقطوع", listOf("قطع"))))),
                rz = listOf("إضمار")
            )
        )),
        BahrDef("hazaj", "الهزج", "Hazaj", listOf(
            BahrVariant("maj", "مجزوء (واجب)", false, listOf("مفاعيلن", "مفاعيلن"),
                listOf(listOf(emptyList(), listOf("كف"), listOf("قبض"))),
                arud = listOf(ArudDef("صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList()), DarbDef("محذوف", listOf("حذف"))))),
                rz = listOf("كف", "قبض")
            )
        )),
        BahrDef("rajaz", "الرجز", "Rajaz", listOf(
            BahrVariant("tam", "تام", false, listOf("مستفعلن", "مستفعلن", "مستفعلن"),
                listOf(Z3, Z3),
                arud = listOf(ArudDef("تامة (صحيحة)", emptyList(), listOf(DarbDef("صحيح", emptyList()), DarbDef("مقطوع", listOf("قطع"))))),
                rz = listOf("خبن", "طي")
            ),
            BahrVariant("maj", "مجزوء", false, listOf("مستفعلن", "مستفعلن"),
                listOf(Z3),
                arud = listOf(ArudDef("مجزوءة صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList())))),
                rz = listOf("خبن", "طي")
            ),
            BahrVariant("shatr", "مشطور", true, listOf("مستفعلن", "مستفعلن", "مستفعلن"),
                listOf(Z3, Z3),
                arud = listOf(
                    ArudDef("مشطورة", emptyList(), listOf(DarbDef("صحيح", emptyList()))),
                    ArudDef("مشطورة مقطوعة", listOf("قطع"), listOf(DarbDef("مقطوع", listOf("قطع"))))
                )
            ),
            BahrVariant("nahk", "منهوك", true, listOf("مستفعلن", "مستفعلن"),
                listOf(Z3),
                arud = listOf(ArudDef("منهوكة", emptyList(), listOf(DarbDef("صحيح", emptyList()))))
            )
        )),
        BahrDef("ramal", "الرمل", "Ramal", listOf(
            BahrVariant("tam", "تام", false, listOf("فاعلاتن", "فاعلاتن", "فاعلاتن"),
                listOf(listOf(emptyList(), listOf("خبن"), listOf("كف"), listOf("شكل")), listOf(emptyList(), listOf("خبن"), listOf("كف"), listOf("شكل"))),
                arud = listOf(ArudDef("محذوفة", listOf("حذف"), listOf(DarbDef("تام (صحيح)", emptyList()), DarbDef("مقصور", listOf("قصر")), DarbDef("محذوف", listOf("حذف"))))),
                rz = listOf("خبن")
            ),
            BahrVariant("maj", "مجزوء", false, listOf("فاعلاتن", "فاعلاتن"),
                listOf(listOf(emptyList(), listOf("خبن"), listOf("كف"), listOf("شكل"))),
                arud = listOf(ArudDef("مجزوءة صحيحة", emptyList(), listOf(DarbDef("مسبّغ", listOf("تسبيغ")), DarbDef("صحيح", emptyList()), DarbDef("محذوف", listOf("حذف"))))),
                rz = listOf("خبن")
            )
        )),
        BahrDef("sari", "السريع", "Sarīʿ", listOf(
            BahrVariant("tam", "تام", false, listOf("مستفعلن", "مستفعلن", "مفعولات"),
                listOf(Z3, Z3),
                arud = listOf(
                    ArudDef("مطوية مكسوفة", listOf("طي", "كسف"), listOf(DarbDef("مطوي موقوف", listOf("طي", "وقف")), DarbDef("مطوي مكسوف", listOf("طي", "كسف")), DarbDef("أصلم", listOf("صلم")))),
                    ArudDef("مخبولة مكسوفة", listOf("خبل", "كسف"), listOf(DarbDef("مخبول مكسوف", listOf("خبل", "كسف"))))
                )
            ),
            BahrVariant("shatr", "مشطور", true, listOf("مستفعلن", "مستفعلن", "مفعولات"),
                listOf(Z3, Z3),
                arud = listOf(
                    ArudDef("موقوفة مشطورة", listOf("وقف"), listOf(DarbDef("موقوف", listOf("وقف")))),
                    ArudDef("مكسوفة مشطورة", listOf("كسف"), listOf(DarbDef("مكسوف", listOf("كسف"))))
                )
            )
        )),
        BahrDef("munsarih", "المنسرح", "Munsariḥ", listOf(
            BahrVariant("tam", "تام", false, listOf("مستفعلن", "مفعولات", "مستفعلن"),
                listOf(Z3, listOf(emptyList(), listOf("طي"), listOf("خبن"), listOf("خبل"))),
                arud = listOf(ArudDef("صحيحة", emptyList(), listOf(DarbDef("مطوي", listOf("طي"))))),
                rz = listOf("خبن")
            ),
            BahrVariant("nahk", "منهوك", true, listOf("مستفعلن", "مفعولات"),
                listOf(Z3),
                arud = listOf(
                    ArudDef("موقوفة منهوكة", listOf("وقف"), listOf(DarbDef("موقوف", listOf("وقف")))),
                    ArudDef("مكسوفة منهوكة", listOf("كسف"), listOf(DarbDef("مكسوف", listOf("كسف"))))
                )
            )
        )),
        BahrDef("khafif", "الخفيف", "Khafīf", listOf(
            BahrVariant("tam", "تام", false, listOf("فاعلاتن", "مستفعلن", "فاعلاتن"),
                listOf(listOf(emptyList(), listOf("خبن"), listOf("كف"), listOf("شكل")), listOf(emptyList(), listOf("خبن"))),
                arud = listOf(
                    ArudDef("صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList()), DarbDef("محذوف", listOf("حذف")), DarbDef("مشعّث", listOf("تشعيث")))),
                    ArudDef("محذوفة", listOf("حذف"), listOf(DarbDef("محذوف", listOf("حذف"))))
                ),
                rz = listOf("خبن", "كف", "شكل")
            ),
            BahrVariant("maj", "مجزوء", false, listOf("فاعلاتن", "مستفعلن"),
                listOf(listOf(emptyList(), listOf("خبن"), listOf("كف"), listOf("شكل"))),
                arud = listOf(ArudDef("مجزوءة صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList()), DarbDef("مخبون مقصور", listOf("خبن", "قصر"))))),
                rz = listOf("خبن")
            )
        )),
        BahrDef("mudari", "المضارع", "Muḍāriʿ", listOf(
            BahrVariant("maj", "مجزوء (واجب)", false, listOf("مفاعيلن", "فاعلاتن"),
                listOf(listOf(emptyList(), listOf("كف"), listOf("قبض"))),
                arud = listOf(ArudDef("صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList())))),
                rz = listOf("خبن", "كف")
            )
        )),
        BahrDef("muqtadab", "المقتضب", "Muqtaḍab", listOf(
            BahrVariant("maj", "مجزوء (واجب)", false, listOf("مفعولات", "مستفعلن"),
                listOf(listOf(emptyList(), listOf("طي"), listOf("خبن"), listOf("خبل"))),
                arud = listOf(ArudDef("مطوية", listOf("طي"), listOf(DarbDef("مطوي", listOf("طي")))))
            )
        )),
        BahrDef("mujtath", "المجتث", "Mujtathth", listOf(
            BahrVariant("maj", "مجزوء (واجب)", false, listOf("مستفعلن", "فاعلاتن"),
                listOf(listOf(emptyList(), listOf("خبن"))),
                arud = listOf(ArudDef("صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList()), DarbDef("مشعّث", listOf("تشعيث"))))),
                rz = listOf("خبن", "كف", "شكل")
            )
        )),
        BahrDef("mutaqarib", "المتقارب", "Mutaqārib", listOf(
            BahrVariant("tam", "تام", false, listOf("فعولن", "فعولن", "فعولن", "فعولن"),
                listOf(listOf(emptyList(), listOf("قبض")), listOf(emptyList(), listOf("قبض")), listOf(emptyList(), listOf("قبض"))),
                arud = listOf(ArudDef("صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList()), DarbDef("مقصور", listOf("قصر")), DarbDef("محذوف", listOf("حذف")), DarbDef("أبتر", listOf("بتر"))))),
                rz = listOf("قبض")
            ),
            BahrVariant("maj", "مجزوء", false, listOf("فعولن", "فعولن", "فعولن"),
                listOf(listOf(emptyList(), listOf("قبض")), listOf(emptyList(), listOf("قبض"))),
                arud = listOf(ArudDef("مجزوءة محذوفة", listOf("حذف"), listOf(DarbDef("محذوف", listOf("حذف")), DarbDef("أبتر", listOf("بتر")))))
            )
        )),
        BahrDef("mutadarik", "المتدارك", "Mutadārik", listOf(
            BahrVariant("tam", "تام", false, listOf("فاعلن", "فاعلن", "فاعلن", "فاعلن"),
                listOf(listOf(emptyList(), listOf("خبن")), listOf(emptyList(), listOf("خبن")), listOf(emptyList(), listOf("خبن"))),
                rh = listOf(listOf("قطع")),
                arud = listOf(ArudDef("تامة صحيحة", emptyList(), listOf(DarbDef("صحيح", emptyList())))),
                rz = listOf("خبن", "قطع")
            ),
            BahrVariant("maj", "مجزوء", false, listOf("فاعلن", "فاعلن", "فاعلن"),
                listOf(listOf(emptyList(), listOf("خبن")), listOf(emptyList(), listOf("خبن"))),
                rh = listOf(listOf("قطع")),
                arud = listOf(ArudDef("مجزوءة صحيحة", emptyList(), listOf(DarbDef("مخبون مرفّل", listOf("خبن", "ترفيل")), DarbDef("مذيّل", listOf("تذييل")), DarbDef("صحيح", emptyList())))),
                rz = listOf("خبن", "قطع")
            )
        ))
    )

    val PRESETS: List<PresetPoem> = listOf(
        PresetPoem("الطويل", "Thawīl", "قِفَا نَبْكِ مِنْ ذِكْرَى حَبِيبٍ وَمَنْزِلِ", "بِسِقْطِ اللِّوَى بَيْنَ الدَّخُولِ فَحَوْمَلِ"),
        PresetPoem("المديد", "Madīd", "يَا لَبَكْرٍ أَنْشِرُوا لِي كُلَيْبًا", "يَا لَبَكْرٍ أَيْنَ أَيْنَ الْفِرَارُ"),
        PresetPoem("البسيط", "Basīṭ", "إِنَّ الْعُيُونَ الَّتِي فِي طَرْفِهَا حَوَرٌ", "قَتَلْنَنَا ثُمَّ لَمْ يُحْيِينَ قَتْلَانَا"),
        PresetPoem("الوافر", "Wāfir", "إِذَا غَامَرْتَ فِي شَرَفٍ مَرُومٍ", "فَلَا تَقْنَعْ بِمَا دُونَ النُّجُومِ"),
        PresetPoem("الكامل", "Kāmil", "وَلَقَدْ شَفَى نَفْسِي وَأَبْرَأَ سُقْمَهَا", "قِيلُ الْفَوَارِسِ وَيْكَ عَنْتَرَ أَقْدِمِ"),
        PresetPoem("الهزج", "Hazaj", "سَلَامٌ مِنْ سَيَارَاتٍ", "تُحَيِّي كُلَّ مَنْ جَاءَ"),
        PresetPoem("الرجز", "Rajaz", "مَا هَاجَ أَحْزَانًا وَشَجْوًا قَدْ شَجَا", "مِنْ طَلَلٍ كَالْأُتْحُمِيِّ أَنْهَجَا"),
        PresetPoem("الرمل", "Ramal", "جَادَكَ الْغَيْثُ إِذَا الْغَيْثُ هَمَى", "يَا زَمَانَ الْوَصْلِ بِالْأَنْدَلُسِ"),
        PresetPoem("السريع", "Sarīʿ", "جَاءَ شَقِيقٌ عَارِضًا رُمْحَهُ", "إِنَّ بَنِي عَمِّكَ فِيهِمْ رِمَاحْ"),
        PresetPoem("المنسرح", "Munsariḥ", "إِنَّ ابْنَ زَيْدٍ لَا زَالَ مُسْتَعْمِلًا", "لِلْخَيْرِ يُفْشِي فِي مِصْرِهِ الْعُرُفَا"),
        PresetPoem("الخفيف", "Khafīf", "أَيُّهَا الْمُنْكِحُ الثُّرَيَّا سُهَيْلًا", "عَمْرَكَ اللَّهَ كَيْفَ يَلْتَقِيَانِ"),
        PresetPoem("المضارع", "Muḍāriʿ", "دَعَانِي إِلَى سُعَادَ", "دَوَاعِي هَوَى سُعَادَا"),
        PresetPoem("المقتضب", "Muqtaḍab", "أَقْبَلَتْ فَلَاحَ لَهَا", "عَارِضَانِ كَالْبَرَدِ"),
        PresetPoem("المجتث", "Mujtathth", "الْبَطْنُ مِنْهَا خَمِيصٌ", "وَالْوَجْهُ مِثْلُ الْهِلَالِ"),
        PresetPoem("المتقارب", "Mutaqārib", "وَمَنْ يَتَهَيَّبْ صُعُودَ الْجِبَالِ", "يَعِشْ أَبَدَ الدَّهْرِ بَيْنَ الْحُفَرِ"),
        PresetPoem("المتدارك", "Mutadārik", "يَا لَيْلُ الصَّبُّ مَتَى غَدُهُ", "أَقِيَامُ السَّاعَةِ مَوْعِدُهُ")
    )
}
