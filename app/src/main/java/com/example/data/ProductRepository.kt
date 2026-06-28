package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull

class ProductRepository(private val db: AppDatabase) {
    val productDao = db.productDao()
    val cartDao = db.cartDao()
    val wishlistDao = db.wishlistDao()
    val orderDao = db.orderDao()
    val reviewDao = db.reviewDao()
    val couponDao = db.couponDao()

    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val cartItems: Flow<List<CartItem>> = cartDao.getCartItems()
    val wishlistItems: Flow<List<WishlistItem>> = wishlistDao.getWishlistItems()
    val allOrders: Flow<List<Order>> = orderDao.getAllOrders()
    val allCoupons: Flow<List<Coupon>> = couponDao.getAllCoupons()

    fun getProductsByCategory(category: String): Flow<List<Product>> =
        productDao.getProductsByCategory(category)

    suspend fun getProductById(id: String): Product? =
        productDao.getProductById(id)

    fun isInWishlist(productId: String): Flow<Boolean> =
        wishlistDao.isInWishlist(productId)

    suspend fun addToWishlist(product: Product) {
        wishlistDao.addToWishlist(
            WishlistItem(
                productId = product.id,
                name = product.name,
                price = product.price,
                imageDrawableName = product.imageDrawableName
            )
        )
    }

    suspend fun removeFromWishlist(productId: String) {
        val item = wishlistItems.first().find { it.productId == productId }
        if (item != null) {
            wishlistDao.removeFromWishlist(item)
        }
    }

    suspend fun addToCart(product: Product, weight: String, price: Double, quantity: Int) {
        val existing = cartItems.first().find { it.productId == product.id && it.weight == weight }
        if (existing != null) {
            cartDao.updateCartItem(existing.copy(quantity = existing.quantity + quantity))
        } else {
            cartDao.insertCartItem(
                CartItem(
                    productId = product.id,
                    name = product.name,
                    weight = weight,
                    price = price,
                    quantity = quantity,
                    imageDrawableName = product.imageDrawableName
                )
            )
        }
    }

    suspend fun updateCartQuantity(item: CartItem, newQuantity: Int) {
        if (newQuantity <= 0) {
            cartDao.deleteCartItem(item)
        } else {
            cartDao.updateCartItem(item.copy(quantity = newQuantity))
        }
    }

    suspend fun removeCartItem(item: CartItem) {
        cartDao.deleteCartItem(item)
    }

    suspend fun clearCart() {
        cartDao.clearCart()
    }

    suspend fun placeOrder(order: Order) {
        orderDao.placeOrder(order)
    }

    suspend fun updateOrderStatus(bookingId: String, status: String) {
        orderDao.updateOrderStatus(bookingId, status)
    }

    fun trackOrder(bookingId: String, query: String): Flow<List<Order>> {
        return orderDao.trackOrder(bookingId, query)
    }

    fun getReviewsForProduct(productId: String): Flow<List<Review>> =
        reviewDao.getReviewsForProduct(productId)

    suspend fun insertReview(review: Review) =
        reviewDao.insertReview(review)

    suspend fun getCoupon(code: String): Coupon? =
        couponDao.getCouponByCode(code.uppercase())

