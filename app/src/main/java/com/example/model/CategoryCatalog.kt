package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ChildFriendly
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PedalBike
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector

data class SubcategoryOption(
    val id: String,
    val categoryId: String,
    val nameEn: String,
    val nameHi: String,
    val isActive: Boolean = true,
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.HINDI && nameHi.isNotBlank()) nameHi else nameEn
}

/**
 * Complete built-in catalog covering all 22 BUY SELL INDIA marketplace categories
 * and their subcategories, seamlessly merged with dynamic admin-managed Supabase rows.
 */
object CategoryCatalog {

    private fun sub(cat: MarketplaceCategory, slug: String, en: String, hi: String): SubcategoryOption =
        SubcategoryOption(
            id = "${cat.id}_$slug",
            categoryId = cat.id,
            nameEn = en,
            nameHi = hi,
        )

    val builtInSubcategories: List<SubcategoryOption> = buildList {
        // 1. Mobile & Tablets
        listOf(
            "android_mobile" to ("Android Mobile" to "एंड्रॉइड मोबाइल"),
            "iphone" to ("iPhone" to "आईफोन"),
            "samsung" to ("Samsung" to "सैमसंग"),
            "redmi" to ("Redmi" to "रेडमी"),
            "realme" to ("Realme" to "रियलमी"),
            "vivo" to ("Vivo" to "वीवो"),
            "oppo" to ("Oppo" to "ओप्पो"),
            "motorola" to ("Motorola" to "मोटोरोला"),
            "oneplus" to ("OnePlus" to "वनप्लस"),
            "other_phones" to ("Other Phones" to "अन्य फोन"),
            "tablets" to ("Tablets" to "टैबलेट"),
            "ipad" to ("iPad" to "आईपैड"),
            "chargers" to ("Chargers" to "चार्जर"),
            "earphones" to ("Earphones" to "ईयरफोन"),
            "headphones" to ("Headphones" to "हेडफोन"),
            "smart_watches" to ("Smart Watches" to "स्मार्ट वॉच"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.MOBILE_TABLETS, slug, names.first, names.second)) }

