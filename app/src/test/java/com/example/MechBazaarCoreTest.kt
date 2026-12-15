package com.example

import com.example.core.GeoLocationUtils
import com.example.core.ImageUploadValidator
import com.example.core.MechLocalization
import com.example.core.SupportedIndianLanguages
import com.example.data.model.Listing
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.MechBazaarViewModel
import com.example.ui.viewmodel.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MechBazaarCoreTest {

    @Test
    fun `coordinate rounding preserves privacy to approx 1km`() {
        val roundedLat = GeoLocationUtils.roundApproxCoord(28.654321)
        val roundedLng = GeoLocationUtils.roundApproxCoord(77.198765)
        assertEquals(28.65, roundedLat, 0.0001)
        assertEquals(77.20, roundedLng, 0.0001)
    }

    @Test
    fun `geohash encoding and distance filtering rank nearest mechanics first`() {
        val delhiHub = GeoLocationUtils.indianCityHubs.first { it.city == "New Delhi" }
        val noidaHub = GeoLocationUtils.indianCityHubs.first { it.city == "Noida" }
        val mumbaiHub = GeoLocationUtils.indianCityHubs.first { it.city == "Mumbai" }

        val buyerLoc = GeoLocationUtils.buildSearchLocation(delhiHub)

        val delhiListing = Listing(
            id = "l_delhi",
            sellerId = "s1",
            title = "Samsung A52 Original Display",
            brand = "Samsung",
            phoneModel = "A52",
            categoryId = "mobile_displays",
            qualityGrade = "ORIGINAL",
            priceInr = 4200,
            city = delhiHub.city,
            approxLat = delhiHub.lat,
            approxLng = delhiHub.lng,
            geohash = GeoLocationUtils.encodeGeohash(delhiHub.lat, delhiHub.lng, 5),
            status = "ACTIVE"
        )
        val noidaListing = Listing(
            id = "l_noida",
            sellerId = "s2",
            title = "Redmi Note 10 Pro Motherboard",
            brand = "Xiaomi / Redmi",
            phoneModel = "Note 10 Pro",
            categoryId = "motherboards",
            qualityGrade = "ORIGINAL",
            priceInr = 5800,
            city = noidaHub.city,
            approxLat = noidaHub.lat,
            approxLng = noidaHub.lng,
            geohash = GeoLocationUtils.encodeGeohash(noidaHub.lat, noidaHub.lng, 5),
            status = "ACTIVE"
        )
        val mumbaiListing = Listing(
            id = "l_mumbai",
            sellerId = "s3",
            title = "iPhone 11 Back Camera",
            brand = "Apple iPhone",
            phoneModel = "11",
            categoryId = "mobile_parts",
            qualityGrade = "ORIGINAL",
            priceInr = 2900,
            city = mumbaiHub.city,
            approxLat = mumbaiHub.lat,
            approxLng = mumbaiHub.lng,
            geohash = GeoLocationUtils.encodeGeohash(mumbaiHub.lat, mumbaiHub.lng, 5),
            status = "ACTIVE"
        )

        val all = listOf(mumbaiListing, noidaListing, delhiListing)

        // Default 25 KM radius should include Delhi + Noida (~15 km) and exclude Mumbai (~1150 km)
        val within25Km = MechBazaarViewModel.filterAndDistanceRankListings(all, buyerLoc, 25)
        assertEquals(2, within25Km.size)
        assertEquals("l_delhi", within25Km[0].listing.id)
        assertEquals("l_noida", within25Km[1].listing.id)

        // Strict 5 KM radius includes only Delhi
        val within5Km = MechBazaarViewModel.filterAndDistanceRankListings(all, buyerLoc, 5)
        assertEquals(1, within5Km.size)
        assertEquals("l_delhi", within5Km[0].listing.id)

        // All India (9999) includes all 3 sorted nearest first
        val allIndia = MechBazaarViewModel.filterAndDistanceRankListings(all, buyerLoc, 9999)
        assertEquals(3, allIndia.size)
        assertEquals("l_mumbai", allIndia[2].listing.id)
    }

    @Test
    fun `advanced search filters by brand model quality price and sort order`() {
        val delhiHub = GeoLocationUtils.indianCityHubs.first { it.city == "New Delhi" }
        val buyerLoc = GeoLocationUtils.buildSearchLocation(delhiHub)

        val items = listOf(
            Listing(
                id = "a", sellerId = "s1", sellerVerified = true,
                title = "Samsung A52 Original Display", brand = "Samsung", phoneModel = "A52",
                categoryId = "mobile_displays", qualityGrade = "ORIGINAL", priceInr = 4500,
                approxLat = delhiHub.lat, approxLng = delhiHub.lng, geohash = "ttnfv", status = "ACTIVE"
            ),
            Listing(
                id = "b", sellerId = "s2", sellerVerified = false,
                title = "Samsung A52 Copy Display", brand = "Samsung", phoneModel = "A52",
                categoryId = "mobile_displays", qualityGrade = "COPY", priceInr = 1600,
                approxLat = delhiHub.lat, approxLng = delhiHub.lng, geohash = "ttnfv", status = "ACTIVE"
            )
        )
        val ranked = MechBazaarViewModel.filterAndDistanceRankListings(items, buyerLoc, 25)

        val verifiedOriginal = MechBazaarViewModel.applyExploreFilters(
            ranked,
            ExploreFilterState(
                query = "Samsung A52",
                qualityGrade = "ORIGINAL",
                verifiedSellersOnly = true,
                minPriceInr = 2000L,
                maxPriceInr = 5000L
            )
        )
        assertEquals(1, verifiedOriginal.size)
        assertEquals("a", verifiedOriginal.first().listing.id)

        val lowestFirst = MechBazaarViewModel.applyExploreFilters(
            ranked,
            ExploreFilterState(sortOption = SortOption.LOWEST_PRICE)
        )
        assertEquals("b", lowestFirst.first().listing.id)
    }

    @Test
    fun `file upload validator blocks executable svg and oversized uploads`() {
        assertTrue(ImageUploadValidator.validateMimeAndSize("image/jpeg", 250_000).isSuccess)
        assertTrue(ImageUploadValidator.validateMimeAndSize("image/png", 500_000).isSuccess)
        assertTrue(ImageUploadValidator.validateMimeAndSize("image/webp", 120_000).isSuccess)

        assertFalse(ImageUploadValidator.validateMimeAndSize("application/octet-stream", 1024).isSuccess)
        assertFalse(ImageUploadValidator.validateMimeAndSize("image/svg+xml", 1024).isSuccess)
        assertFalse(ImageUploadValidator.validateMimeAndSize("text/html", 1024).isSuccess)
        assertFalse(ImageUploadValidator.validateMimeAndSize("image/jpeg", 0).isSuccess)
        assertFalse(ImageUploadValidator.validateMimeAndSize("image/jpeg", 8 * 1024 * 1024).isSuccess)
    }

    @Test
    fun `all 13 Indian languages are supported with non-empty taglines`() {
        assertEquals(13, SupportedIndianLanguages.size)
        SupportedIndianLanguages.forEach { lang ->
            val strings = MechLocalization.forLanguage(lang.code)
            assertTrue(strings.tagline.isNotBlank())
            assertTrue(strings.navHome.isNotBlank())
        }
    }
}
