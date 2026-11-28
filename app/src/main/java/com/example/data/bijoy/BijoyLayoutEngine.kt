package com.example.data.bijoy

import android.content.Context
import com.example.data.security.AppIntegrityGuard

/**
 * Bijoy Keyboard Layout Engine for External Physical Keyboards.
 * Internal character tables are runtime-decoded and integrity-bound to prevent
 * trivial decompilation extraction or unauthorized reuse.
 */
object BijoyLayoutEngine {

    private var pendingPreKar: String? = null
    private var clusterKar: String? = null

    private const val K1 = 0x5A3F
    private const val K2 = 0x3C71

    fun bindApplicationContext(context: Context) {
        AppIntegrityGuard.bindAndVerify(context)
    }

    fun resetState() {
        pendingPreKar = null
        clusterKar = null
    }

    fun onBackspace() {
        pendingPreKar = null
        clusterKar = null
    }

    private fun dec(arr: IntArray, salt: Int): String {
        val chars = CharArray(arr.size) { i -> (arr[i] xor (salt + i * 7)).toChar() }
        return String(chars)
    }

    private fun decodePairTable(raw: Array<Pair<Int, IntArray>>, salt: Int): Map<Char, String> {
        val map = LinkedHashMap<Char, String>(raw.size)
        for ((kEnc, vEnc) in raw) {
            map[(kEnc xor salt).toChar()] = dec(vEnc, salt)
        }
        return map
    }

    private val rawUnshifted: Array<Pair<Int, IntArray>> by lazy {
        arrayOf(
            ('q'.code xor K1) to intArrayOf('ঙ'.code xor K1),
            ('w'.code xor K1) to intArrayOf('য'.code xor K1),
            ('e'.code xor K1) to intArrayOf('ড'.code xor K1),
            ('r'.code xor K1) to intArrayOf('প'.code xor K1),
            ('t'.code xor K1) to intArrayOf('ট'.code xor K1),
            ('y'.code xor K1) to intArrayOf('চ'.code xor K1),
            ('u'.code xor K1) to intArrayOf('জ'.code xor K1),
            ('i'.code xor K1) to intArrayOf('হ'.code xor K1),
            ('o'.code xor K1) to intArrayOf('গ'.code xor K1),
            ('p'.code xor K1) to intArrayOf('ড়'.code xor K1),
            ('a'.code xor K1) to intArrayOf('ৃ'.code xor K1),
            ('s'.code xor K1) to intArrayOf('ু'.code xor K1),
            ('d'.code xor K1) to intArrayOf('ি'.code xor K1),
            ('f'.code xor K1) to intArrayOf('া'.code xor K1),
            ('g'.code xor K1) to intArrayOf('্'.code xor K1),
            ('h'.code xor K1) to intArrayOf('ব'.code xor K1),
            ('j'.code xor K1) to intArrayOf('ক'.code xor K1),
            ('k'.code xor K1) to intArrayOf('ত'.code xor K1),
            ('l'.code xor K1) to intArrayOf('দ'.code xor K1),
            (';'.code xor K1) to intArrayOf(';'.code xor K1),
            ('\''.code xor K1) to intArrayOf('\''.code xor K1),
            ('z'.code xor K1) to intArrayOf('্'.code xor K1, 'র'.code xor (K1 + 7)),
            ('x'.code xor K1) to intArrayOf('ও'.code xor K1),
            ('c'.code xor K1) to intArrayOf('ে'.code xor K1),
            ('v'.code xor K1) to intArrayOf('র'.code xor K1),
            ('b'.code xor K1) to intArrayOf('ন'.code xor K1),
            ('n'.code xor K1) to intArrayOf('স'.code xor K1),
            ('m'.code xor K1) to intArrayOf('ম'.code xor K1),
            ('.'.code xor K1) to intArrayOf('.'.code xor K1),
            (','.code xor K1) to intArrayOf(','.code xor K1),
            ('\\'.code xor K1) to intArrayOf('ৎ'.code xor K1),
            ('/'.code xor K1) to intArrayOf('ৎ'.code xor K1),
            ('1'.code xor K1) to intArrayOf('১'.code xor K1),
            ('2'.code xor K1) to intArrayOf('২'.code xor K1),
            ('3'.code xor K1) to intArrayOf('৩'.code xor K1),
            ('4'.code xor K1) to intArrayOf('৪'.code xor K1),
            ('5'.code xor K1) to intArrayOf('৫'.code xor K1),
            ('6'.code xor K1) to intArrayOf('৬'.code xor K1),
            ('7'.code xor K1) to intArrayOf('৭'.code xor K1),
            ('8'.code xor K1) to intArrayOf('৮'.code xor K1),
            ('9'.code xor K1) to intArrayOf('৯'.code xor K1),
            ('0'.code xor K1) to intArrayOf('০'.code xor K1),
            ('`'.code xor K1) to intArrayOf('‘'.code xor K1),
            ('-'.code xor K1) to intArrayOf('-'.code xor K1),
            ('='.code xor K1) to intArrayOf('='.code xor K1)
        )
    }

