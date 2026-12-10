package com.example.data.remote

import com.example.R
import com.example.data.model.AddressLabel
import com.example.data.model.BaruaSagarGeo
import com.example.data.model.Product
import com.example.data.model.PromoBanner
import com.example.data.model.SavedAddress
import com.example.data.model.ServiceTab
import com.example.data.model.Store
import com.example.data.model.StoreCategory

/**
 * Clearly identified SAMPLE PREVIEW catalog data for Barua Sagar, Jhansi (284201).
 * Prices, ratings, and store availability below are sample preview placeholders only
 * until connected to the live Supabase database.
 */
object SampleCatalogData {

    val promoBanners: List<PromoBanner> = listOf(
        PromoBanner(
            id = "banner_food_north",
            badge = "BARUA SAGAR EXPRESS",
            title = "Hot Meals Delivered Fast",
            subtitle = "Fresh thalis, paneer specials & tandoori breads from local kitchens",
            ctaLabel = "Explore Food",
            targetServiceTab = ServiceTab.FOOD,
            targetCategoryId = StoreCategory.RESTAURANTS.id,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),
        PromoBanner(
            id = "banner_sweets",
            badge = "FRESH MITHAI",
            title = "Traditional Barua Sagar Sweets",
            subtitle = "Warm gulab jamun, kaju katli, laddoo & morning jalebi",
            ctaLabel = "Order Sweets",
            targetServiceTab = ServiceTab.FOOD,
            targetCategoryId = StoreCategory.SWEETS.id,
            imageRes = R.drawable.img_sweets_mithai_1796866626016
        ),
        PromoBanner(
            id = "banner_grocery_stationery",
            badge = "DAILY ESSENTIALS",
            title = "Groceries & Stationery at Your Door",
            subtitle = "Fresh veggies, kitchen staples, notebooks & school supplies",
            ctaLabel = "Shop Grocery",
            targetServiceTab = ServiceTab.GROCERY,
            targetCategoryId = StoreCategory.STATIONERY.id,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        )
    )

