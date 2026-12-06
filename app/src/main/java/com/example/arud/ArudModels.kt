package com.example.arud

/**
 * Converts internal binary ramz ('1' = mutaharrik, '0' = sakin/mad, '?' = unknown)
 * into Arabic RTL Ramz using 'ا' for huruf hidup and 'ه' for huruf mati.
 */
fun String.toArabicRamz(spaced: Boolean = true): String {
    val mapped = map { ch ->
        when (ch) {
            '1' -> 'ا'
            '0' -> 'ه'
            '?' -> '؟'
            else -> ch
        }
    }
    return if (spaced) mapped.joinToString(" ") else mapped.joinToString("")
}

data class CharUnit(
    val c: String,
    val m: String
)

data class KitabahItem(
    val c: String,
    var v: String, // "a", "u", "i", "0", "?", "M", "O"
    val tm: Boolean = false,
    val tw: Boolean = false,
    val ith: Boolean = false,
    val silah: Boolean = false,
    val wi: Int = 0
)

data class FootUnit(
    val c: String,
    var m: String,
    var b: Int, // 1 = mutaharrik, 0 = sakin
    val o: Int,
    var comp: Int,
    val add: Boolean = false
)

data class FootCompDef(
    val type: String,
    var gone: Boolean = false,
    val added: Boolean = false
)

data class FootEvent(
    val comp: Int,
    val t: String
)

data class FootTemplate(
    val units: MutableList<FootUnit>,
    val comps: MutableList<FootCompDef>,
    val ev: MutableList<FootEvent> = mutableListOf()
)

data class CompiledFoot(
    val base: String,
    val ops: List<String>,
    val bits: String,
    val name: String,
    val literal: String,
    val units: List<FootUnit>,
    val comps: List<FootCompDef>,
    val ev: List<FootEvent>,
    val cost: Int,
    val illa: Boolean,
    val label: String
)

data class DarbDef(
    val n: String,
    val ops: List<String>
)

data class ArudDef(
    val n: String,
    val ops: List<String>,
    val darb: List<DarbDef>
)

data class BahrVariant(
    val key: String,
    val lab: String,
    val shatr: Boolean = false,
    val feet: List<String>,
    val hashw: List<List<List<String>>>,
    val rh: List<List<String>> = emptyList(),
    val arud: List<ArudDef>,
    val rz: List<String> = emptyList()
)

data class BahrDef(
    val id: String,
    val ar: String,
    val translit: String,
    val variants: List<BahrVariant>
)

data class CompiledDarb(
    val n: String,
    val form: CompiledFoot,
    val rel: Boolean
)

data class CompiledArud(
    val n: String,
    val form: CompiledFoot,
    val rel: Boolean,
    val darb: List<CompiledDarb>
)

data class OpMeta(
    val op: String,
    val pt: String,
    val kind: String, // "زحاف" or "علة"
    val sub: String,
    val idDesc: String,
    val base: String
)

data class PresetPoem(
    val bahrArabic: String,
    val bahrTranslit: String,
    val sadr: String,
    val ajuz: String
)

enum class ComponentCategory {
    SABAB, WATAD, FASILAH
}

data class ComponentView(
    val type: String,
    val labelIndo: String,
    val category: ComponentCategory,
    val text: String,
    val bits: String,
    val ramzArabic: String,
    val changed: List<String>,
    val added: Boolean
)

data class FootView(
    val name: String,
    val literal: String,
    val asl: String,
    val aslKey: String,
    val bits: String,
    val ramzArabic: String,
    val text: String,
    val comps: List<ComponentView>,
    val ops: List<OpMeta>,
    val label: String,
    val illa: Boolean,
    val cost: Int,
    val roleLabel: String? = null
)

data class ShatrView(
    val title: String,
    val kitabahText: String,
    val ramzArabic: String,
    val tafilahText: String,
    val feet: List<FootView>
)

data class QafiyahInfo(
    val rawi: String,
    val type: String,
    val wasl: String?,
    val rdf: String?,
    val tas: String?
)

data class NearBahrMatch(
    val bahr: BahrDef,
    val variant: BahrVariant,
    val distance: Int,
    val totalLength: Int
)

data class CandidateView(
    val bahr: BahrDef,
    val variant: BahrVariant,
    val arudName: String?,
    val darbName: String?,
    val isShatr: Boolean,
    val cost: Double,
    val sides: List<ShatrView>,
    val qafiyah: QafiyahInfo?,
    val notes: List<String>,
    val salimCount: Int,
    val zihafCount: Int,
    val illahCount: Int
)

data class BaytAnalysisResult(
    val lines: List<String>,
    val isBayt: Boolean,
    val candidates: List<CandidateView>,
    val selectedIndex: Int = 0,
    val defaultKitabah: List<String> = emptyList(),
    val defaultRamzArabic: List<String> = emptyList(),
    val nearestMatches: List<NearBahrMatch> = emptyList(),
    val fromManualKitabah: Boolean = false
) {
    val selectedCandidate: CandidateView?
        get() = candidates.getOrNull(selectedIndex)
}
