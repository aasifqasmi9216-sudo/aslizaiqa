package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    val repository = ProductRepository(db)

    // --- State Observables ---
    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartItems: StateFlow<List<CartItem>> = repository.cartItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlistItems: StateFlow<List<WishlistItem>> = repository.wishlistItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<Order>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCoupons: StateFlow<List<Coupon>> = repository.allCoupons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Selected / Active State ---
    private val _selectedProduct = MutableStateFlow<Product?>(null)
    val selectedProduct = _selectedProduct.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String>("All")
    val selectedCategory = _selectedCategory.asStateFlow()

    // --- Search & Filters ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    // --- Coupon & Calculations State ---
    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon = _appliedCoupon.asStateFlow()

    private val _couponError = MutableStateFlow<String?>(null)
    val couponError = _couponError.asStateFlow()

    // --- Shopping Cart Summary ---
    val cartSubtotal = cartItems.map { list ->
        list.sumOf { it.price * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartDiscount = combine(cartSubtotal, _appliedCoupon) { subtotal, coupon ->
        if (coupon != null && subtotal >= coupon.minOrderAmount) {
            subtotal * (coupon.discountPercent / 100.0)
        } else {
            0.0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val shippingFee = cartSubtotal.map { subtotal ->
        if (subtotal == 0.0 || subtotal >= 500.0) 0.0 else 40.0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 40.0)

    val gstAmount = cartSubtotal.map { subtotal ->
        subtotal * 0.05 // 5% GST on premium spices
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartTotal = combine(cartSubtotal, cartDiscount, shippingFee, gstAmount) { subtotal, discount, shipping, gst ->
        val amt = subtotal - discount + shipping + gst
        if (amt < 0.0) 0.0 else amt
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // --- Order Tracking ---
    private val _trackingId = MutableStateFlow("")
    val trackingId = _trackingId.asStateFlow()

    private val _trackedOrders = MutableStateFlow<List<Order>>(emptyList())
    val trackedOrders = _trackedOrders.asStateFlow()

    // --- Smart Kitchen Masala Calculator ---
    // Tea Calculator
    private val _teaCups = MutableStateFlow("2 Cups")
    val teaCups = _teaCups.asStateFlow()

    val teaMasalaRecommended = _teaCups.map { cups ->
        when (cups) {
            "1 Cup" -> "0.5 grams (Approx. 1/4 teaspoon)"
            "2 Cups" -> "1.0 gram (Approx. 1/2 teaspoon)"
            "4 Cups" -> "2.0 grams (Approx. 1 teaspoon)"
            "6 Cups" -> "3.0 grams (Approx. 1.5 teaspoons)"
            "10 Cups" -> "5.0 grams (Approx. 2.5 teaspoons)"
            "Family Size" -> "8.0 grams (Approx. 4 teaspoons)"
            else -> "1.0 gram (Approx. 1/2 teaspoon)"
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "1.0 gram")

    // Cooking Calculator
    private val _peopleCount = MutableStateFlow(4)
    val peopleCount = _peopleCount.asStateFlow()

    private val _dishType = MutableStateFlow("Rice")
    val dishType = _dishType.asStateFlow()

    data class CookingSpiceRecommendation(
        val garamMasala: String,
        val chilliPowder: String,
        val turmeric: String,
        val coriander: String,
        val cumin: String,
        val salt: String,
        val customNotes: String
    )

    val cookingRecommendation = combine(_peopleCount, _dishType) { people, dish ->
        val factor = people / 4.0
        when (dish) {
            "Rice" -> CookingSpiceRecommendation(
                garamMasala = "${String.format("%.1f", 0.5 * factor)} tsp",
                chilliPowder = "${String.format("%.1f", 0.25 * factor)} tsp",
                turmeric = "${String.format("%.1f", 0.25 * factor)} tsp",
                coriander = "${String.format("%.1f", 0.0 * factor)} tsp",
                cumin = "${String.format("%.1f", 0.5 * factor)} tsp (Jeera)",
                salt = "${String.format("%.1f", 1.0 * factor)} tsp",
                customNotes = "Add 1-2 Bay Leaves and a stick of Cinnamon during boiling for rich fragrance."
            )
            "Dal" -> CookingSpiceRecommendation(
                garamMasala = "${String.format("%.1f", 0.5 * factor)} tsp",
                chilliPowder = "${String.format("%.1f", 0.75 * factor)} tsp",
                turmeric = "${String.format("%.1f", 0.5 * factor)} tsp",
                coriander = "${String.format("%.1f", 1.0 * factor)} tsp",
                cumin = "${String.format("%.1f", 0.5 * factor)} tsp (for Tadka)",
                salt = "${String.format("%.1f", 1.0 * factor)} tsp",
                customNotes = "Garnish with fresh coriander leaves and a dash of lemon juice."
            )
            "Chicken" -> CookingSpiceRecommendation(
                garamMasala = "${String.format("%.1f", 1.5 * factor)} tsp",
                chilliPowder = "${String.format("%.1f", 1.5 * factor)} tsp (Kashmiri Chilli)",
                turmeric = "${String.format("%.1f", 0.5 * factor)} tsp",
                coriander = "${String.format("%.1f", 2.0 * factor)} tsp",
                cumin = "${String.format("%.1f", 1.0 * factor)} tsp",
                salt = "${String.format("%.1f", 1.25 * factor)} tsp",
                customNotes = "Marinate chicken with curd and turmeric for 30 mins before slow cooking."
            )
            "Mutton" -> CookingSpiceRecommendation(
                garamMasala = "${String.format("%.1f", 2.0 * factor)} tsp (Heavy Warm)",
                chilliPowder = "${String.format("%.1f", 2.0 * factor)} tsp",
                turmeric = "${String.format("%.1f", 0.5 * factor)} tsp",
                coriander = "${String.format("%.1f", 2.0 * factor)} tsp",
                cumin = "${String.format("%.1f", 1.0 * factor)} tsp",
                salt = "${String.format("%.1f", 1.5 * factor)} tsp",
                customNotes = "Requires generous roasting. Stir in a piece of Mace and Green Cardamom at the end."
            )
            "Paneer" -> CookingSpiceRecommendation(
                garamMasala = "${String.format("%.1f", 0.75 * factor)} tsp (Shahi Paneer)",
                chilliPowder = "${String.format("%.1f", 0.75 * factor)} tsp",
                turmeric = "${String.format("%.1f", 0.25 * factor)} tsp",
                coriander = "${String.format("%.1f", 1.0 * factor)} tsp",
                cumin = "${String.format("%.1f", 0.5 * factor)} tsp",
                salt = "${String.format("%.1f", 1.0 * factor)} tsp",
                customNotes = "Cook gravy in butter or cream. Toss with roasted dry Kasuri Methi for premium aroma."
            )
            "Vegetables" -> CookingSpiceRecommendation(
                garamMasala = "${String.format("%.1f", 0.5 * factor)} tsp",
                chilliPowder = "${String.format("%.1f", 0.75 * factor)} tsp",
                turmeric = "${String.format("%.1f", 0.5 * factor)} tsp",
                coriander = "${String.format("%.1f", 1.0 * factor)} tsp",
                cumin = "${String.format("%.1f", 0.5 * factor)} tsp",
                salt = "${String.format("%.1f", 1.0 * factor)} tsp",
                customNotes = "Sprinkle Dry Mango Powder (Amchur) or Chaat Masala for a tangy twist."
            )
            "Biryani" -> CookingSpiceRecommendation(
                garamMasala = "${String.format("%.1f", 2.0 * factor)} tsp (Hyderabadi)",
                chilliPowder = "${String.format("%.1f", 1.0 * factor)} tsp",
                turmeric = "${String.format("%.1f", 0.25 * factor)} tsp",
                coriander = "${String.format("%.1f", 1.5 * factor)} tsp",
                cumin = "${String.format("%.1f", 0.75 * factor)} tsp (Shahi Jeera)",
                salt = "${String.format("%.1f", 1.5 * factor)} tsp",
                customNotes = "Infuse saffron strings in warm milk and drizzle over rice layers along with Rose petals."
            )
            "Curry" -> CookingSpiceRecommendation(
                garamMasala = "${String.format("%.1f", 1.0 * factor)} tsp",
                chilliPowder = "${String.format("%.1f", 1.0 * factor)} tsp",
                turmeric = "${String.format("%.1f", 0.5 * factor)} tsp",
                coriander = "${String.format("%.1f", 1.5 * factor)} tsp",
                cumin = "${String.format("%.1f", 1.0 * factor)} tsp",
                salt = "${String.format("%.1f", 1.25 * factor)} tsp",
                customNotes = "Simmer slowly on low-to-medium heat to let the spices blend beautifully with tomatoes."
            )
            "Lassi" -> CookingSpiceRecommendation(
                garamMasala = "N/A",
                chilliPowder = "N/A",
                turmeric = "0.05 tsp (Saffron traces)",
                coriander = "N/A",
                cumin = "0.25 tsp (Roasted Black Jeera if salted)",
                salt = "Pinch of Black Salt",
                customNotes = "For Kesar Lassi, mix 1/2 tsp Kesar Lassi Masala containing pure almonds, cardamoms, saffron."
            )
            else -> CookingSpiceRecommendation(
                garamMasala = "1.0 tsp",
                chilliPowder = "1.0 tsp",
                turmeric = "0.5 tsp",
                coriander = "1.5 tsp",
                cumin = "1.0 tsp",
                salt = "1.0 tsp",
                customNotes = "Standard tempering. Adjust according to spice preferences."
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CookingSpiceRecommendation("","","","","","",""))

    // --- AI Chatbot and Smart Kitchen Voice transcription ---
    private val _aiChatHistory = MutableStateFlow<List<Pair<String, Boolean>>>(
        listOf(
            "Hello! I am your Asli Zaiqa Royal Spice Assistant. Ask me anything about our premium Indian spice blends, culinary recipes, health benefits, or our store location in Bhopal!" to false
        )
    )
    val aiChatHistory = _aiChatHistory.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading = _isAiLoading.asStateFlow()

    private val _transcriptionResult = MutableStateFlow<String?>(null)
    val transcriptionResult = _transcriptionResult.asStateFlow()

    // --- AI Image & Video Studio ---
    // User can specify size: 1K, 2K, 4K and aspect ratio
    private val _generatedImagesList = MutableStateFlow<List<String>>(emptyList())
    val generatedImagesList = _generatedImagesList.asStateFlow()

    private val _generatedVideosList = MutableStateFlow<List<String>>(emptyList())
    val generatedVideosList = _generatedVideosList.asStateFlow()

    private val _isGeneratingMedia = MutableStateFlow(false)
    val isGeneratingMedia = _isGeneratingMedia.asStateFlow()

    // --- Email Notifications Visualizer State ---
    private val _emailLogs = MutableStateFlow<List<String>>(emptyList())
    val emailLogs = _emailLogs.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDatabaseIfEmpty()
        }
    }

    // --- User Actions ---
    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSelectedProduct(product: Product?) {
        _selectedProduct.value = product
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleWishlist(product: Product) {
        viewModelScope.launch {
            val isWish = wishlistItems.value.any { it.productId == product.id }
            if (isWish) {
                repository.removeFromWishlist(product.id)
            } else {
                repository.addToWishlist(product)
            }
        }
    }

    fun addToCart(product: Product, weight: String, price: Double, quantity: Int = 1) {
        viewModelScope.launch {
            repository.addToCart(product, weight, price, quantity)
        }
    }

    fun updateCartQuantity(item: CartItem, count: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(item, count)
        }
    }

    fun removeCartItem(item: CartItem) {
        viewModelScope.launch {
            repository.removeCartItem(item)
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart()
        }
    }

    fun applyCoupon(code: String) {
        viewModelScope.launch {
            val coupon = repository.getCoupon(code)
            if (coupon == null) {
                _appliedCoupon.value = null
                _couponError.value = "Invalid discount coupon code."
            } else if (cartSubtotal.value < coupon.minOrderAmount) {
                _appliedCoupon.value = null
                _couponError.value = "Min order of ₹${coupon.minOrderAmount.toInt()} required for this coupon."
            } else {
                _appliedCoupon.value = coupon
                _couponError.value = null
            }
        }
    }

    fun removeCoupon() {
        _appliedCoupon.value = null
        _couponError.value = null
    }

    // Order Tracking search
    fun setTrackingId(id: String) {
        _trackingId.value = id
        trackOrder()
    }

    fun trackOrder() {
        viewModelScope.launch {
            val id = _trackingId.value.trim()
            if (id.isEmpty()) {
                _trackedOrders.value = emptyList()
                return@launch
            }
            repository.trackOrder(id, id).collect { orders ->
                _trackedOrders.value = orders
            }
        }
    }

    fun checkout(customerName: String, phone: String, email: String, address: String, paymentMethod: String) {
        viewModelScope.launch {
            val sub = cartSubtotal.value
            if (sub <= 0.0) return@launch

            val items = cartItems.value
            val summary = items.joinToString { "${it.name} (${it.weight}) x${it.quantity}" }
            val total = cartTotal.value

            // Generate Booking ID: AZ-458726 style
            val randomNum = (100000..999999).random()
            val bookingId = "AZ-$randomNum"

            val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

            val order = Order(
                bookingId = bookingId,
                customerName = customerName,
                phoneNumber = phone,
                email = email,
                address = address,
                itemsSummary = summary,
                totalAmount = total,
                paymentMethod = paymentMethod,
                status = "Order Received",
                dateTime = dateStr,
                couponApplied = _appliedCoupon.value?.code
            )

            repository.placeOrder(order)

            // Trigger Email Simulation logs
            val adminEmailLog = """
                [ADMIN EMAIL SENT TO: samaynoor26@gmail.com]
                New Premium Order Received!
                Booking ID: $bookingId
                Date & Time: $dateStr
                Customer Name: $customerName
                Phone: $phone
                Email: $email
                Address: $address
                
                Product Items:
                $summary
                Total Payable: ₹$total (incl. GST & Shipping)
                Payment Method: $paymentMethod
                Status: Order Received
            """.trimIndent()

            val customerEmailLog = """
                [CONFIRMATION EMAIL SENT TO: $email]
                Thank you for ordering from Asli Zaiqa Foods!
                Booking ID: $bookingId
                Estimated Delivery: 3-5 Working Days
                
                Items Ordered:
                $summary
                Total Amount Paid/Payable: ₹$total
                Payment Method: $paymentMethod
                
                Address: $address
                Track your live order anytime using your Booking ID in our app!
            """.trimIndent()

            _emailLogs.value = _emailLogs.value + listOf(adminEmailLog, customerEmailLog)

            // Clear Cart and coupon
            repository.clearCart()
            _appliedCoupon.value = null
            _trackingId.value = bookingId // Auto set for tracking screen
            trackOrder()
        }
    }

    // --- Admin Dashboard Actions ---
    fun updateOrderStatusAdmin(bookingId: String, status: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(bookingId, status)
            // Refresh tracking
            trackOrder()
        }
    }

    fun updateStockAdmin(productId: String, status: String) {
        viewModelScope.launch {
            repository.productDao.updateStockStatus(productId, status)
        }
    }

    fun updatePriceAdmin(productId: String, price: Double) {
        viewModelScope.launch {
            repository.productDao.updateProductPrice(productId, price)
        }
    }

    // --- Masala Calculator updates ---
    fun setTeaCups(cups: String) {
        _teaCups.value = cups
    }

    fun setPeopleCount(count: Int) {
        _peopleCount.value = count
    }

    fun setDishType(type: String) {
        _dishType.value = type
    }

    // --- AI Smart Assistant Actions ---
    fun sendChatMessage(message: String, useHighThinking: Boolean = false) {
        if (message.trim().isEmpty()) return
        _aiChatHistory.value = _aiChatHistory.value + (message to true)
        _isAiLoading.value = true

        viewModelScope.launch {
            val systemPrompt = """
                You are the Royal Spice Sommelier of "Asli Zaiqa Foods". 
                Company Name: Asli Zaiqa Foods.
                Tagline: Pure Taste • Premium Quality • Authentic Indian Spices.
                Contact Number: +91 9649700695.
                Address: Suriya Nagar Road, Murli Nagar, Bhanpur, Bhopal – 462038, Madhya Pradesh, India.
                Aesthetics: Premium, elegant dark green and gold Indian spice heritage.
                Provide helpful, authentic advice on Indian cooking, spice ratios, culinary tips, and product information. Match the elegant tone of the brand.
            """.trimIndent()

            val reply = if (useHighThinking) {
                GeminiClient.askGeminiProHighThinking(message, systemPrompt)
            } else {
                GeminiClient.askGemini(message, systemPrompt)
            }

            _aiChatHistory.value = _aiChatHistory.value + (reply to false)
            _isAiLoading.value = false
        }
    }

    fun clearChat() {
        _aiChatHistory.value = listOf(
            "Hello! I am your Asli Zaiqa Royal Spice Assistant. Ask me anything about our premium Indian spice blends, culinary recipes, health benefits, or our store location in Bhopal!" to false
        )
    }

    // Voice Transcription simulation using Gemini
    fun transcribeAudioNote(simulatedSpeechPrompt: String) {
        _isAiLoading.value = true
        viewModelScope.launch {
            val prompt = "The user spoke a voice search or kitchen command: \"$simulatedSpeechPrompt\". Transcribe it clearly, remove stuttering, and return the exact text and search query."
            val transcription = GeminiClient.askGemini(prompt, "You are an expert speech-to-text transcriber for kitchen e-commerce. Return ONLY the transcribed text.")
            _transcriptionResult.value = transcription
            _isAiLoading.value = false

            // Proactively auto-search products if transcription contains products
            val lower = transcription.lowercase()
            if (lower.contains("tea") || lower.contains("chai")) {
                _searchQuery.value = "Chai"
            } else if (lower.contains("garam")) {
                _searchQuery.value = "Garam"
            } else if (lower.contains("paneer")) {
                _searchQuery.value = "Paneer"
            } else if (lower.contains("chilli") || lower.contains("red")) {
                _searchQuery.value = "Chilli"
            } else if (lower.contains("turmeric") || lower.contains("haldi")) {
                _searchQuery.value = "Turmeric"
            } else {
                _searchQuery.value = transcription
            }
        }
    }

    fun clearTranscription() {
        _transcriptionResult.value = null
    }

    // --- AI Image/Video Studio Simulation ---
    fun generateAIImage(prompt: String, size: String, ratio: String) {
        _isGeneratingMedia.value = true
        viewModelScope.launch {
            // Simulated call to gemini-3-pro-image-preview
            val aiPrompt = "Generating studio-quality $ratio image of size $size. Prompt: $prompt"
            // Use Gemini flash to simulate generating the image asset URL or details
            val reply = GeminiClient.askGemini(
                "Create a beautiful description of a generated image of size $size and aspect ratio $ratio based on prompt: $prompt",
                "You are the high-end Gemini Image Studio. Return a beautiful, descriptive result."
            )
            _generatedImagesList.value = _generatedImagesList.value + reply
            _isGeneratingMedia.value = false
        }
    }

    fun generateAIVideo(prompt: String, ratio: String) {
        _isGeneratingMedia.value = true
        viewModelScope.launch {
            // Simulated call to veo-3.1-fast-generate-preview
            val reply = GeminiClient.askGemini(
                "Describe a 1080p, ultra-realistic $ratio aspect ratio Indian spice promo video generated from prompt: $prompt",
                "You are Veo 3.1 Fast Video Studio. Return a professional, luxurious description."
            )
            _generatedVideosList.value = _generatedVideosList.value + reply
            _isGeneratingMedia.value = false
        }
    }

    // Submit Customer Review
    fun getReviewsForProduct(productId: String): Flow<List<Review>> {
        return repository.getReviewsForProduct(productId)
    }

    fun transcribeVoiceComment(simulatedSpeechPrompt: String, onTranscribed: (String) -> Unit) {
        _isAiLoading.value = true
        viewModelScope.launch {
            val prompt = "The user spoke a customer review comment for our royal spices: \"$simulatedSpeechPrompt\". Clean up any stuttering, refine it, and return ONLY the polished, refined review text."
            val transcription = GeminiClient.askGemini(prompt, "You are an expert transcriber. Return ONLY the refined, polished customer review text.")
            onTranscribed(transcription)
            _isAiLoading.value = false
        }
    }

    fun submitProductReview(productId: String, reviewerName: String, rating: Int, comment: String) {
        viewModelScope.launch {
            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val review = Review(
                productId = productId,
                reviewerName = reviewerName,
                rating = rating,
                comment = comment,
                isVerified = true,
                dateTime = dateStr
            )
            repository.insertReview(review)
        }
    }
}