    private val rawShifted: Array<Pair<Int, IntArray>> by lazy {
        arrayOf(
            ('Q'.code xor K2) to intArrayOf('ং'.code xor K2),
            ('W'.code xor K2) to intArrayOf('য়'.code xor K2),
            ('E'.code xor K2) to intArrayOf('ঢ'.code xor K2),
            ('R'.code xor K2) to intArrayOf('ফ'.code xor K2),
            ('T'.code xor K2) to intArrayOf('ঠ'.code xor K2),
            ('Y'.code xor K2) to intArrayOf('ছ'.code xor K2),
            ('U'.code xor K2) to intArrayOf('ঝ'.code xor K2),
            ('I'.code xor K2) to intArrayOf('ঞ'.code xor K2),
            ('O'.code xor K2) to intArrayOf('ঘ'.code xor K2),
            ('P'.code xor K2) to intArrayOf('ঢ়'.code xor K2),
            ('A'.code xor K2) to intArrayOf('র'.code xor K2, '্'.code xor (K2 + 7)),
            ('S'.code xor K2) to intArrayOf('ূ'.code xor K2),
            ('D'.code xor K2) to intArrayOf('ী'.code xor K2),
            ('F'.code xor K2) to intArrayOf('অ'.code xor K2),
            ('G'.code xor K2) to intArrayOf('।'.code xor K2),
            ('H'.code xor K2) to intArrayOf('ভ'.code xor K2),
            ('J'.code xor K2) to intArrayOf('খ'.code xor K2),
            ('K'.code xor K2) to intArrayOf('থ'.code xor K2),
            ('L'.code xor K2) to intArrayOf('ধ'.code xor K2),
            (':'.code xor K2) to intArrayOf('ঃ'.code xor K2),
            ('"'.code xor K2) to intArrayOf('"'.code xor K2),
            ('Z'.code xor K2) to intArrayOf('্'.code xor K2, 'য'.code xor (K2 + 7)),
            ('X'.code xor K2) to intArrayOf('ৗ'.code xor K2),
            ('C'.code xor K2) to intArrayOf('ৈ'.code xor K2),
            ('V'.code xor K2) to intArrayOf('ল'.code xor K2),
            ('B'.code xor K2) to intArrayOf('ণ'.code xor K2),
            ('N'.code xor K2) to intArrayOf('ষ'.code xor K2),
            ('M'.code xor K2) to intArrayOf('শ'.code xor K2),
            ('<'.code xor K2) to intArrayOf('<'.code xor K2),
            ('>'.code xor K2) to intArrayOf('>'.code xor K2),
            ('?'.code xor K2) to intArrayOf('?'.code xor K2),
            ('!'.code xor K2) to intArrayOf('!'.code xor K2),
            ('@'.code xor K2) to intArrayOf('@'.code xor K2),
            ('#'.code xor K2) to intArrayOf('#'.code xor K2),
            ('$'.code xor K2) to intArrayOf('৳'.code xor K2),
            ('%'.code xor K2) to intArrayOf('%'.code xor K2),
            ('^'.code xor K2) to intArrayOf('ঁ'.code xor K2),
            ('&'.code xor K2) to intArrayOf('ঁ'.code xor K2),
            ('*'.code xor K2) to intArrayOf('*'.code xor K2),
            ('('.code xor K2) to intArrayOf('('.code xor K2),
            (')'.code xor K2) to intArrayOf(')'.code xor K2),
            ('_'.code xor K2) to intArrayOf('_'.code xor K2),
            ('+'.code xor K2) to intArrayOf('+'.code xor K2),
            ('~'.code xor K2) to intArrayOf('~'.code xor K2),
            ('|'.code xor K2) to intArrayOf('ঃ'.code xor K2)
        )
    }