    suspend fun initializeDatabaseIfEmpty() {
        val existing = allProducts.firstOrNull() ?: emptyList()
        if (existing.isEmpty()) {
            val initialProducts = getInitialProductsList()
            productDao.insertProducts(initialProducts)
        }
        val existingCoupons = allCoupons.firstOrNull() ?: emptyList()
        if (existingCoupons.isEmpty()) {
            val initialCoupons = listOf(
                Coupon("WELCOME10", 10, "Get 10% off on your first spice journey", 300.0),
                Coupon("ASLIZAIQA", 15, "Authentic taste discount of 15% off", 500.0),
                Coupon("FESTIVE20", 20, "Special luxury festival coupon of 20% off", 1000.0)
            )
            couponDao.insertCoupons(initialCoupons)
        }

        // Seed some initial elegant customer reviews
        val sampleReviews = listOf(
            Review(productId = "premium_chai_masala", reviewerName = "Aarav Sharma", rating = 5, comment = "The aroma of cardamoms is absolutely exquisite! Reminds me of royal dhabas in Jaipur.", dateTime = "2026-06-20"),
            Review(productId = "premium_chai_masala", reviewerName = "Meera Nair", rating = 4, comment = "Excellent ginger warmth, perfect for chilly evenings in Bhopal.", dateTime = "2026-06-22"),
            Review(productId = "royal_garam_masala", reviewerName = "Rajesh Verma", rating = 5, comment = "Extremely rich aroma. A tiny pinch is enough to elevate my chicken korma.", dateTime = "2026-06-25"),
            Review(productId = "royal_garam_masala", reviewerName = "Pooja Patel", rating = 5, comment = "Very authentic, the nutmeg and star anise flavor profile is incredibly pure.", dateTime = "2026-06-27")
        )
        for (rev in sampleReviews) {
            val existingReviews = reviewDao.getReviewsForProduct(rev.productId).first()
            if (existingReviews.isEmpty()) {
                reviewDao.insertReview(rev)
            }
        }
    }

