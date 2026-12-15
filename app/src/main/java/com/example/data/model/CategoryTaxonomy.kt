package com.example.data.model

object CategoryTaxonomy {
    val defaultCategories: List<CategoryDoc> = listOf(
        CategoryDoc(
            id = "mobile_displays",
            code = "mobile_displays",
            name = "Mobile Displays",
            iconKey = "display",
            subcategories = listOf(
                "Original Display",
                "Refurbished Display",
                "Compatible Display",
                "Copy Display",
                "Touch Glass",
                "Display Combo"
            ),
            sortOrder = 1L,
            active = true
        ),
        CategoryDoc(
            id = "motherboards",
            code = "motherboards",
            name = "Motherboards",
            iconKey = "motherboard",
            subcategories = listOf(
                "Working Motherboard",
                "Dead Motherboard",
                "Short Motherboard",
                "Water-Damaged Motherboard",
                "Repairable Motherboard"
            ),
            sortOrder = 2L,
            active = true
        ),
        CategoryDoc(
            id = "mobile_parts",
            code = "mobile_parts",
            name = "Mobile Parts",
            iconKey = "parts",
            subcategories = listOf(
                "Charging Board",
                "Camera",
                "Battery",
                "Speaker",
                "Earpiece",
                "Fingerprint Sensor",
                "Flex Cable",
                "Power Button",
                "Volume Button",
                "SIM Tray",
                "Back Panel",
                "Frame",
                "Other Components"
            ),
            sortOrder = 3L,
            active = true
        ),
        CategoryDoc(
            id = "dead_used_phones",
            code = "dead_used_phones",
            name = "Dead & Used Phones",
            iconKey = "dead_phone",
            subcategories = listOf(
                "Dead Phones",
                "Used Phones",
                "Screen-Damaged Phones",
                "Board-Damaged Phones",
                "Water-Damaged Phones",
                "For Spare Parts Only"
            ),
            sortOrder = 4L,
            active = true
        ),
        CategoryDoc(
            id = "repair_tools",
            code = "repair_tools",
            name = "Repairing Tools & Equipment",
            iconKey = "tools",
            subcategories = listOf(
                "DC Power Supply",
                "Multimeter",
                "Hot Air Station",
                "Soldering Station",
                "Microscope",
                "Other Repair Tools"
            ),
            sortOrder = 5L,
            active = true
        )
    )

    val popularBrands: List<String> = listOf(
        "Samsung", "Xiaomi / Redmi", "Apple iPhone", "Vivo", "Oppo", "Realme",
        "OnePlus", "Motorola", "Nothing", "Poco", "Infinix", "Tecno", "Nokia",
        "Google Pixel", "Generic / Tools"
    )

    val partConditions: List<Pair<String, String>> = listOf(
        "NEW" to "Unused Spare",
        "USED" to "Used",
        "PULL_OUT" to "Original Pull-Out",
        "FOR_PARTS" to "For Spare Parts Only",
        "FAULTY" to "Faulty / Repairable"
    )

    val qualityGrades: List<Pair<String, String>> = listOf(
        "ORIGINAL" to "Original (Seller Claim)",
        "REFURBISHED" to "Refurbished",
        "COMPATIBLE" to "Compatible",
        "COPY" to "Copy / Aftermarket"
    )

    val workingStatuses: List<Pair<String, String>> = listOf(
        "TESTED_BY_SELLER" to "Seller Checked on Bench",
        "WORKING" to "Working",
        "UNTESTED" to "Untested (As-Is)",
        "REPAIRABLE" to "Repairable",
        "SHORT" to "Short Circuit",
        "WATER_DAMAGED" to "Water-Damaged",
        "DEAD" to "Dead / Non-Working"
    )

    val deliveryModes: List<Pair<String, String>> = listOf(
        "PICKUP" to "Shop Pickup Only",
        "SHIPPING" to "Independent Courier",
        "BOTH" to "Pickup or Courier"
    )

    val conditionChecklistOptions: List<String> = listOf(
        "No dead pixels / lines observed by seller",
        "Flex connector intact without tear",
        "No prior soldering / rework on IC",
        "No liquid damage indicators triggered",
        "Tested on bench DC power supply",
        "Original service-pack pull-out",
        "Includes frame / bracket",
        "Sold strictly as-is for spare components"
    )

    val reportReasons: List<String> = listOf(
        "Incorrect or misleading quality claim",
        "Suspected fake or non-repair product",
        "Wrong phone model / inaccurate description",
        "Requesting advance online payment / scam risk",
        "Abusive behavior or spam",
        "Item already sold or unavailable"
    )

    fun buildSearchKeywords(vararg inputs: String): List<String> {
        return inputs
            .flatMap { it.lowercase().split(Regex("[^a-z0-9]+")) }
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
            .take(20)
    }

    fun qualityLabel(code: String): String =
        qualityGrades.firstOrNull { it.first == code }?.second ?: code

    fun conditionLabel(code: String): String =
        partConditions.firstOrNull { it.first == code }?.second ?: code

    fun workingStatusLabel(code: String): String =
        workingStatuses.firstOrNull { it.first == code }?.second ?: code

    fun deliveryLabel(code: String): String =
        deliveryModes.firstOrNull { it.first == code }?.second ?: code
}