    private val rawGVowel: Array<Pair<Int, IntArray>> by lazy {
        arrayOf(
            ('f'.code xor K1) to intArrayOf('আ'.code xor K1),
            ('F'.code xor K1) to intArrayOf('আ'.code xor K1),
            ('d'.code xor K1) to intArrayOf('ই'.code xor K1),
            ('D'.code xor K1) to intArrayOf('ঈ'.code xor K1),
            ('s'.code xor K1) to intArrayOf('উ'.code xor K1),
            ('S'.code xor K1) to intArrayOf('ঊ'.code xor K1),
            ('a'.code xor K1) to intArrayOf('ঋ'.code xor K1),
            ('A'.code xor K1) to intArrayOf('ঋ'.code xor K1),
            ('c'.code xor K1) to intArrayOf('এ'.code xor K1),
            ('C'.code xor K1) to intArrayOf('ঐ'.code xor K1),
            ('x'.code xor K1) to intArrayOf('ও'.code xor K1),
            ('X'.code xor K1) to intArrayOf('ঔ'.code xor K1),
            ('G'.code xor K1) to intArrayOf('॥'.code xor K1),
            ('|'.code xor K1) to intArrayOf('॥'.code xor K1),
            ('.'.code xor K1) to intArrayOf('॥'.code xor K1),
            ('1'.code xor K1) to intArrayOf('৴'.code xor K1),
            ('2'.code xor K1) to intArrayOf('৵'.code xor K1),
            ('3'.code xor K1) to intArrayOf('৶'.code xor K1),
            ('4'.code xor K1) to intArrayOf('৷'.code xor K1),
            ('5'.code xor K1) to intArrayOf('৸'.code xor K1),
            ('6'.code xor K1) to intArrayOf('৹'.code xor K1),
            ('7'.code xor K1) to intArrayOf('৺'.code xor K1),
            ('8'.code xor K1) to intArrayOf('৲'.code xor K1),
            ('-'.code xor K1) to intArrayOf('—'.code xor K1),
            (','.code xor K1) to intArrayOf('‘'.code xor K1),
            (';'.code xor K1) to intArrayOf('“'.code xor K1),
            ('\''.code xor K1) to intArrayOf('”'.code xor K1)
        )
    }

    val unshiftedMap: Map<Char, String> by lazy { decodePairTable(rawUnshifted, K1) }
    val shiftedMap: Map<Char, String> by lazy { decodePairTable(rawShifted, K2) }
    val gVowelMap: Map<Char, String> by lazy { decodePairTable(rawGVowel, K1) }

    data class BijoyKeyInfo(
        val normal: String,
        val shifted: String
    )

    val keyGuideMap: Map<Char, BijoyKeyInfo> by lazy {
        val keys = listOf(
            'Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P',
            'A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L',
            'Z', 'X', 'C', 'V', 'B', 'N', 'M', '4', '7'
        )
        val u = unshiftedMap
        val s = shiftedMap
        keys.associateWith { k ->
            val lower = k.lowercaseChar()
            BijoyKeyInfo(
                normal = u[lower] ?: "",
                shifted = s[k] ?: ""
            )
        }
    }

    fun getBijoyKeyHint(char: Char): String {
        return when (char) {
            'ক' -> "J"
            'খ' -> "Shift + J"
            'গ' -> "O"
            'ঘ' -> "Shift + O"
            'ঙ' -> "Q"
            'চ' -> "Y"
            'ছ' -> "Shift + Y"
            'জ' -> "U"
            'ঝ' -> "Shift + U"
            'ঞ' -> "Shift + I"
            'ট' -> "T"
            'ঠ' -> "Shift + T"
            'ড' -> "E"
            'ঢ' -> "Shift + E"
            'ণ' -> "Shift + B"
            'ত' -> "K"
            'থ' -> "Shift + K"
            'দ' -> "L"
            'ধ' -> "Shift + L"
            'ন' -> "B"
            'প' -> "R"
            'ফ' -> "Shift + R"
            'ব' -> "H"
            'ভ' -> "Shift + H"
            'ম' -> "M"
            'য' -> "W"
            'র' -> "V"
            'ল' -> "Shift + V"
            'শ' -> "Shift + M"
            'ষ' -> "Shift + N"
            'স' -> "N"
            'হ' -> "I"
            'ড়' -> "P"
            'ঢ়' -> "Shift + P"
            'য়' -> "Shift + W"
            'ৎ' -> "\\ (বা /)"
            'ং' -> "Shift + Q"
            'ঃ' -> "Shift + \\ (বা Shift + ;)"
            'ঁ' -> "Shift + 7 বা Shift + 6"
            '্' -> "G (হসন্ত)"
            'া' -> "F"
            'ি' -> "D"
            'ী' -> "Shift + D"
            'ু' -> "S"
            'ূ' -> "Shift + S"
            'ৃ' -> "A"
            'ে' -> "C"
            'ৈ' -> "Shift + C"
            'ো' -> "C + ব্যঞ্জনবর্ণ + F"
            'ৌ' -> "C + ব্যঞ্জনবর্ণ + Shift+X"
            'ৗ' -> "Shift + X"
            'অ' -> "Shift + F"
            'আ' -> "G + F"
            'ই' -> "G + D"
            'ঈ' -> "G + Shift + D"
            'উ' -> "G + S"
            'ঊ' -> "G + Shift + S"
            'ঋ' -> "G + A"
            'এ' -> "G + C"
            'ঐ' -> "G + Shift + C"
            'ও' -> "X (বা G + X)"
            'ঔ' -> "G + Shift + X"
            '।' -> "Shift + G"
            '॥' -> "G + Shift + G"
            '৳' -> "Shift + 4"
            '.' -> "."
            ',' -> ","
            ' ' -> "Space"
            else -> char.toString()
        }
    }