    private fun getInitialProductsList(): List<Product> {
        return listOf(
            Product(
                id = "premium_chai_masala",
                name = "Premium Chai Masala",
                category = "Tea Masala",
                price = 149.0,
                discount = 15,
                stockStatus = "In Stock",
                sku = "AZ-CH-101",
                description = "Our Premium Chai Masala is a royal blend of handpicked cardamoms, high-grade ginger, black pepper, and premium cloves designed to elevate your tea ritual.",
                ingredients = "Green Cardamom, Ceylon Cinnamon, Madagascar Cloves, Dry Ginger, Black Pepper, Nutmeg",
                benefits = "Boosts immunity, aids digestion, warming properties, packed with strong natural antioxidants.",
                usage = "Add 1/4 tsp of Premium Chai Masala per cup of boiling water while making black or milk tea.",
                nutritionalInfo = "Serving Size 1g | Calories: 3.5 | Carb: 0.6g | Protein: 0.1g | Fat: 0.1g",
                weightOptions = "50g,100g,250g,500g",
                imageDrawableName = "img_app_icon"
            ),
            Product(
                id = "royal_garam_masala",
                name = "Royal Garam Masala",
                category = "Garam Masala",
                price = 180.0,
                discount = 10,
                stockStatus = "In Stock",
                sku = "AZ-GM-202",
                description = "An exquisite mixture of dry-roasted whole spices, pulverized to release rich essential oils. Brings warm, authentic aroma and depth to any luxury Indian dish.",
                ingredients = "Black Cardamom, Mace, Nutmeg, Cinnamon, Star Anise, Cloves, Cumin, Black Pepper",
                benefits = "Enhances flavor profiles, improves metabolic rate, natural heat stimulant, digestive support.",
                usage = "Sprinkle 1/2 tsp at the final stage of cooking or roasting to preserve pure volatile oils.",
                nutritionalInfo = "Serving Size 1g | Calories: 4.0 | Carb: 0.5g | Protein: 0.1g | Fat: 0.2g",
                weightOptions = "100g,250g,500g",
                imageDrawableName = "img_hero_banner"
            ),
            Product(
                id = "kitchen_king_masala",
                name = "Kitchen King Masala",
                category = "Kitchen King Masala",
                price = 120.0,
                discount = 12,
                stockStatus = "In Stock",
                sku = "AZ-KK-303",
                description = "The ultimate multi-purpose luxury spice blend. Adds a savory golden touch, warm aroma, and full-bodied taste to classic subzis, curries, and dry dishes.",
                ingredients = "Turmeric, Coriander, Red Chilli, Cumin, Fenugreek Leaves, Dry Mango, Black Salt, Cardamom",
                benefits = "Versatile seasoning, rich in natural minerals, speeds up cooking prep, highly aromatic.",
                usage = "Add 1-2 tsp to gravy or tempering alongside onions and tomatoes.",
                nutritionalInfo = "Serving Size 1g | Calories: 3.8 | Carb: 0.6g | Protein: 0.1g | Fat: 0.1g",
                weightOptions = "100g,250g,500g",
                imageDrawableName = "img_app_icon"
            ),
            Product(
                id = "shahi_paneer_masala",
                name = "Shahi Paneer Masala",
                category = "Paneer Masala",
                price = 160.0,
                discount = 20,
                stockStatus = "Low Stock",
                sku = "AZ-SP-404",
                description = "Crafted for royal creamy paneer gravies. Imparts a mild sweetness, rich golden color, and velvety mouthfeel without overpowering the delicate fresh cheese.",
                ingredients = "Cashew Powder, Cardamom, Kasuri Methi, Coriander, Turmeric, White Pepper, Saffron traces",
                benefits = "Rich creamy flavoring, quick rich gravy preparation, exotic cashew enrichment.",
                usage = "Simmer 2 tsp in fresh butter and milk or cream base before stirring in soft cottage cheese cubes.",
                nutritionalInfo = "Serving Size 1g | Calories: 5.2 | Carb: 0.7g | Protein: 0.2g | Fat: 0.3g",
                weightOptions = "50g,100g,250g",
                imageDrawableName = "img_hero_banner"
            ),
            Product(
                id = "hyderabadi_biryani_masala",
                name = "Hyderabadi Biryani Masala",
                category = "Biryani Masala",
                price = 195.0,
                discount = 15,
                stockStatus = "In Stock",
                sku = "AZ-BY-505",
                description = "Authentic formulation from Nizam kitchens. Uses whole premium spices, dry flowers, and golden mace to infuse long grain Basmati rice with majestic flavors.",
                ingredients = "Mace, Star Anise, Shahi Jeera, Green Cardamom, Fennel, Cloves, Bay Leaf, Rose Petals",
                benefits = "Unmatched authentic fragrance, contains essential oils, cooling fennel offsets heavy spices.",
                usage = "Layer 1.5 tbsp of Biryani Masala within boiling rice layers and meat/paneer marinade during dum.",
                nutritionalInfo = "Serving Size 1g | Calories: 4.1 | Carb: 0.5g | Protein: 0.1g | Fat: 0.2g",
                weightOptions = "100g,250g,500g",
                imageDrawableName = "img_app_icon"
            ),
            Product(
                id = "awadhi_chicken_masala",
                name = "Awadhi Chicken Masala",
                category = "Chicken Masala",
                price = 175.0,
                discount = 10,
                stockStatus = "In Stock",
                sku = "AZ-CM-606",
                description = "A warm, high-heat blend optimized for slow-cooked country chicken or luxury chicken kormas. Ensures tender meat with a deep brick-red glaze.",
                ingredients = "Red Chilli, Dry Ginger, Black Pepper, Garlic, Onion, Cinnamon, Cassia, Nutmeg",
                benefits = "Enhances protein digestibility, rich warming properties, perfect spicy glaze.",
                usage = "Use 1.5 tbsp per 500g chicken during marination or initial slow-cook saute.",
                nutritionalInfo = "Serving Size 1g | Calories: 3.9 | Carb: 0.5g | Protein: 0.1g | Fat: 0.2g",
                weightOptions = "100g,250g,500g",
                imageDrawableName = "img_hero_banner"
            ),
            Product(
                id = "kesar_lassi_masala",
                name = "Kesar Lassi Masala",
                category = "Kesar Lassi Masala",
                price = 150.0,
                discount = 10,
                stockStatus = "In Stock",
                sku = "AZ-KL-707",
                description = "A refreshing, sweet, and aromatic blend containing pure Kashmiri saffron, crushed green cardamoms, and dry-roasted almonds to make your lassi exceptionally royal.",
                ingredients = "Pure Saffron, Green Cardamom, Almond flakes, Pistachio powder, Nutmeg powder",
                benefits = "Cooling agent, rich in healthy fats, brain health boosting cardamoms, mood elevator.",
                usage = "Blend 1/2 tsp into 1 glass of chilled curd, sugar, and water mixture.",
                nutritionalInfo = "Serving Size 1g | Calories: 6.2 | Carb: 0.8g | Protein: 0.3g | Fat: 0.4g",
                weightOptions = "50g,100g,250g",
                imageDrawableName = "img_app_icon"
            ),
            Product(
                id = "kashmiri_red_chilli",
                name = "Kashmiri Red Chilli Powder",
                category = "Red Chilli Powder",
                price = 110.0,
                discount = 15,
                stockStatus = "In Stock",
                sku = "AZ-RC-808",
                description = "Grown in the cold valleys of Kashmir, these mild chillies are handpicked for their intense crimson red color and delicate fruity smokiness, without extreme burning heat.",
                ingredients = "100% Pure Stemless Kashmiri Red Chillies",
                benefits = "Rich in Vitamin C, natural color enhancer, gentle on stomach, stimulates digestion.",
                usage = "Add 1-2 tsp to curries, marinades, or tandoori spreads for bright crimson red highlights.",
                nutritionalInfo = "Serving Size 1g | Calories: 3.2 | Carb: 0.5g | Protein: 0.1g | Fat: 0.1g",
                weightOptions = "100g,250g,500g",
                imageDrawableName = "img_hero_banner"
            ),
            Product(
                id = "premium_turmeric_powder",
                name = "Lakadong Turmeric Powder",
                category = "Turmeric Powder",
                price = 95.0,
                discount = 10,
                stockStatus = "In Stock",
                sku = "AZ-TM-909",
                description = "Sourced directly from Lakadong, Meghalaya. Known for its ultra-high curcumin content of over 7-9%, giving it a strong deep golden color and immense therapeutic values.",
                ingredients = "100% Pure High-Curcumin Lakadong Turmeric",
                benefits = "Immense anti-inflammatory properties, potent natural antiseptic, rich in antioxidants.",
                usage = "Add 1/4 tsp to daily subzis or a pinch in warm golden milk before sleep.",
                nutritionalInfo = "Serving Size 1g | Calories: 3.5 | Carb: 0.6g | Protein: 0.1g | Fat: 0.1g",
                weightOptions = "100g,250g,500g",
                imageDrawableName = "img_app_icon"
            ),
            Product(
                id = "pure_coriander_powder",
                name = "Pure Coriander Powder",
                category = "Coriander Powder",
                price = 75.0,
                discount = 5,
                stockStatus = "In Stock",
                sku = "AZ-CP-010",
                description = "Made from double-cleaned, high-essential-oil coriander seeds. Provides a cool, citrusy fragrance and acts as a thickening agent for rich, velvety gravy bases.",
                ingredients = "100% Pure Coriander Seeds",
                benefits = "Aids in cooling body heat, fiber rich, improves digestion, controls blood sugar.",
                usage = "Incorporate 1-2 tsp in curries alongside cumin and turmeric during cooking.",
                nutritionalInfo = "Serving Size 1g | Calories: 2.8 | Carb: 0.4g | Protein: 0.1g | Fat: 0.1g",
                weightOptions = "100g,250g,500g",
                imageDrawableName = "img_hero_banner"
            ),
            Product(
                id = "premium_green_cardamom",
                name = "Premium Bold Green Cardamom",
                category = "Cardamom",
                price = 320.0,
                discount = 20,
                stockStatus = "In Stock",
                sku = "AZ-GC-011",
                description = "Premium 8mm bold green cardamom pods harvested from high altitude plantations in Idukki, Kerala. Exceptionally sweet, highly aromatic, and hand-sorted for size.",
                ingredients = "100% Pure Green Cardamom Pods",
                benefits = "Natural mouth freshener, powerful digestive, lowers blood pressure, enhances mood.",
                usage = "Crush slightly and add to sweet dishes, chai, biryani, or chew whole after meals.",
                nutritionalInfo = "Serving Size 1g | Calories: 3.1 | Carb: 0.6g | Protein: 0.1g | Fat: 0.1g",
                weightOptions = "50g,100g,250g",
                imageDrawableName = "img_app_icon"
            )
        )
    }
}