    val sampleStores: List<Store> = listOf(
        Store(
            id = "store_fort_rasoi",
            name = "Sample: Fort View Rasoi",
            serviceTab = ServiceTab.FOOD,
            primaryCategory = StoreCategory.RESTAURANTS,
            tags = listOf("North Indian", "Thalis", "Tandoor"),
            locality = "Fort Road, Barua Sagar",
            deliveryEstimateText = "25–30 mins (Sample)",
            deliveryMinutesEstimate = 26,
            isPureVeg = true,
            availabilityLabel = "Preview • 6 AM–10 PM",
            sampleRatingLabel = "Sample",
            coverImageRes = R.drawable.img_banner_food_1796866624130,
            latitude = 25.3822,
            longitude = 78.7325,
            isSamplePreview = true
        ),
        Store(
            id = "store_tal_chaat",
            name = "Sample: Tal Kinare Snacks & Chaat",
            serviceTab = ServiceTab.FOOD,
            primaryCategory = StoreCategory.SNACKS,
            tags = listOf("Snacks", "Chole Bhature", "Tea & Samosa"),
            locality = "Near Barua Sagar Tal",
            deliveryEstimateText = "18–25 mins (Sample)",
            deliveryMinutesEstimate = 20,
            isPureVeg = true,
            availabilityLabel = "Preview • 6 AM–10 PM",
            sampleRatingLabel = "Sample",
            coverImageRes = R.drawable.img_food_snacks_1796866625390,
            latitude = 25.3745,
            longitude = 78.7420,
            isSamplePreview = true
        ),
        Store(
            id = "store_bundeli_sweets",
            name = "Sample: Bundelkhand Mishthan Bhandar",
            serviceTab = ServiceTab.FOOD,
            primaryCategory = StoreCategory.SWEETS,
            tags = listOf("Sweets", "Mithai", "Desi Ghee Jalebi"),
            locality = "Main Bazar, Barua Sagar",
            deliveryEstimateText = "20–25 mins (Sample)",
            deliveryMinutesEstimate = 22,
            isPureVeg = true,
            availabilityLabel = "Preview • 6 AM–10 PM",
            sampleRatingLabel = "Sample",
            coverImageRes = R.drawable.img_sweets_mithai_1796866626016,
            latitude = 25.3788,
            longitude = 78.7368,
            isSamplePreview = true
        ),
        Store(
            id = "store_highway_dhaba",
            name = "Sample: NH-39 Family Kitchen",
            serviceTab = ServiceTab.FOOD,
            primaryCategory = StoreCategory.NORTH_INDIAN,
            tags = listOf("North Indian", "Biryani", "Curries"),
            locality = "Jhansi Highway, Barua Sagar",
            deliveryEstimateText = "30–35 mins (Sample)",
            deliveryMinutesEstimate = 32,
            isPureVeg = false,
            availabilityLabel = "Preview • 6 AM–10 PM",
            sampleRatingLabel = "Sample",
            coverImageRes = R.drawable.img_banner_food_1796866624130,
            latitude = 25.3845,
            longitude = 78.7445,
            isSamplePreview = true
        ),
        Store(
            id = "store_bwr_kirana",
            name = "Sample: Barua Sagar Super Kirana",
            serviceTab = ServiceTab.GROCERY,
            primaryCategory = StoreCategory.GROCERY,
            tags = listOf("Grocery", "Fresh Produce", "Daily Needs"),
            locality = "Bus Stand Chowk, Barua Sagar",
            deliveryEstimateText = "20–25 mins (Sample)",
            deliveryMinutesEstimate = 22,
            isPureVeg = true,
            availabilityLabel = "Preview • 6 AM–10 PM",
            sampleRatingLabel = "Sample",
            coverImageRes = R.drawable.img_grocery_stationery_1796866626478,
            latitude = 25.3765,
            longitude = 78.7335,
            isSamplePreview = true
        ),
        Store(
            id = "store_vidya_stationery",
            name = "Sample: Vidya Book & Stationery Mart",
            serviceTab = ServiceTab.GROCERY,
            primaryCategory = StoreCategory.STATIONERY,
            tags = listOf("Stationery", "Notebooks", "School & Office"),
            locality = "Station Road, Barua Sagar",
            deliveryEstimateText = "15–22 mins (Sample)",
            deliveryMinutesEstimate = 18,
            isPureVeg = true,
            availabilityLabel = "Preview • 6 AM–10 PM",
            sampleRatingLabel = "Sample",
            coverImageRes = R.drawable.img_grocery_stationery_1796866626478,
            latitude = 25.3792,
            longitude = 78.7395,
            isSamplePreview = true
        )
    )