        // 2. Electronics
        listOf(
            "led_tv" to ("LED TV" to "एलईडी टीवी"),
            "smart_tv" to ("Smart TV" to "स्मार्ट टीवी"),
            "refrigerator" to ("Refrigerator" to "फ्रिज"),
            "washing_machine" to ("Washing Machine" to "वाशिंग मशीन"),
            "air_conditioner" to ("Air Conditioner" to "एयर कंडीशनर (एसी)"),
            "cooler" to ("Cooler" to "कूलर"),
            "fan" to ("Fan" to "पंखा"),
            "microwave" to ("Microwave" to "माइक्रोवेव"),
            "water_purifier" to ("Water Purifier" to "वॉटर प्यूरीफायर"),
            "speakers" to ("Speakers" to "स्पीकर"),
            "home_theatre" to ("Home Theatre" to "होम थिएटर"),
            "camera" to ("Camera" to "कैमरा"),
            "dslr" to ("DSLR" to "डीएसएलआर कैमरा"),
            "cctv" to ("CCTV" to "सीसीटीवी"),
            "projector" to ("Projector" to "प्रोजेक्टर"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.ELECTRONICS, slug, names.first, names.second)) }

        // 3. Laptop & Computers
        listOf(
            "laptop" to ("Laptop" to "लैपटॉप"),
            "desktop" to ("Desktop" to "डेस्कटॉप"),
            "monitor" to ("Monitor" to "मॉनिटर"),
            "keyboard" to ("Keyboard" to "कीबोर्ड"),
            "mouse" to ("Mouse" to "माउस"),
            "printer" to ("Printer" to "प्रिंटर"),
            "scanner" to ("Scanner" to "स्कैनर"),
            "gaming_pc" to ("Gaming PC" to "गेमिंग पीसी"),
            "computer_parts" to ("Computer Parts" to "कंप्यूटर पार्ट्स"),
            "hard_disk" to ("Hard Disk" to "हार्ड डिस्क"),
            "ssd" to ("SSD" to "एसएसडी"),
            "ram" to ("RAM" to "रैम"),
            "graphics_card" to ("Graphics Card" to "ग्राफिक्स कार्ड"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.LAPTOP_COMPUTERS, slug, names.first, names.second)) }

        // 4. Cars
        listOf(
            "maruti_suzuki" to ("Maruti Suzuki" to "मारुति सुजुकी"),
            "hyundai" to ("Hyundai" to "हुंडई"),
            "tata" to ("Tata" to "टाटा"),
            "mahindra" to ("Mahindra" to "महिंद्रा"),
            "honda" to ("Honda" to "होंडा"),
            "toyota" to ("Toyota" to "टोयोटा"),
            "kia" to ("Kia" to "किया"),
            "renault" to ("Renault" to "रेनॉल्ट"),
            "volkswagen" to ("Volkswagen" to "फॉक्सवैगन"),
            "skoda" to ("Skoda" to "स्कोडा"),
            "bmw" to ("BMW" to "बीएमडब्ल्यू"),
            "mercedes" to ("Mercedes-Benz" to "मर्सिडीज-बेंज"),
            "audi" to ("Audi" to "ऑडी"),
            "other_cars" to ("Other Cars" to "अन्य कारें"),
            "electric_cars" to ("Electric Cars" to "इलेक्ट्रिक कारें"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.CARS, slug, names.first, names.second)) }

        // 5. Bike & Scooter
        listOf(
            "motorcycle" to ("Motorcycle" to "मोटरसाइकिल"),
            "scooter" to ("Scooter" to "स्कूटर"),
            "electric_scooter" to ("Electric Scooter" to "इलेक्ट्रिक स्कूटर"),
            "sports_bike" to ("Sports Bike" to "स्पोर्ट्स बाइक"),
            "hero" to ("Hero" to "हीरो"),
            "honda" to ("Honda" to "होंडा"),
            "bajaj" to ("Bajaj" to "बजाज"),
            "tvs" to ("TVS" to "टीवीएस"),
            "royal_enfield" to ("Royal Enfield" to "रॉयल एनफील्ड"),
            "yamaha" to ("Yamaha" to "यामाहा"),
            "suzuki" to ("Suzuki" to "सुजुकी"),
            "ktm" to ("KTM" to "केटीएम"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.BIKE_SCOOTER, slug, names.first, names.second)) }

        // 6. Cycle
        listOf(
            "normal_bicycle" to ("Normal Bicycle" to "साधारण साइकिल"),
            "gear_cycle" to ("Gear Cycle" to "गियर साइकिल"),
            "mountain_bicycle" to ("Mountain Bicycle" to "माउंटेन साइकिल"),
            "kids_bicycle" to ("Kids Bicycle" to "बच्चों की साइकिल"),
            "electric_bicycle" to ("Electric Bicycle" to "इलेक्ट्रिक साइकिल"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.CYCLE, slug, names.first, names.second)) }

        // 7. Home & Furniture
        listOf(
            "sofa" to ("Sofa" to "सोफा"),
            "bed" to ("Bed" to "बेड / पलंग"),
            "mattress" to ("Mattress" to "गद्दा"),
            "wardrobe" to ("Wardrobe" to "वार्डरोब"),
            "almirah" to ("Almirah" to "अलमारी"),
            "table" to ("Table" to "मेज / टेबल"),
            "chair" to ("Chair" to "कुर्सी"),
            "dining_table" to ("Dining Table" to "डाइनिंग टेबल"),
            "dressing_table" to ("Dressing Table" to "ड्रेसिंग टेबल"),
            "kitchen_furniture" to ("Kitchen Furniture" to "किचन फर्नीचर"),
            "office_furniture" to ("Office Furniture" to "ऑफिस फर्नीचर"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.HOME_FURNITURE, slug, names.first, names.second)) }

        // 8. Home Appliances
        listOf(
            "mixer_grinder" to ("Mixer Grinder" to "मिक्सर ग्राइंडर"),
            "juicer" to ("Juicer" to "जूसर"),
            "gas_stove" to ("Gas Stove" to "गैस चूल्हा"),
            "induction" to ("Induction" to "इंडक्शन"),
            "geyser" to ("Geyser" to "गीजर"),
            "iron" to ("Iron" to "इस्त्री / आयरन"),
            "vacuum_cleaner" to ("Vacuum Cleaner" to "वैक्यूम क्लीनर"),
            "sewing_machine" to ("Sewing Machine" to "सिलाई मशीन"),
            "water_cooler" to ("Water Cooler" to "वॉटर कूलर"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.HOME_APPLIANCES, slug, names.first, names.second)) }

        // 9. Fashion & Clothing
        listOf(
            "mens_clothing" to ("Men's Clothing" to "पुरुषों के कपड़े"),
            "womens_clothing" to ("Women's Clothing" to "महिलाओं के कपड़े"),
            "kids_clothing" to ("Kids Clothing" to "बच्चों के कपड़े"),
            "saree" to ("Saree" to "साड़ी"),
            "suit" to ("Suit" to "सूट"),
            "shirt" to ("Shirt" to "शर्ट"),
            "t_shirt" to ("T-Shirt" to "टी-शर्ट"),
            "jeans" to ("Jeans" to "जींस"),
            "shoes" to ("Shoes" to "जूते"),
            "sandals" to ("Sandals" to "सैंडल"),
            "bags" to ("Bags" to "बैग"),
            "watches" to ("Watches" to "घड़ियां"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.FASHION_CLOTHING, slug, names.first, names.second)) }

        // 10. Books & Education
        listOf(
            "school_books" to ("School Books" to "स्कूल की किताबें"),
            "college_books" to ("College Books" to "कॉलेज की किताबें"),
            "competitive_books" to ("Competitive Exam Books" to "प्रतियोगी परीक्षा की किताबें"),
            "engineering_books" to ("Engineering Books" to "इंजीनियरिंग की किताबें"),
            "medical_books" to ("Medical Books" to "मेडिकल की किताबें"),
            "novels" to ("Novels" to "उपन्यास"),
            "story_books" to ("Story Books" to "कहानी की किताबें"),
            "childrens_books" to ("Children's Books" to "बच्चों की किताबें"),
            "study_material" to ("Study Material" to "अध्ययन सामग्री"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.BOOKS_EDUCATION, slug, names.first, names.second)) }

        // 11. Sports & Fitness
        listOf(
            "cricket_kit" to ("Cricket Kit" to "क्रिकेट किट"),
            "bat" to ("Bat" to "बल्ला / बैट"),
            "ball" to ("Ball" to "गेंद / बॉल"),
            "football" to ("Football" to "फुटबॉल"),
            "badminton" to ("Badminton" to "बैडमिंटन"),
            "tennis" to ("Tennis" to "टेनिस"),
            "gym_equipment" to ("Gym Equipment" to "जिम उपकरण"),
            "treadmill" to ("Treadmill" to "ट्रेडमिल"),
            "dumbbells" to ("Dumbbells" to "डंबल"),
            "exercise_cycle" to ("Exercise Cycle" to "एक्सरसाइज साइकिल"),
            "sports_shoes" to ("Sports Shoes" to "स्पोर्ट्स शूज"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.SPORTS_FITNESS, slug, names.first, names.second)) }

        // 12. Agriculture & Farming
        listOf(
            "tractor" to ("Tractor" to "ट्रैक्टर"),
            "rotavator" to ("Rotavator" to "रोटावेटर"),
            "cultivator" to ("Cultivator" to "कल्टीवेटर"),
            "harvester" to ("Harvester" to "हार्वेस्टर"),
            "thresher" to ("Thresher" to "थ्रेशर"),
            "agri_pump" to ("Agricultural Pump" to "कृषि पंप"),
            "water_pump" to ("Water Pump" to "वाटर पंप"),
            "sprayer" to ("Sprayer" to "स्प्रेयर"),
            "agri_tools" to ("Agricultural Tools" to "खेती के औजार"),
            "farming_equipment" to ("Farming Equipment" to "कृषि उपकरण"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.AGRICULTURE_FARMING, slug, names.first, names.second)) }

        // 13. Animals & Livestock
        listOf(
            "cow" to ("Cow" to "गाय"),
            "buffalo" to ("Buffalo" to "भैंस"),
            "goat" to ("Goat" to "बकरी"),
            "sheep" to ("Sheep" to "भेड़"),
            "horse" to ("Horse" to "घोड़ा"),
            "poultry" to ("Poultry" to "मुर्गी / पोल्ट्री"),
            "other_livestock" to ("Other Livestock" to "अन्य पशुधन"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.ANIMALS_LIVESTOCK, slug, names.first, names.second)) }

        // 14. Industrial & Commercial Equipment
        listOf(
            "generator" to ("Generator" to "जनरेटर"),
            "welding_machine" to ("Welding Machine" to "वेल्डिंग मशीन"),
            "compressor" to ("Compressor" to "कंप्रेसर"),
            "drilling_machine" to ("Drilling Machine" to "ड्रिलिंग मशीन"),
            "cutting_machine" to ("Cutting Machine" to "कटिंग मशीन"),
            "lathe_machine" to ("Lathe Machine" to "लेथ मशीन"),
            "commercial_fridge" to ("Commercial Refrigerator" to "कमर्शियल फ्रिज"),
            "shop_equipment" to ("Shop Equipment" to "दुकान का सामान"),
            "restaurant_equipment" to ("Restaurant Equipment" to "रेस्टोरेंट उपकरण"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.INDUSTRIAL_COMMERCIAL, slug, names.first, names.second)) }

        // 15. Tools & Hardware
        listOf(
            "hand_tools" to ("Hand Tools" to "हैंड टूल्स"),
            "power_tools" to ("Power Tools" to "पावर टूल्स"),
            "drill_machine" to ("Drill Machine" to "ड्रिल मशीन"),
            "grinder" to ("Grinder" to "ग्राइंडर"),
            "welding_tools" to ("Welding Tools" to "वेल्डिंग टूल्स"),
            "plumbing_tools" to ("Plumbing Tools" to "प्लंबिंग टूल्स"),
            "electrical_tools" to ("Electrical Tools" to "इलेक्ट्रिकल टूल्स"),
            "construction_tools" to ("Construction Tools" to "निर्माण औजार"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.TOOLS_HARDWARE, slug, names.first, names.second)) }

        // 16. Baby & Kids Products
        listOf(
            "baby_bed" to ("Baby Bed" to "बेबी बेड"),
            "baby_stroller" to ("Baby Stroller" to "बेबी स्ट्रॉलर"),
            "baby_walker" to ("Baby Walker" to "बेबी वॉकर"),
            "toys" to ("Toys" to "खिलौने"),
            "kids_cycle" to ("Kids Bicycle" to "बच्चों की साइकिल"),
            "baby_furniture" to ("Baby Furniture" to "बेबी फर्नीचर"),
            "baby_accessories" to ("Baby Accessories" to "बेबी एक्सेसरीज"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.BABY_KIDS, slug, names.first, names.second)) }

        // 17. Musical Instruments
        listOf(
            "guitar" to ("Guitar" to "गिटार"),
            "keyboard" to ("Keyboard" to "कीबोर्ड"),
            "piano" to ("Piano" to "पियानो"),
            "drum" to ("Drum" to "ड्रम"),
            "harmonium" to ("Harmonium" to "हारमोनियम"),
            "tabla" to ("Tabla" to "तबला"),
            "flute" to ("Flute" to "बांसुरी"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.MUSICAL_INSTRUMENTS, slug, names.first, names.second)) }

        // 18. Kitchen & Dining
        listOf(
            "utensils" to ("Utensils" to "बर्तन"),
            "cookware" to ("Cookware" to "कुकवेयर"),
            "dining_items" to ("Dining Items" to "डाइनिंग आइटम"),
            "kitchen_storage" to ("Kitchen Storage" to "किचन स्टोरेज"),
            "kitchen_appliances" to ("Kitchen Appliances" to "किचन उपकरण"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.KITCHEN_DINING, slug, names.first, names.second)) }

        // 19. Building & Construction Material
        listOf(
            "doors" to ("Doors" to "दरवाजे"),
            "windows" to ("Windows" to "खिड़कियां"),
            "bricks" to ("Bricks" to "ईंटें"),
            "tiles" to ("Tiles" to "टाइल्स"),
            "cement" to ("Cement" to "सीमेंट"),
            "iron_materials" to ("Iron Materials" to "लोहे की सामग्री"),
            "steel_materials" to ("Steel Materials" to "स्टील सामग्री"),
            "wooden_materials" to ("Wooden Materials" to "लकड़ी की सामग्री"),
            "sanitary_items" to ("Sanitary Items" to "सैनिटरी आइटम"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.BUILDING_MATERIAL, slug, names.first, names.second)) }

        // 20. Property & Real Estate
        listOf(
            "houses_sale" to ("Houses & Villas" to "मकान और विला"),
            "flats_apartments" to ("Flats & Apartments" to "फ्लैट और अपार्टमेंट"),
            "plots_land" to ("Plots & Land" to "प्लॉट और जमीन"),
            "rent_rooms" to ("Rent / PG / Rooms" to "किराए पर कमरे / पीजी"),
            "shops_offices" to ("Shops & Offices" to "दुकान और ऑफिस"),
            "commercial_property" to ("Commercial Property" to "कमर्शियल प्रॉपर्टी"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.PROPERTY_REAL_ESTATE, slug, names.first, names.second)) }

        // 21. Services
        listOf(
            "repair_service" to ("Electronics Repair" to "इलेक्ट्रॉनिक्स रिपेयर"),
            "home_service" to ("Plumber / Electrician" to "प्लंबर / इलेक्ट्रीशियन"),
            "tutoring" to ("Education & Tutoring" to "शिक्षा और ट्यूशन"),
            "transport_moving" to ("Packers & Movers" to "ट्रांसपोर्ट और शिफ्टिंग"),
            "vehicle_service" to ("Vehicle Service" to "वाहन सर्विसिंग"),
            "local_business" to ("Local Services" to "स्थानीय सेवाएं"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.SERVICES, slug, names.first, names.second)) }

        // 22. Other Used Items
        listOf(
            "collectibles" to ("Antiques & Collectibles" to "एंटीक और संग्रहणीय वस्तुएं"),
            "office_items" to ("Office Items" to "ऑफिस का सामान"),
            "event_items" to ("Event & Decor" to "इवेंट और सजावट"),
            "general_used" to ("General Used Goods" to "सामान्य पुराना सामान"),
        ).forEach { (slug, names) -> add(sub(MarketplaceCategory.OTHER_USED, slug, names.first, names.second)) }
    }

    fun subcategoriesFor(
        category: MarketplaceCategory,
        dynamicSubcategories: List<SubcategoryOption> = emptyList(),
    ): List<SubcategoryOption> {
        val base = builtInSubcategories.filter { it.categoryId == category.id }
        if (dynamicSubcategories.isEmpty()) return base
        val byId = LinkedHashMap<String, SubcategoryOption>()
        base.forEach { byId[it.id] = it }
        dynamicSubcategories
            .filter { it.categoryId == category.id }
            .forEach { dyn ->
                if (dyn.isActive) byId[dyn.id] = dyn else byId.remove(dyn.id)
            }
        return byId.values.toList()
    }

    fun findSubcategoryLabel(
        subcategoryId: String,
        language: AppLanguage,
        dynamicSubcategories: List<SubcategoryOption> = emptyList(),
    ): String {
        if (subcategoryId.isBlank()) return ""
        val match = dynamicSubcategories.firstOrNull { it.id == subcategoryId }
            ?: builtInSubcategories.firstOrNull { it.id == subcategoryId }
        return match?.localizedName(language) ?: ""
    }

    fun iconForKey(key: String): ImageVector = when (key.lowercase()) {
        "smartphone" -> Icons.Outlined.Smartphone
        "devices" -> Icons.Outlined.Devices
        "laptop" -> Icons.Outlined.Laptop
        "directions_car" -> Icons.Outlined.DirectionsCar
        "two_wheeler" -> Icons.Outlined.TwoWheeler
        "pedal_bike" -> Icons.Outlined.PedalBike
        "chair" -> Icons.Outlined.Chair
        "electric_bolt" -> Icons.Outlined.ElectricBolt
        "checkroom" -> Icons.Outlined.Checkroom
        "menu_book" -> Icons.AutoMirrored.Outlined.MenuBook
        "fitness_center" -> Icons.Outlined.FitnessCenter
        "agriculture" -> Icons.Outlined.Agriculture
        "pets" -> Icons.Outlined.Pets
        "factory" -> Icons.Outlined.Factory
        "handyman" -> Icons.Outlined.Handyman
        "child_friendly" -> Icons.Outlined.ChildFriendly
        "music_note" -> Icons.Outlined.MusicNote
        "kitchen" -> Icons.Outlined.Kitchen
        "construction" -> Icons.Outlined.Construction
        "home_work" -> Icons.Outlined.HomeWork
        "build" -> Icons.Outlined.Build
        else -> Icons.Outlined.Category
    }
}