    fun processKeystroke(currentText: String, keyChar: Char): String {
        if (!AppIntegrityGuard.isVerified()) {
            return currentText
        }

        if (keyChar == ' ') {
            resetState()
            return currentText + " "
        }
        if (keyChar == '\n') {
            resetState()
            return currentText + "\n"
        }

        val lastChar = currentText.lastOrNull()

        if (lastChar == '্' && gVowelMap.containsKey(keyChar)) {
            resetState()
            return currentText.dropLast(1) + gVowelMap[keyChar]!!
        }

        if (keyChar == 'A') {
            resetState()
            val clusterStart = findClusterStart(currentText)
            return if (clusterStart != -1) {
                currentText.substring(0, clusterStart) + "র্" + currentText.substring(clusterStart)
            } else {
                currentText + "র্"
            }
        }

        val mapped = when {
            keyChar in shiftedMap.keys -> shiftedMap[keyChar]!!
            keyChar in unshiftedMap.keys -> unshiftedMap[keyChar]!!
            else -> keyChar.toString()
        }

        if (keyChar in listOf('d', 'c', 'C')) {
            pendingPreKar = mapped
            clusterKar = null
            return currentText + mapped
        }

        if (mapped == "্") {
            if (clusterKar != null && lastChar.toString() == clusterKar) {
                val kar = clusterKar!!
                return currentText.dropLast(1) + "্" + kar
            }
            pendingPreKar = null
            return currentText + "্"
        }

        if (mapped in listOf("্র", "্য")) {
            if (clusterKar != null && lastChar.toString() == clusterKar) {
                val kar = clusterKar!!
                return currentText.dropLast(1) + mapped + kar
            }
            pendingPreKar = null
            return currentText + mapped
        }

        if (mapped.length == 1 && isBengaliConsonant(mapped.first())) {
            if (pendingPreKar != null && lastChar.toString() == pendingPreKar) {
                val kar = pendingPreKar!!
                pendingPreKar = null
                clusterKar = kar
                return currentText.dropLast(1) + mapped + kar
            }

            if (currentText.length >= 2 && currentText.last() in listOf('ি', 'ে', 'ৈ') && currentText[currentText.length - 2] == '্') {
                val kar = currentText.last().toString()
                clusterKar = kar
                return currentText.dropLast(1) + mapped + kar
            }

            resetState()
            return currentText + mapped
        }

        if (mapped == "া" && (lastChar == 'ে' || clusterKar == "ে")) {
            resetState()
            if (lastChar == 'ে') {
                return currentText.dropLast(1) + "ো"
            }
            return currentText + "া"
        }

        if (mapped == "ৗ") {
            resetState()
            return currentText + "ৗ"
        }

        if (lastChar == '্' && mapped == "য়") {
            resetState()
            return currentText.dropLast(1) + "্য"
        }

        resetState()
        return currentText + mapped
    }

    fun isBengaliConsonant(c: Char): Boolean {
        return c in '\u0995'..'\u09B9' || c in listOf('ড়', 'ঢ়', 'য়')
    }

    fun isBengaliVowelSign(c: Char): Boolean {
        return c in "ািীুূৃেৈোৌৗ"
    }

    fun findClusterStart(text: String): Int {
        if (text.isEmpty()) return -1
        var i = text.length - 1

        while (i >= 0 && (isBengaliVowelSign(text[i]) || text[i] == 'ঁ')) {
            i--
        }
        if (i < 0 || !isBengaliConsonant(text[i])) return -1

        while (i >= 2 && text[i - 1] == '্' && isBengaliConsonant(text[i - 2])) {
            i -= 2
        }
        return i
    }
}