    val sampleProducts: List<Product> = listOf(
        // Fort View Rasoi
        Product(
            id = "prod_paneer_butter",
            storeId = "store_fort_rasoi",
            storeName = "Sample: Fort View Rasoi",
            name = "Paneer Butter Masala",
            menuSection = "Main Course",
            description = "Soft cottage cheese simmered in velvety spiced tomato-cashew gravy finished with butter.",
            packInfo = "350g Bowl • Serves 2",
            samplePriceInr = 220,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),
        Product(
            id = "prod_bundeli_thali",
            storeId = "store_fort_rasoi",
            storeName = "Sample: Fort View Rasoi",
            name = "Deluxe Veg Thali",
            menuSection = "Thalis & Combos",
            description = "Dal tadka, paneer curry, seasonal sabzi, jeera rice, 4 tawa rotis, salad & sweet.",
            packInfo = "Full Meal Box",
            samplePriceInr = 185,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),
        Product(
            id = "prod_garlic_naan",
            storeId = "store_fort_rasoi",
            storeName = "Sample: Fort View Rasoi",
            name = "Butter Garlic Naan (2 pcs)",
            menuSection = "Indian Breads",
            description = "Clay-oven baked flatbread brushed with roasted garlic and fresh coriander butter.",
            packInfo = "2 Pieces",
            samplePriceInr = 90,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),
        Product(
            id = "prod_jeera_rice",
            storeId = "store_fort_rasoi",
            storeName = "Sample: Fort View Rasoi",
            name = "Fragrant Jeera Basmati Rice",
            menuSection = "Rice & Pulao",
            description = "Long-grain basmati rice tempered with roasted cumin seeds and ghee.",
            packInfo = "400g Container",
            samplePriceInr = 120,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),

        // Tal Kinare Snacks & Chaat
        Product(
            id = "prod_chole_bhature",
            storeId = "store_tal_chaat",
            storeName = "Sample: Tal Kinare Snacks & Chaat",
            name = "Special Chole Bhature",
            menuSection = "Signature Combos",
            description = "Two fluffy golden bhature served with slow-cooked spiced chickpeas, pickled onion & chutney.",
            packInfo = "2 Bhature + Chole",
            samplePriceInr = 110,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_food_snacks_1796866625390
        ),
        Product(
            id = "prod_crispy_samosa",
            storeId = "store_tal_chaat",
            storeName = "Sample: Tal Kinare Snacks & Chaat",
            name = "Crispy Punjabi Samosa (4 pcs)",
            menuSection = "Hot Snacks",
            description = "Flaky hand-folded samosas stuffed with spiced potatoes and roasted coriander seeds.",
            packInfo = "4 Pieces + Chutneys",
            samplePriceInr = 60,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_food_snacks_1796866625390
        ),
        Product(
            id = "prod_khasta_kachori",
            storeId = "store_tal_chaat",
            storeName = "Sample: Tal Kinare Snacks & Chaat",
            name = "Khasta Dal Kachori & Sabzi",
            menuSection = "Hot Snacks",
            description = "Crisp stuffed lentil kachoris paired with aromatic Bundelkhandi aloo sabzi.",
            packInfo = "2 Kachoris + Sabzi",
            samplePriceInr = 70,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_food_snacks_1796866625390
        ),

        // Bundelkhand Mishthan Bhandar (Sweets)
        Product(
            id = "prod_gulab_jamun",
            storeId = "store_bundeli_sweets",
            storeName = "Sample: Bundelkhand Mishthan Bhandar",
            name = "Warm Khoya Gulab Jamun",
            menuSection = "Classic Mithai",
            description = "Melt-in-mouth khoya dumplings soaked in fragrant cardamom-rose sugar syrup.",
            packInfo = "500g Box (Approx. 10 pcs)",
            samplePriceInr = 190,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_sweets_mithai_1796866626016
        ),
        Product(
            id = "prod_kaju_katli",
            storeId = "store_bundeli_sweets",
            storeName = "Sample: Bundelkhand Mishthan Bhandar",
            name = "Premium Kaju Katli",
            menuSection = "Dry Fruit Sweets",
            description = "Smooth diamond-cut cashew fudge crafted in small batches for festive gifting.",
            packInfo = "250g Gift Box",
            samplePriceInr = 260,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_sweets_mithai_1796866626016
        ),
        Product(
            id = "prod_kesar_jalebi",
            storeId = "store_bundeli_sweets",
            storeName = "Sample: Bundelkhand Mishthan Bhandar",
            name = "Desi Ghee Kesar Jalebi",
            menuSection = "Hot Fresh Sweets",
            description = "Crisp golden coils dipped in warm saffron syrup, fried fresh to order.",
            packInfo = "250g Pack",
            samplePriceInr = 120,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_sweets_mithai_1796866626016
        ),
        Product(
            id = "prod_motichoor_laddoo",
            storeId = "store_bundeli_sweets",
            storeName = "Sample: Bundelkhand Mishthan Bhandar",
            name = "Motichoor Laddoo",
            menuSection = "Classic Mithai",
            description = "Fine boondi pearls bound with melon seeds, cardamom, and rich desi ghee.",
            packInfo = "500g Box",
            samplePriceInr = 210,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_sweets_mithai_1796866626016
        ),

        // NH-39 Family Kitchen
        Product(
            id = "prod_handi_chicken",
            storeId = "store_highway_dhaba",
            storeName = "Sample: NH-39 Family Kitchen",
            name = "Dhaba Handi Chicken",
            menuSection = "Non-Veg Specials",
            description = "Slow-cooked bone-in chicken in rustic onion-tomato whole-spice masala.",
            packInfo = "Half (4 pcs)",
            samplePriceInr = 280,
            isVeg = false,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),
        Product(
            id = "prod_dal_makhani",
            storeId = "store_highway_dhaba",
            storeName = "Sample: NH-39 Family Kitchen",
            name = "Slow-Simmered Dal Makhani",
            menuSection = "Veg Classics",
            description = "Black lentils slow-cooked overnight with cream, butter, and subtle smoky notes.",
            packInfo = "350g Bowl",
            samplePriceInr = 175,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),

        // Barua Sagar Super Kirana (Grocery)
        Product(
            id = "prod_fresh_veggies",
            storeId = "store_bwr_kirana",
            storeName = "Sample: Barua Sagar Super Kirana",
            name = "Farm Fresh Tomato & Coriander Combo",
            menuSection = "Fresh Produce",
            description = "Hand-picked local red tomatoes (1 kg) with fresh aromatic coriander bunch.",
            packInfo = "1 kg + 1 Bunch",
            samplePriceInr = 55,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        ),
        Product(
            id = "prod_toor_dal",
            storeId = "store_bwr_kirana",
            storeName = "Sample: Barua Sagar Super Kirana",
            name = "Unpolished Arhar / Toor Dal",
            menuSection = "Atta, Rice & Dal",
            description = "Clean, protein-rich unpolished yellow pigeon peas packed hygienically.",
            packInfo = "1 kg Pouch",
            samplePriceInr = 165,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        ),
        Product(
            id = "prod_full_cream_milk",
            storeId = "store_bwr_kirana",
            storeName = "Sample: Barua Sagar Super Kirana",
            name = "Fresh Full Cream Milk",
            menuSection = "Dairy & Morning Needs",
            description = "Chilled pasteurized full cream milk delivered from morning stock.",
            packInfo = "1 Litre Pack",
            samplePriceInr = 66,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        ),
        Product(
            id = "prod_masala_combo",
            storeId = "store_bwr_kirana",
            storeName = "Sample: Barua Sagar Super Kirana",
            name = "Essential Spice Trio (Turmeric, Chili, Cumin)",
            menuSection = "Spices & Masalas",
            description = "Everyday kitchen masala pack with pure haldi, red chili powder, and whole jeera.",
            packInfo = "3 x 100g Packs",
            samplePriceInr = 145,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        ),

        // Vidya Book & Stationery Mart (Stationery under Grocery)
        Product(
            id = "prod_spiral_notebooks",
            storeId = "store_vidya_stationery",
            storeName = "Sample: Vidya Book & Stationery Mart",
            name = "Ruled Spiral Notebooks (Pack of 3)",
            menuSection = "Notebooks & Paper",
            description = "Thick 70 GSM bright white ruled A4 spiral notebooks ideal for school and college notes.",
            packInfo = "3 Notebooks • 160 Pages Each",
            samplePriceInr = 180,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        ),
        Product(
            id = "prod_gel_pen_pack",
            storeId = "store_vidya_stationery",
            storeName = "Sample: Vidya Book & Stationery Mart",
            name = "Smooth Blue & Black Gel Pen Set",
            menuSection = "Pens & Writing",
            description = "Quick-dry smudge-free 0.5mm waterproof gel pens with comfortable grip.",
            packInfo = "Pack of 10 Pens",
            samplePriceInr = 95,
            isVeg = true,
            isRecommended = true,
            isAvailable = true,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        ),
        Product(
            id = "prod_geometry_kit",
            storeId = "store_vidya_stationery",
            storeName = "Sample: Vidya Book & Stationery Mart",
            name = "Complete Geometry & Exam Kit",
            menuSection = "School Supplies",
            description = "Precision compass, divider, 15cm ruler, protractor, eraser, sharpener & 2 HB pencils.",
            packInfo = "1 Metal Box Set",
            samplePriceInr = 135,
            isVeg = true,
            isRecommended = false,
            isAvailable = true,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        )
    )

    val defaultAddresses: List<SavedAddress> = listOf(
        SavedAddress(
            id = "addr_home_default",
            label = AddressLabel.HOME,
            houseNumber = "House 14",
            street = "Fort Road, Civil Ward",
            landmark = "Barua Sagar Fort Gate",
            pinCode = BaruaSagarGeo.DEFAULT_PIN,
            latitude = 25.3802,
            longitude = 78.7340,
            isWithinBoundary = true
        ),
        SavedAddress(
            id = "addr_work_default",
            label = AddressLabel.WORK,
            houseNumber = "Shop 7",
            street = "Main Bazar, Jhansi Road",
            landmark = "Bus Stand Chowk",
            pinCode = BaruaSagarGeo.DEFAULT_PIN,
            latitude = 25.3768,
            longitude = 78.7376,
            isWithinBoundary = true
        )
    )
}
