package ao.ridehailing.driver.feature.auth

internal object PhoneNumber {
    fun normalize(raw: String): String? {
        val compact = raw.trim().replace(" ", "").replace("-", "").replace("(", "").replace(")", "")
        if (compact.isEmpty()) return null
        val e164 = if (compact.startsWith("00")) "+${compact.drop(2)}" else compact
        if (!e164.startsWith("+")) return null
        val digits = e164.drop(1)
        if (digits.length !in 8..15) return null
        if (digits.first() == '0') return null
        if (digits.any { !it.isDigit() }) return null
        return "+$digits"
    }
}
