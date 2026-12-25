package com.afrocuisto.app.data.model

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Money of the prices noted at the market. [code] is what is stored. */
data class MarketCurrency private constructor(val code: String) {
    /** The CFA franc has one ISO code per zone and a single name for everyone who uses it. */
    private val iso: Currency get() = Currency.getInstance(if (code == FCFA_CODE) "XOF" else code)

    val symbol: String get() = if (code == FCFA_CODE) FCFA_CODE else iso.getSymbol(Locale.FRANCE)

    fun label(locale: Locale): String = when {
        code != FCFA_CODE -> iso.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
        locale.language == "en" -> "CFA franc"
        locale.language == "es" -> "Franco CFA"
        else -> "Franc CFA"
    }

    /** Country of the currency, which its code starts with. Empty for the CFA franc, shared by several. */
    fun country(locale: Locale): String = if (code == FCFA_CODE) "" else Locale("", code.take(2)).getDisplayCountry(locale)

    /** No cents where nobody uses them. */
    fun format(amount: Double): String {
        val digits = iso.defaultFractionDigits.coerceIn(0, 2)
        val number = NumberFormat.getNumberInstance(Locale.FRANCE).apply {
            minimumFractionDigits = digits
            maximumFractionDigits = digits
        }
        return "${number.format(amount)} $symbol"
    }

    companion object {
        private const val FCFA_CODE = "FCFA"

        val FCFA = MarketCurrency(FCFA_CODE)
        val EUR = MarketCurrency("EUR")

        /** Offered in the profile. */
        val listed: List<MarketCurrency> = listOf(FCFA) + known(
            "AOA BIF BWP CDF CVE DJF DZD EGP ERN ETB GHS GMD GNF KES KMF LRD LSL LYD MAD MGA MRU MUR MWK MZN NAD NGN RWF " +
                "SCR SDG SLE SOS SSP STN SZL TND TZS UGX ZAR ZMW"
        )

        /** The euro is no longer offered, but whoever chose it keeps it. */
        fun fromCode(code: String?): MarketCurrency? = (listed + EUR).firstOrNull { it.code == code }

        /** An old Android may not know the most recent codes. */
        private fun known(codes: String): List<MarketCurrency> =
            codes.split(" ").filter { runCatching { Currency.getInstance(it) }.isSuccess }.map(::MarketCurrency)
    }
}
