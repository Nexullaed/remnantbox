package com.remnantbox.app.core.update

/** Compares release versions such as "v0.2.0" and "0.10.1". Anything unparseable is never "newer". */
object VersionComparator {

    /** "v1.2.3-beta+5" -> [1, 2, 3]. Returns null if the text is not a plain dotted number. */
    fun parse(version: String): List<Int>? {
        var text = version.trim()
        if (text.startsWith("v") || text.startsWith("V")) text = text.substring(1)
        val core = text.substringBefore('-').substringBefore('+')
        if (core.isEmpty()) return null

        val parts = core.split('.')
        if (parts.size > MAX_PARTS) return null
        val numbers = ArrayList<Int>(parts.size)
        for (part in parts) {
            if (part.isEmpty() || part.length > MAX_DIGITS || !part.all { it in '0'..'9' }) return null
            numbers.add(part.toInt())
        }
        return numbers
    }

    fun isNewer(candidate: String, current: String): Boolean {
        val a = parse(candidate) ?: return false
        val b = parse(current) ?: return false
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private const val MAX_PARTS = 4
    private const val MAX_DIGITS = 6
}
