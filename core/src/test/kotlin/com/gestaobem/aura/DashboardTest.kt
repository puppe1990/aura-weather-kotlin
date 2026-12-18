package com.gestaobem.aura

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardTest {
  @Test
  fun layoutDefaultsWhenStorageIsEmptyOrInvalid() {
    assertEquals(DEFAULT_LAYOUT, parseDashboardLayout(null))
    assertEquals(DEFAULT_LAYOUT, parseDashboardLayout("not-json"))
    assertEquals(DEFAULT_LAYOUT, parseDashboardLayout("[]"))
  }

  @Test
  fun layoutKeepsValidOrderAppendsMissingSectionsAndDropsDuplicates() {
    val layout =
      parseDashboardLayout(
        """{"order":["radar","clock","radar","bogus"]}""",
      )
    assertEquals(
      listOf(
        DashboardSection.RADAR,
        DashboardSection.CLOCK,
        DashboardSection.CURRENT,
        DashboardSection.HOURLY,
        DashboardSection.METRICS,
        DashboardSection.OUTLOOK,
      ),
      layout.order,
    )
    assertEquals(DEFAULT_LAYOUT.sizes, layout.sizes)
  }

  @Test
  fun layoutAcceptsSizesOneToThreeAndFallsBackForInvalidValues() {
    val layout =
      parseDashboardLayout(
        """{"sizes":{"clock":3,"radar":2,"hourly":9,"metrics":"x"}}""",
      )
    assertEquals(3, layout.sizes[DashboardSection.CLOCK])
    assertEquals(2, layout.sizes[DashboardSection.RADAR])
    assertEquals(1, layout.sizes[DashboardSection.HOURLY])
    assertEquals(1, layout.sizes[DashboardSection.METRICS])
  }

  @Test
  fun sectionSizesCycleOneTwoThreeOne() {
    assertEquals(2, nextSectionSize(1))
    assertEquals(3, nextSectionSize(2))
    assertEquals(1, nextSectionSize(3))
  }

  @Test
  fun hiddenSectionsParseFromStorageAndDropUnknownValues() {
    assertEquals(emptyList<DashboardSection>(), parseHiddenSections(null))
    assertEquals(emptyList<DashboardSection>(), parseHiddenSections("not-json"))
    assertEquals(emptyList<DashboardSection>(), parseHiddenSections("""{"clock":true}"""))
    assertEquals(
      listOf(DashboardSection.CLOCK, DashboardSection.RADAR),
      parseHiddenSections("""["clock","radar","bogus",7]"""),
    )
    assertEquals(
      DashboardSection.entries,
      parseHiddenSections(
        DashboardSection.entries.joinToString(prefix = "[", postfix = "]") { "\"${it.wire}\"" },
      ),
    )
  }

  @Test
  fun fontScaleParsesOnlySupportedValues() {
    assertEquals(1.0, parseFontScale(null), 0.0)
    assertEquals(1.0, parseFontScale("nope"), 0.0)
    assertEquals(1.15, parseFontScale("1.15"), 0.0)
    assertEquals(1.3, parseFontScale("1.3"), 0.0)
    assertEquals(1.0, parseFontScale("2"), 0.0)
  }

  @Test
  fun storedSelectionParsesCityAndNeighborhood() {
    val parsed =
      parseStoredSelection(
        """
        {
          "id": "sao-paulo-bairro-mooca",
          "name": "Mooca",
          "countryCode": "BR",
          "admin1": "São Paulo",
          "latitude": -23.56135,
          "longitude": -46.59641,
          "timezoneOffsetMinutes": -180,
          "kind": "bairro"
        }
        """.trimIndent(),
      )
    assertNotNull(parsed)
    assertEquals("sao-paulo-bairro-mooca", parsed!!.id)
    assertEquals("Mooca", parsed.name)
    assertEquals("BR", parsed.countryCode)
    assertEquals("São Paulo", parsed.admin1)
    assertEquals(-23.56135, parsed.latitude, 0.0)
    assertEquals(-46.59641, parsed.longitude, 0.0)
    assertEquals(-180, parsed.timezoneOffsetMinutes)
    assertEquals("bairro", parsed.kind)
  }

  @Test
  fun storedSelectionRejectsInvalidAndFillsMissingId() {
    assertNull(parseStoredSelection(null))
    assertNull(parseStoredSelection("not-json"))
    assertNull(parseStoredSelection("{}"))
    assertNull(
      parseStoredSelection("""{"name":"Mooca","countryCode":"BR","latitude":"x","longitude":-46.6}"""),
    )
    val filled =
      parseStoredSelection(
        """{"name":"Pinheiros","countryCode":"BR","latitude":-23.56,"longitude":-46.69}""",
      )
    assertNotNull(filled)
    assertEquals("geo--23.5600--46.6900", filled!!.id)
    assertNull(filled.admin1)
    assertNull(filled.timezoneOffsetMinutes)
    assertNull(filled.kind)
  }

  @Test
  fun placeNamesNormalizeAccentsAndCase() {
    assertEquals("tatuape", normalizePlaceName("  Tatuapé "))
    assertEquals("agua branca", normalizePlaceName("Água Branca"))
  }

  @Test
  fun searchesSaoPauloNeighborhoodsAccentInsensitively() {
    val tatuape = searchSaoPauloNeighborhoods("tatuape")
    assertEquals("Tatuapé", tatuape[0].name)
    assertEquals("bairro", tatuape[0].kind)
    assertEquals("BR", tatuape[0].countryCode)
    assertEquals("São Paulo", tatuape[0].admin1)

    val aguaBranca = searchSaoPauloNeighborhoods("agua branca")
    assertTrue(aguaBranca.any { it.name == "Água Branca" })
    assertEquals(0, searchSaoPauloNeighborhoods("m").size)
    assertEquals("Mooca", searchSaoPauloNeighborhoods("mooca")[0].name)
  }

  @Test
  fun neighborhoodPrefixMatchesRankBeforeSubstringMatches() {
    val results = searchSaoPauloNeighborhoods("vila")
    assertTrue(results.isNotEmpty())
    assertTrue(results.all { normalizePlaceName(it.name).contains("vila") })
    assertTrue(normalizePlaceName(results[0].name).startsWith("vila"))
  }

  @Test
  fun reverseGeocodePrefersNeighborhoodDistrictName() {
    val data =
      org.json.JSONObject(
        """
        {
          "city": "Região Metropolitana de São Paulo",
          "locality": "São Paulo",
          "principalSubdivision": "São Paulo",
          "countryCode": "BR",
          "localityInfo": {
            "administrative": [
              {"order": 2, "name": "Brasil", "description": "país na América do Sul"},
              {"order": 5, "name": "Região Sudeste do Brasil", "description": "Região do Brasil"},
              {"order": 6, "name": "São Paulo", "description": "unidade federativa do Brasil"},
              {"order": 11, "name": "São Paulo", "description": "cidade mais populosa do Brasil"},
              {"order": 12, "name": "Mooca", "description": "distrito da cidade de São Paulo"}
            ]
          }
        }
        """.trimIndent(),
      )
    assertEquals(
      ReverseGeocodeResult("Mooca", "São Paulo", "BR"),
      parseReverseGeocode(data),
    )
  }

  @Test
  fun reverseGeocodeFallsBackToCityLocality() {
    val data =
      org.json.JSONObject(
        """{"locality":"Lisboa","principalSubdivision":"Lisboa","countryCode":"PT"}""",
      )
    assertEquals(
      ReverseGeocodeResult("Lisboa", "Lisboa", "PT"),
      parseReverseGeocode(data),
    )
    assertNull(parseReverseGeocode(null))
    assertNull(parseReverseGeocode(org.json.JSONObject("{}")))
  }
}
