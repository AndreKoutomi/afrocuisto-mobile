package com.afrocuisto.app.data

import com.afrocuisto.app.data.model.MarketCurrency
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketCurrencyTest {
    private fun shown(amount: Double, code: String) =
        MarketCurrency.fromCode(code)!!.format(amount).replace('\u202F', ' ').replace('\u00A0', ' ')

    @Test fun manyCurrenciesEachOnce() {
        val codes = MarketCurrency.listed.map { it.code }
        assertTrue("${codes.size}", codes.size >= 35)
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(MarketCurrency.listed.none { it.label(Locale.FRENCH) == it.code })
    }

    @Test fun whatWasStoredBeforeStillReads() {
        assertEquals(MarketCurrency.FCFA, MarketCurrency.fromCode("FCFA"))
        assertEquals(MarketCurrency.EUR, MarketCurrency.fromCode("EUR"))
        assertTrue(MarketCurrency.EUR !in MarketCurrency.listed)
        assertNull(MarketCurrency.fromCode("???"))
        assertNull(MarketCurrency.fromCode(null))
    }

    @Test fun aCurrencyIsFoundByItsCountry() {
        assertEquals("Ghana", MarketCurrency.fromCode("GHS")!!.country(Locale.FRENCH))
        assertTrue(MarketCurrency.listed.drop(1).all { it.country(Locale.FRENCH).length > 2 })
    }

    @Test fun centsOnlyWhereTheyExist() {
        assertEquals("12 500 FCFA", shown(12500.0, "FCFA"))
        assertEquals("3,50 €", shown(3.5, "EUR"))
        assertEquals("1 200,00 ₦", shown(1200.0, "NGN").replace("NGN", "₦"))
        assertTrue(shown(500.0, "GNF").startsWith("500 "))
    }
}
