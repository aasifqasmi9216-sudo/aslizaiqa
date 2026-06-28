package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CartItem
import com.example.data.Order
import com.example.data.Product
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

// --- Main Container ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    val products by viewModel.allProducts.collectAsState()
    val cart by viewModel.cartItems.collectAsState()
    val wishlist by viewModel.wishlistItems.collectAsState()
    val orders by viewModel.allOrders.collectAsState()
    val coupons by viewModel.allCoupons.collectAsState()

    var activeTab by remember { mutableStateOf("Home") }
    val selectedProduct by viewModel.selectedProduct.collectAsState()

    // Checkout and overlays
    var isCartOpen by remember { mutableStateOf(false) }
    var isCheckoutOpen by remember { mutableStateOf(false) }
    var isPaymentGatewayOpen by remember { mutableStateOf(false) }
    var isRecipeTipsOpen by remember { mutableStateOf(false) }

    // Quick contact dialogs
    var isLiveChatOpen by remember { mutableStateOf(false) }
    var isCallNowOpen by remember { mutableStateOf(false) }
    var isWhatsAppOpen by remember { mutableStateOf(false) }

    // Checkout Form fields
    var custName by remember { mutableStateOf("") }
    var custPhone by remember { mutableStateOf("") }
    var custEmail by remember { mutableStateOf("") }
    var custAddress by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("COD") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_icon),
                            contentDescription = "Asli Zaiqa Logo",
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, GoldAccent, RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column {
                            Text(
                                text = "Asli Zaiqa Foods",
                                color = GoldAccent,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif
                            )
                            Text(
                                text = "Pure • Premium • Authentic",
                                color = LightText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Light
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { isCartOpen = true }, modifier = Modifier.testTag("open_cart_button")) {
                        BadgedBox(
                            badge = {
                                if (cart.isNotEmpty()) {
                                    Badge(containerColor = AccentRed) {
                                        Text(text = cart.sumOf { it.quantity }.toString(), color = Color.White)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "Cart", tint = GoldAccent)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PremiumDarkGreen,
                    titleContentColor = GoldAccent
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = PremiumDarkGreen,
                tonalElevation = 8.dp
            ) {
                val tabs = listOf(
                    Triple("Home", Icons.Default.Home, Icons.Outlined.Home),
                    Triple("Shop", Icons.Default.Search, Icons.Outlined.Search),
                    Triple("Calculators", Icons.Default.List, Icons.Outlined.List),
                    Triple("AI Studio", Icons.Default.Face, Icons.Outlined.Face),
                    Triple("Tracking", Icons.Default.LocationOn, Icons.Outlined.LocationOn)
                )
                tabs.forEach { (tabName, selectedIcon, unselectedIcon) ->
                    val isSelected = activeTab == tabName
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            viewModel.setSelectedProduct(null) // Reset detail view
                            activeTab = tabName
                        },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) selectedIcon else unselectedIcon,
                                contentDescription = tabName,
                                tint = if (isSelected) GoldAccent else LightText
                            )
                        },
                        label = {
                            Text(
                                text = tabName,
                                color = if (isSelected) GoldAccent else LightText,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = LightForestGreen
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Call Now Floating action button
                FloatingActionButton(
                    onClick = { isCallNowOpen = true },
                    containerColor = RoyalGold,
                    contentColor = PremiumDarkGreen,
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Phone, contentDescription = "Call Now", modifier = Modifier.size(20.dp))
                }

                // WhatsApp Floating action button
                FloatingActionButton(
                    onClick = { isWhatsAppOpen = true },
                    containerColor = Color(0xFF25D366),
                    contentColor = Color.White,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Send, contentDescription = "WhatsApp Chat", modifier = Modifier.size(24.dp))
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Main content based on selection
            AnimatedContent(
                targetState = selectedProduct to activeTab,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "ScreenTransition"
            ) { (product, tab) ->
                if (product != null) {
                    // Product Details screen overrides normal tab view
                    ProductDetailScreen(
                        product = product,
                        viewModel = viewModel,
                        onBack = { viewModel.setSelectedProduct(null) },
                        onBuyNow = {
                            viewModel.addToCart(product, product.weightOptions.split(",").first(), product.price, 1)
                            isCartOpen = true
                        }
                    )
                } else {
                    when (tab) {
                        "Home" -> HomeScreen(viewModel, onShopClick = { activeTab = "Shop" })
                        "Shop" -> ShopScreen(viewModel)
                        "Calculators" -> CalculatorScreen(viewModel)
                        "AI Studio" -> AiStudioScreen(viewModel)
                        "Tracking" -> TrackingScreen(viewModel)
                    }
                }
            }

            // Cart Drawer sheet / Dialog
            if (isCartOpen) {
                CartDialog(
                    viewModel = viewModel,
                    onClose = { isCartOpen = false },
                    onCheckout = {
                        isCartOpen = false
                        isCheckoutOpen = true
                    }
                )
            }

            // Checkout Dialog sheet
            if (isCheckoutOpen) {
                CheckoutDialog(
                    viewModel = viewModel,
                    custName = custName,
                    custPhone = custPhone,
                    custEmail = custEmail,
                    custAddress = custAddress,
                    selectedPaymentMethod = selectedPaymentMethod,
                    onNameChange = { custName = it },
                    onPhoneChange = { custPhone = it },
                    onEmailChange = { custEmail = it },
                    onAddressChange = { custAddress = it },
                    onPaymentMethodChange = { selectedPaymentMethod = it },
                    onClose = { isCheckoutOpen = false },
                    onSubmit = {
                        isCheckoutOpen = false
                        isPaymentGatewayOpen = true
                    }
                )
            }

            // Secure Payment Gateway Mockup
            if (isPaymentGatewayOpen) {
                PaymentGatewayDialog(
                    totalAmount = viewModel.cartTotal.collectAsState().value,
                    method = selectedPaymentMethod,
                    onSuccess = {
                        viewModel.checkout(custName, custPhone, custEmail, custAddress, selectedPaymentMethod)
                        isPaymentGatewayOpen = false
                        // Clean inputs
                        custName = ""
                        custPhone = ""
                        custEmail = ""
                        custAddress = ""
                        activeTab = "Tracking"
                    },
                    onFailure = {
                        isPaymentGatewayOpen = false
                    }
                )
            }

            // WhatsApp link helper dialog
            if (isWhatsAppOpen) {
                QuickContactDialog(
                    title = "WhatsApp Chat Support",
                    message = "Would you like to connect directly with Asli Zaiqa Foods on WhatsApp?",
                    actionText = "Open WhatsApp (+91 9649700695)",
                    onAction = {
                        uriHandler.openUri("https://wa.me/919649700695?text=Hello%20Asli%20Zaiqa%20Foods!%20I%27m%20interested%20in%20your%20premium%20Indian%20spices.")
                        isWhatsAppOpen = false
                    },
                    onClose = { isWhatsAppOpen = false }
                )
            }

            // Call now dialog
            if (isCallNowOpen) {
                QuickContactDialog(
                    title = "Call Customer Care",
                    message = "Our premium customer care representative is ready to assist you. Dial now?",
                    actionText = "Call +91 9649700695",
                    onAction = {
                        uriHandler.openUri("tel:+919649700695")
                        isCallNowOpen = false
                    },
                    onClose = { isCallNowOpen = false }
                )
            }
        }
    }
}

// --- Quick Contact Alert Dialog ---
@Composable
fun QuickContactDialog(
    title: String,
    message: String,
    actionText: String,
    onAction: () -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(text = title, fontWeight = FontWeight.Bold, color = LightForestGreen) },
        text = { Text(text = message, color = DarkText) },
        confirmButton = {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = LightForestGreen)
            ) {
                Text(text = actionText, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text(text = "Cancel", color = LightForestGreen)
            }
        },
        containerColor = CreamWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

// ==========================================
// SCREEN: HOME
// ==========================================
@Composable
fun HomeScreen(viewModel: MainViewModel, onShopClick: () -> Unit) {
    val products by viewModel.allProducts.collectAsState()
    val context = LocalContext.current
    var emailInput by remember { mutableStateOf("") }
    var emailSubscribed by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Luxury Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "Asli Zaiqa Premium Spices",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Gradient Overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, PremiumDarkGreen.copy(alpha = 0.9f))
                            )
                        )
                )
                // Text overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Pure Taste • Premium Quality",
                        color = GoldAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Authentic Indian Spices",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onShopClick,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(text = "Shop Royal Range", color = PremiumDarkGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Cash Back Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = LightForestGreen),
                border = BorderStroke(1.dp, GoldAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OFFER: FREE SHIPPING ABOVE ₹500",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Get extra 10% Cashback on orders above ₹1000 with coupon FESTIVE20",
                            color = Color.White,
                            fontSize = 11.sp
                        )
                    }
                    Icon(Icons.Default.Star, contentDescription = "Offer", tint = GoldAccent, modifier = Modifier.size(36.dp))
                }
            }
        }

        // 2. Featured / Bestseller Slider
        item {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = "Our Royal Bestsellers",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = LightForestGreen,
                    fontFamily = FontFamily.Serif,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(products.take(4)) { prod ->
                        BestsellerCard(product = prod, onClick = { viewModel.setSelectedProduct(prod) })
                    }
                }
            }
        }

        // 3. Shop by Category Quick Grid
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Shop by Category",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = LightForestGreen,
                    fontFamily = FontFamily.Serif,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                val categories = listOf("Tea Masala", "Garam Masala", "Paneer Masala", "Biryani Masala", "Red Chilli Powder", "Turmeric Powder")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                viewModel.setCategory(cat)
                                onShopClick()
                            },
                            label = { Text(cat, color = LightForestGreen) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardBackgroundLight
                            )
                        )
                    }
                }
            }
        }

        // 4. Why Choose Us Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PremiumDarkGreen)
                    .padding(24.dp)
            ) {
                Text(
                    text = "Why Choose Asli Zaiqa?",
                    color = GoldAccent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                val pointers = listOf(
                    Triple(Icons.Default.Done, "100% Pure & Authentic", "No chemical additives, preservatives, or artificial food coloring. Pure ground spices from selected Indian fields."),
                    Triple(Icons.Default.Favorite, "Premium Handpicked Quality", "Harvested at peak freshness and hand-sorted to retain maximum natural essential oils, texture, and aroma."),
                    Triple(Icons.Default.Info, "Saffron & Royal Blends", "Formulated based on age-old recipes from Royal Indian kitchens, ensuring robust depth in every pinch.")
                )

                pointers.forEach { (icon, title, desc) ->
                    Row(modifier = Modifier.padding(vertical = 8.dp)) {
                        Icon(icon, contentDescription = title, tint = GoldAccent, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = desc, color = LightText, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }
        }

        // 5. Interactive Promotional Video Mockup
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = CreamWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Experience Saffron Harvest",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = LightForestGreen,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Watch how our premium whole cardamoms and Kashmiri saffron are harvested in traditional Indian valleys.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_banner),
                            contentDescription = "Video Preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.7f
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.9f))
                                .clickable {
                                    // Open direct video promo simulation in AI studio tab
                                }
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Play",
                                tint = LightForestGreen,
                                modifier = Modifier
                                    .size(32.dp)
                                    .align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }

        // 6. Testimonials Reviews Slider
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Pure Taste Customer Reviews",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = LightForestGreen,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(8.dp))

                val reviewList = listOf(
                    Triple("Arjun Mehra", 5, "The aroma of Royal Garam Masala is incredible! Just half a spoon brings the restaurant taste to my chicken curry. Highly recommended!"),
                    Triple("Priya Sharma", 5, "I purchased Premium Chai Masala. Absolutely stellar taste, with a strong punch of cardamoms and ginger. Excellent packing!"),
                    Triple("Dr. Alok Verma", 5, "I live in Bhopal, and was surprised by their speed of home delivery. Pure turmeric is highly aromatic. True quality.")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(reviewList) { (name, rating, text) ->
                        Card(
                            modifier = Modifier
                                .width(280.dp)
                                .height(130.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = name, fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 13.sp)
                                    Row {
                                        repeat(rating) {
                                            Icon(Icons.Default.Star, contentDescription = "*", tint = GoldAccent, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = Color(0xFF25D366), modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "Verified Buyer", color = Color(0xFF25D366), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = text,
                                    fontSize = 11.sp,
                                    color = DarkText,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Frequently Asked Questions (FAQ) Section
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Frequently Asked Questions",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = LightForestGreen,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(8.dp))

                val faqs = listOf(
                    "Are Asli Zaiqa spices 100% natural?" to "Yes! Our brand prides itself on sourcing 100% pure raw ingredients, prepared with clean traditional techniques. No colorants, preservatives, or bulking materials are used.",
                    "What is Bhopal delivery timeline?" to "Orders within Bhopal city are dispatched the same day, reaching you within 24-48 hours. National orders take 3-5 business days.",
                    "Do you offer Cash on Delivery (COD)?" to "Yes, we support Cash on Delivery, UPI, Credit/Debit cards, Net Banking, and Wallets at checkout."
                )

                faqs.forEach { (q, a) ->
                    var expanded by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { expanded = !expanded },
                        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = q, fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Expand",
                                    tint = LightForestGreen
                                )
                            }
                            if (expanded) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = a, fontSize = 12.sp, color = DarkText, lineHeight = 16.sp)
                            }
                        }
                    }
                }
            }
        }

        // 8. Bhopal Store Contact Section & Simulated Map
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = PremiumDarkGreen),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Bhopal HQ Store & Map",
                        color = GoldAccent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Address: Suriya Nagar Road, Murli Nagar, Bhanpur, Bhopal – 462038, Madhya Pradesh, India",
                        color = Color.White,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Contact: +91 9649700695",
                        color = GoldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    // Simulated Map layout
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFE0E0E0))
                    ) {
                        // Drawing grid as map representation
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(color = Color(0xFFCADBBF))
                            // Draw simulated map roads
                            drawLine(color = Color.White, start = androidx.compose.ui.geometry.Offset(0f, 60.dp.toPx()), end = androidx.compose.ui.geometry.Offset(size.width, 60.dp.toPx()), strokeWidth = 12.dp.toPx())
                            drawLine(color = Color.White, start = androidx.compose.ui.geometry.Offset(150.dp.toPx(), 0f), end = androidx.compose.ui.geometry.Offset(150.dp.toPx(), size.height), strokeWidth = 12.dp.toPx())
                        }
                        // Pin Icon indicating store
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = "Asli Zaiqa HQ", tint = AccentRed, modifier = Modifier.size(28.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = PremiumDarkGreen),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    "Asli Zaiqa Foods (Bhanpur)",
                                    color = GoldAccent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 9. Newsletter Subscription
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Subscribe to Royal Updates",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = LightForestGreen,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = "Receive periodic cooking tips, luxury recipes, and exclusive discount coupons.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!emailSubscribed) {
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            placeholder = { Text("Enter your email address") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            maxLines = 1,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LightForestGreen,
                                unfocusedBorderColor = Color.LightGray
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (emailInput.contains("@")) {
                                    emailSubscribed = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LightForestGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Subscribe Now", color = Color.White)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, contentDescription = "Success", tint = Color(0xFF25D366))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Subscribed successfully! Check your inbox.", color = Color(0xFF25D366), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

// --- Bestseller card thumbnail ---
@Composable
fun BestsellerCard(product: Product, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(160.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CreamWhite),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(LightForestGreen)
            ) {
                // Background image or icon fallback
                Image(
                    painter = painterResource(
                        id = if (product.imageDrawableName == "img_hero_banner") R.drawable.img_hero_banner else R.drawable.img_app_icon
                    ),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Tag Discount
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentRed),
                    shape = RoundedCornerShape(topStart = 0.dp, bottomEnd = 8.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        "${product.discount}% OFF",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = LightForestGreen
                )
                Text(
                    text = product.category,
                    color = Color.Gray,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "₹${product.price}",
                        fontWeight = FontWeight.Bold,
                        color = LightForestGreen,
                        fontSize = 13.sp
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = GoldAccent.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "View",
                            color = LightForestGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN: SHOP & EXPLORE
// ==========================================
@Composable
fun ShopScreen(viewModel: MainViewModel) {
    val products by viewModel.allProducts.collectAsState()
    val wishlist by viewModel.wishlistItems.collectAsState()
    val searchQ by viewModel.searchQuery.collectAsState()
    val selectedCat by viewModel.selectedCategory.collectAsState()

    val context = LocalContext.current
    var isMicModalOpen by remember { mutableStateOf(false) }
    var micSpeechInput by remember { mutableStateOf("") }
    var isRecordingActive by remember { mutableStateOf(false) }
    var speechErrorMsg by remember { mutableStateOf<String?>(null) }

    val searchSpeechRecognizer = rememberSpeechRecognizer(
        onResult = { result ->
            micSpeechInput = result
            isRecordingActive = false
        },
        onPartialResult = { partial ->
            micSpeechInput = partial
        },
        onError = { err ->
            speechErrorMsg = err
            isRecordingActive = false
        },
        onListeningStateChanged = { listening ->
            isRecordingActive = listening
        }
    )

    val searchMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isMicModalOpen = true
        if (isGranted) {
            speechErrorMsg = null
            searchSpeechRecognizer.startListening()
        } else {
            speechErrorMsg = "Microphone permission denied. Using voice simulation presets below."
        }
    }

    val categories = listOf("All", "Tea Masala", "Garam Masala", "Kitchen King Masala", "Paneer Masala", "Biryani Masala", "Chicken Masala", "Turmeric Powder", "Red Chilli Powder", "Cardamom")

    val filteredProducts = products.filter { prod ->
        val matchesSearch = prod.name.lowercase().contains(searchQ.lowercase()) || prod.category.lowercase().contains(searchQ.lowercase())
        val matchesCat = selectedCat == "All" || prod.category == selectedCat
        matchesSearch && matchesCat
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search bar with Voice search button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQ,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search authentic spices...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input"),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = LightForestGreen) },
                trailingIcon = {
                    if (searchQ.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                maxLines = 1,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LightForestGreen,
                    unfocusedBorderColor = Color.LightGray
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    searchMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier
                    .shadow(1.dp, CircleShape)
                    .background(GoldAccent, CircleShape)
                    .size(48.dp)
                    .testTag("voice_search_button")
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Voice Search", tint = PremiumDarkGreen)
            }
        }

        // Horizontal Category filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            items(categories) { cat ->
                val isSel = selectedCat == cat
                FilterChip(
                    selected = isSel,
                    onClick = { viewModel.setCategory(cat) },
                    label = {
                        Text(
                            cat,
                            color = if (isSel) CreamWhite else LightForestGreen,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CardBackgroundLight,
                        selectedContainerColor = LightForestGreen
                    )
                )
            }
        }

        // List of products
        if (filteredProducts.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Info, contentDescription = "Not found", tint = Color.LightGray, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("No matching royal spices found.", fontWeight = FontWeight.Bold, color = LightForestGreen)
                Text("Try searching for Chai, Garam, or Chili.", color = Color.Gray, fontSize = 12.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredProducts) { product ->
                    val isFav = wishlist.any { it.productId == product.id }
                    ShopProductItemRow(
                        product = product,
                        isFavorite = isFav,
                        onFavoriteToggle = { viewModel.toggleWishlist(product) },
                        onViewDetail = { viewModel.setSelectedProduct(product) }
                    )
                }
            }
        }
    }

    // Voice search Modal
    if (isMicModalOpen) {
        Dialog(onDismissRequest = { 
            searchSpeechRecognizer.stopListening()
            isMicModalOpen = false 
        }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CreamWhite),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Asli Zaiqa Voice Search",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = PremiumDarkGreen,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Search spices & culinary recipes using voice commands",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    // Pulse Circle Microphone Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(100.dp)
                            .clickable {
                                if (isRecordingActive) {
                                    searchSpeechRecognizer.stopListening()
                                } else {
                                    speechErrorMsg = null
                                    searchSpeechRecognizer.startListening()
                                }
                            }
                    ) {
                        // Ambient Pulsing background
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (isRecordingActive) AccentRed.copy(alpha = 0.15f) else GoldAccent.copy(alpha = 0.15f),
                                    CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(
                                    if (isRecordingActive) AccentRed else GoldAccent,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRecordingActive) Icons.Default.Close else Icons.Default.Mic,
                                contentDescription = if (isRecordingActive) "Stop Recording" else "Start Recording",
                                tint = if (isRecordingActive) Color.White else PremiumDarkGreen,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isRecordingActive) "Listening... Speak now" else "Tap Mic to Speak",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isRecordingActive) AccentRed else LightForestGreen
                    )

                    if (speechErrorMsg != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = speechErrorMsg!!,
                            color = AccentRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = micSpeechInput,
                        onValueChange = { micSpeechInput = it },
                        placeholder = { Text("Speech transcription will appear here...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LightForestGreen,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Or simulate speech with voice presets:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PremiumDarkGreen,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val presets = listOf(
                        "I want to order Premium Chai Masala",
                        "Show me the best Garam Masala in shop",
                        "Lakadong turmeric powder",
                        "Biryani masala and green cardamom"
                    )

                    presets.forEach { text ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    micSpeechInput = text
                                    speechErrorMsg = null
                                },
                            colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                        ) {
                            Text(
                                text = "\"$text\"",
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp),
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                color = DarkText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                searchSpeechRecognizer.stopListening()
                                isMicModalOpen = false
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = LightForestGreen)
                        }
                        Button(
                            onClick = {
                                searchSpeechRecognizer.stopListening()
                                if (micSpeechInput.isNotEmpty()) {
                                    viewModel.transcribeAudioNote(micSpeechInput)
                                }
                                isMicModalOpen = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LightForestGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Search", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// --- Shop Product Row item representation ---
@Composable
fun ShopProductItemRow(
    product: Product,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onViewDetail: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewDetail),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(LightForestGreen)
            ) {
                Image(
                    painter = painterResource(
                        id = if (product.imageDrawableName == "img_hero_banner") R.drawable.img_hero_banner else R.drawable.img_app_icon
                    ),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = LightForestGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = product.category,
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onFavoriteToggle, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) AccentRed else Color.LightGray
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (product.stockStatus == "In Stock") Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                        ),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            product.stockStatus,
                            color = if (product.stockStatus == "In Stock") Color(0xFF2E7D32) else AccentRed,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "SKU: ${product.sku}", color = Color.Gray, fontSize = 10.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "₹${product.price}",
                            fontWeight = FontWeight.Bold,
                            color = LightForestGreen,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "₹${(product.price * 1.25).toInt()}",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                    Button(
                        onClick = onViewDetail,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("View details", color = PremiumDarkGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN: PRODUCT DETAIL (HD zoom + options)
// ==========================================
@Composable
fun ProductDetailScreen(
    product: Product,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onBuyNow: () -> Unit
) {
    val context = LocalContext.current
    var selectedWeight by remember { mutableStateOf(product.weightOptions.split(",").first()) }
    var quantity by remember { mutableStateOf(1) }
    var isImageZoomed by remember { mutableStateOf(false) }

    val reviews by viewModel.getReviewsForProduct(product.id).collectAsState(initial = emptyList())
    var reviewerName by remember { mutableStateOf("") }
    var reviewRating by remember { mutableStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }
    var isReviewMicOpen by remember { mutableStateOf(false) }
    var reviewRecordingActive by remember { mutableStateOf(false) }
    var reviewSpeechErrorMsg by remember { mutableStateOf<String?>(null) }

    val reviewSpeechRecognizer = rememberSpeechRecognizer(
        onResult = { result ->
            reviewComment = result
            reviewRecordingActive = false
        },
        onPartialResult = { partial ->
            reviewComment = partial
        },
        onError = { err ->
            reviewSpeechErrorMsg = err
            reviewRecordingActive = false
        },
        onListeningStateChanged = { listening ->
            reviewRecordingActive = listening
        }
    )

    val reviewMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isReviewMicOpen = true
        if (isGranted) {
            reviewSpeechErrorMsg = null
            reviewSpeechRecognizer.startListening()
        } else {
            reviewSpeechErrorMsg = "Microphone permission denied. Use voice simulation presets below."
        }
    }

    val detailPrice = when (selectedWeight) {
        "50g" -> product.price
        "100g" -> product.price * 1.8
        "250g" -> product.price * 4.0
        "500g" -> product.price * 7.5
        else -> product.price
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Hero Image back stack
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                Image(
                    painter = painterResource(
                        id = if (product.imageDrawableName == "img_hero_banner") R.drawable.img_hero_banner else R.drawable.img_app_icon
                    ),
                    contentDescription = product.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { isImageZoomed = true },
                    contentScale = ContentScale.Crop
                )
                // Back Button
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(12.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        .align(Alignment.TopStart)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                // Info Overlay
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentRed),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        "${product.discount}% FESTIVE DISCOUNT",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Product title & Category & Rating info
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = product.name,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = LightForestGreen,
                    fontFamily = FontFamily.Serif
                )
                Text(text = product.category, color = Color.Gray, fontSize = 13.sp)

                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(5) {
                        Icon(Icons.Default.Star, contentDescription = "*", tint = GoldAccent, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("4.9 (120 verified reviews)", color = DarkText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Pricing, options weight & quantity
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackgroundLight),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Premium Price", fontSize = 11.sp, color = Color.Gray)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "₹${String.format("%.2f", detailPrice)}",
                                    color = LightForestGreen,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "₹${String.format("%.2f", detailPrice * 1.3)}",
                                    color = Color.LightGray,
                                    fontSize = 13.sp,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = LightForestGreen),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "GST 5% Incl.",
                                color = GoldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Select Packaging Weight Option:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LightForestGreen)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        product.weightOptions.split(",").forEach { wt ->
                            val isSelected = selectedWeight == wt
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedWeight = wt },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) LightForestGreen else Color.White
                                ),
                                border = BorderStroke(1.dp, if (isSelected) GoldAccent else Color.LightGray)
                            ) {
                                Text(
                                    wt,
                                    color = if (isSelected) GoldAccent else DarkText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Order Quantity:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LightForestGreen)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconButton(
                                onClick = { if (quantity > 1) quantity-- },
                                modifier = Modifier
                                    .background(Color.White, CircleShape)
                                    .size(32.dp)
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minus")
                            }
                            Text(text = quantity.toString(), fontWeight = FontWeight.Bold, color = LightForestGreen)
                            IconButton(
                                onClick = { quantity++ },
                                modifier = Modifier
                                    .background(Color.White, CircleShape)
                                    .size(32.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Plus")
                            }
                        }
                    }
                }
            }
        }

        // Action Buttons: Add to Cart & Buy Now
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.addToCart(product, selectedWeight, detailPrice, quantity)
                        ToastHelper.show(context, "Added ${product.name} to Cart")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_to_cart_button"),
                    border = BorderStroke(1.5.dp, LightForestGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LightForestGreen)
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add to Cart", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onBuyNow,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("buy_now_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = "Buy", tint = PremiumDarkGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buy Now", fontWeight = FontWeight.Bold, color = PremiumDarkGreen)
                }
            }
        }

        // Description, Ingredients, Benefits, Usage, Nutritional details
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                val details = listOf(
                    "Product Description" to product.description,
                    "Key Ingredients" to product.ingredients,
                    "Health Benefits" to product.benefits,
                    "Suggested Usage" to product.usage,
                    "Nutritional Value" to product.nutritionalInfo
                )
                details.forEach { (title, content) ->
                    Text(text = title, fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = content, fontSize = 12.sp, color = DarkText, lineHeight = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        // Customer Reviews list
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Divider(color = Color.LightGray.copy(alpha = 0.5f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customer Reviews",
                        fontWeight = FontWeight.Bold,
                        color = LightForestGreen,
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = "${reviews.size} reviews",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                
                if (reviews.isEmpty()) {
                    Text(
                        text = "No reviews yet. Be the first to review this spice!",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    reviews.forEach { rev ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackgroundLight),
                            border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rev.reviewerName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = PremiumDarkGreen
                                    )
                                    Text(
                                        text = rev.dateTime,
                                        color = Color.LightGray,
                                        fontSize = 10.sp
                                    )
                                }
                                Row(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(rev.rating) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = "*",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    repeat(5 - rev.rating) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = "",
                                            tint = Color.LightGray,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    if (rev.isVerified) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = LightForestGreen.copy(alpha = 0.1f)),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                "Verified Buyer",
                                                color = LightForestGreen,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = rev.comment,
                                    fontSize = 11.sp,
                                    color = DarkText,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Voice-powered write a review form
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = CreamWhite),
                border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Write a Royal Review",
                        fontWeight = FontWeight.Bold,
                        color = PremiumDarkGreen,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = "Use your voice to dictate and refine your review instantly!",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Reviewer Name Field
                    OutlinedTextField(
                        value = reviewerName,
                        onValueChange = { reviewerName = it },
                        label = { Text("Your Name", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth().testTag("reviewer_name_input"),
                        maxLines = 1,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LightForestGreen,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Star Rating selector
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text("Rating:  ", fontSize = 12.sp, color = DarkText, fontWeight = FontWeight.Bold)
                        repeat(5) { index ->
                            val starNum = index + 1
                            IconButton(
                                onClick = { reviewRating = starNum },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "$starNum Stars",
                                    tint = if (reviewRating >= starNum) GoldAccent else Color.LightGray,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    // Review comment with mic button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = reviewComment,
                            onValueChange = { reviewComment = it },
                            label = { Text("Your Experience", fontSize = 11.sp) },
                            placeholder = { Text("How does the spice smell and taste?", fontSize = 11.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .height(100.dp)
                                .testTag("review_comment_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LightForestGreen,
                                unfocusedBorderColor = Color.LightGray
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                reviewMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier
                                .shadow(1.dp, CircleShape)
                                .background(GoldAccent, CircleShape)
                                .size(48.dp)
                                .testTag("review_voice_button")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Voice Dictate Review", tint = PremiumDarkGreen)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // Submit Review Button
                    Button(
                        onClick = {
                            if (reviewerName.trim().isEmpty() || reviewComment.trim().isEmpty()) {
                                ToastHelper.show(context, "Please enter your name and review comment.")
                            } else {
                                viewModel.submitProductReview(
                                    productId = product.id,
                                    reviewerName = reviewerName.trim(),
                                    rating = reviewRating,
                                    comment = reviewComment.trim()
                                )
                                ToastHelper.show(context, "Royal review submitted successfully!")
                                reviewerName = ""
                                reviewComment = ""
                                reviewRating = 5
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("submit_review_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = LightForestGreen)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Submit", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Submit Royal Review", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Voice dictation Modal for reviews
    if (isReviewMicOpen) {
        Dialog(onDismissRequest = { 
            reviewSpeechRecognizer.stopListening()
            isReviewMicOpen = false 
        }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CreamWhite),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Voice Review Dictation",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = PremiumDarkGreen,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Dictate your culinary review with smart AI polishing",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    // Pulse Circle Microphone Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(100.dp)
                            .clickable {
                                if (reviewRecordingActive) {
                                    reviewSpeechRecognizer.stopListening()
                                } else {
                                    reviewSpeechErrorMsg = null
                                    reviewSpeechRecognizer.startListening()
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (reviewRecordingActive) AccentRed.copy(alpha = 0.15f) else GoldAccent.copy(alpha = 0.15f),
                                    CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(
                                    if (reviewRecordingActive) AccentRed else GoldAccent,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (reviewRecordingActive) Icons.Default.Close else Icons.Default.Mic,
                                contentDescription = if (reviewRecordingActive) "Stop Dictation" else "Start Dictation",
                                tint = if (reviewRecordingActive) Color.White else PremiumDarkGreen,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (reviewRecordingActive) "Dictating... Speak now" else "Tap Mic to Dictate",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (reviewRecordingActive) AccentRed else LightForestGreen
                    )

                    if (reviewSpeechErrorMsg != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = reviewSpeechErrorMsg!!,
                            color = AccentRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        placeholder = { Text("Your spoken review text will appear here...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LightForestGreen,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Or simulate speech with voice presets:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PremiumDarkGreen,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val presets = listOf(
                        "The aroma of cardamoms is absolutely exquisite! Perfect quality and very fresh.",
                        "Best Garam Masala I have ever tasted. Highly recommended for rich chicken recipes.",
                        "Absolutely authentic flavor! True premium Indian heritage spices.",
                        "Perfect balance of heat and sweet scent. My guests loved the biryani!"
                    )

                    presets.forEach { text ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    reviewComment = text
                                    reviewSpeechErrorMsg = null
                                },
                            colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                        ) {
                            Text(
                                text = "\"$text\"",
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp),
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                color = DarkText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                reviewSpeechRecognizer.stopListening()
                                isReviewMicOpen = false
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = LightForestGreen)
                        }
                        Button(
                            onClick = {
                                reviewSpeechRecognizer.stopListening()
                                if (reviewComment.isNotEmpty()) {
                                    viewModel.transcribeVoiceComment(reviewComment) { refined ->
                                        reviewComment = refined
                                    }
                                }
                                isReviewMicOpen = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LightForestGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Polished & Add", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Interactive HD Zoom Overlay dialog
    if (isImageZoomed) {
        Dialog(onDismissRequest = { isImageZoomed = false }) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f))
                    .clickable { isImageZoomed = false }
            ) {
                Image(
                    painter = painterResource(
                        id = if (product.imageDrawableName == "img_hero_banner") R.drawable.img_hero_banner else R.drawable.img_app_icon
                    ),
                    contentDescription = "Zoomed " + product.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(16.dp),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = { isImageZoomed = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(24.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(36.dp))
                }
            }
        }
    }
}

// ==========================================
// SCREEN: SMART MASALA QUANTITY CALCULATORS
// ==========================================
@Composable
fun CalculatorScreen(viewModel: MainViewModel) {
    val teaCups by viewModel.teaCups.collectAsState()
    val teaMasalaRec by viewModel.teaMasalaRecommended.collectAsState()

    val people by viewModel.peopleCount.collectAsState()
    val dish by viewModel.dishType.collectAsState()
    val cookingRec by viewModel.cookingRecommendation.collectAsState()

    var activeCalcTab by remember { mutableStateOf("Cooking") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = if (activeCalcTab == "Cooking") 0 else 1,
            containerColor = PremiumDarkGreen,
            contentColor = GoldAccent
        ) {
            Tab(
                selected = activeCalcTab == "Cooking",
                onClick = { activeCalcTab = "Cooking" },
                text = { Text("Cooking Calculator", color = if (activeCalcTab == "Cooking") GoldAccent else LightText) }
            )
            Tab(
                selected = activeCalcTab == "Tea",
                onClick = { activeCalcTab = "Tea" },
                text = { Text("Royal Tea Calculator", color = if (activeCalcTab == "Tea") GoldAccent else LightText) }
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (activeCalcTab == "Cooking") {
                // Number of People selection
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Cooking for How Many People?", fontWeight = FontWeight.Bold, color = LightForestGreen)
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = LightForestGreen)
                                ) {
                                    Text(
                                        "$people People",
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Slider(
                                value = people.toFloat(),
                                onValueChange = { viewModel.setPeopleCount(it.toInt()) },
                                valueRange = 1f..20f,
                                steps = 19,
                                colors = SliderDefaults.colors(
                                    thumbColor = GoldAccent,
                                    activeTrackColor = LightForestGreen
                                )
                            )
                        }
                    }
                }

                // Dish Type selection
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Select Indian Culinary Dish Type:", fontWeight = FontWeight.Bold, color = LightForestGreen)
                            Spacer(modifier = Modifier.height(8.dp))

                            val dishes = listOf("Rice", "Dal", "Chicken", "Mutton", "Paneer", "Vegetables", "Biryani", "Curry", "Lassi")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                dishes.forEach { d ->
                                    val isSel = d == dish
                                    FilterChip(
                                        selected = isSel,
                                        onClick = { viewModel.setDishType(d) },
                                        label = { Text(d, color = if (isSel) CreamWhite else LightForestGreen) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = Color.White,
                                            selectedContainerColor = LightForestGreen
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Recommender details
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CreamWhite),
                        border = BorderStroke(1.dp, GoldAccent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Recommended Spices for $dish ($people People)",
                                    fontWeight = FontWeight.Bold,
                                    color = LightForestGreen,
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Serif
                                )
                                Icon(Icons.Default.Check, contentDescription = "Calc", tint = GoldAccent)
                            }
                            Spacer(modifier = Modifier.height(12.dp))

                            val spiceRecommendations = listOf(
                                "Garam Masala" to cookingRec.garamMasala,
                                "Chilli Powder" to cookingRec.chilliPowder,
                                "Turmeric Powder" to cookingRec.turmeric,
                                "Coriander Powder" to cookingRec.coriander,
                                "Cumin / Jeera" to cookingRec.cumin,
                                "Salt Requirement" to cookingRec.salt
                            )

                            spiceRecommendations.forEach { (spice, valStr) ->
                                if (valStr != "N/A") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = spice, color = DarkText, fontSize = 13.sp)
                                        Text(text = valStr, fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 13.sp)
                                    }
                                    Divider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = LightForestGreen.copy(alpha = 0.1f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Royal Chef's Preparation Tip:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LightForestGreen)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = cookingRec.customNotes, fontSize = 11.sp, color = DarkText)
                                }
                            }
                        }
                    }
                }
            } else {
                // TEA CALCULATOR
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Select Tea Batch Volume:", fontWeight = FontWeight.Bold, color = LightForestGreen)
                            Spacer(modifier = Modifier.height(12.dp))

                            val teaSizes = listOf("1 Cup", "2 Cups", "4 Cups", "6 Cups", "10 Cups", "Family Size")
                            teaSizes.forEach { sz ->
                                val isSel = teaCups == sz
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setTeaCups(sz) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSel,
                                        onClick = { viewModel.setTeaCups(sz) },
                                        colors = RadioButtonDefaults.colors(selectedColor = LightForestGreen)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = sz, color = DarkText, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                                }
                                Divider(color = Color.LightGray.copy(alpha = 0.4f))
                            }
                        }
                    }
                }

                // Tea masala recommendation
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CreamWhite),
                        border = BorderStroke(1.dp, GoldAccent)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = "Tea", tint = GoldAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Chai Masala Recommendation", fontWeight = FontWeight.Bold, color = LightForestGreen, fontFamily = FontFamily.Serif)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Batch Volume: $teaCups", fontSize = 12.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Exact Chai Masala Quantity:", fontSize = 13.sp, color = DarkText)
                                Text(text = teaMasalaRec, fontWeight = FontWeight.Bold, color = AccentRed, fontSize = 14.sp)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Tip: Add Chai Masala alongside boiling water and milk before straining to extract full volatile cardamoms, cinnamon, and pepper flavors.",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN: AI KITCHEN STUDIO (Veo generation)
// ==========================================
@Composable
fun AiStudioScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val history by viewModel.aiChatHistory.collectAsState()
    val isAiLoading by viewModel.isAiLoading.collectAsState()
    val transcription by viewModel.transcriptionResult.collectAsState()

    val generatedImages by viewModel.generatedImagesList.collectAsState()
    val generatedVideos by viewModel.generatedVideosList.collectAsState()
    val isGeneratingMedia by viewModel.isGeneratingMedia.collectAsState()

    var activeAiTab by remember { mutableStateOf("Sommelier") }

    // Sommelier Message fields
    var sommelierInput by remember { mutableStateOf("") }
    var useDeepThinking by remember { mutableStateOf(false) }

    // Studio Generation fields
    var generatorPrompt by remember { mutableStateOf("") }
    var generatorMediaType by remember { mutableStateOf("Video") } // Video (Veo) or Image (Gemini)
    var selectedAspect by remember { mutableStateOf("16:9") }
    var selectedSize by remember { mutableStateOf("1K") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = if (activeAiTab == "Sommelier") 0 else 1,
            containerColor = PremiumDarkGreen,
            contentColor = GoldAccent
        ) {
            Tab(
                selected = activeAiTab == "Sommelier",
                onClick = { activeAiTab = "Sommelier" },
                text = { Text("Royal AI Sommelier", color = if (activeAiTab == "Sommelier") GoldAccent else LightText) }
            )
            Tab(
                selected = activeAiTab == "Studio",
                onClick = { activeAiTab = "Studio" },
                text = { Text("Veo Video & Image Studio", color = if (activeAiTab == "Studio") GoldAccent else LightText) }
            )
        }

        if (activeAiTab == "Sommelier") {
            // SOMMELIER CHAT INTERFACE
            Column(modifier = Modifier.fillMaxSize()) {
                // Transcription toast helper
                if (transcription != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = LightForestGreen.copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Speech Input", tint = LightForestGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Speech Transcribed:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LightForestGreen)
                                Text("\"$transcription\"", fontSize = 12.sp, color = DarkText)
                            }
                            IconButton(onClick = { viewModel.clearTranscription() }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    }
                }

                // Chat Messages Scroll
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history) { (msg, isUser) ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUser) LightForestGreen else CardBackgroundLight
                                ),
                                shape = RoundedCornerShape(
                                    topStart = 12.dp,
                                    topEnd = 12.dp,
                                    bottomStart = if (isUser) 12.dp else 0.dp,
                                    bottomEnd = if (isUser) 0.dp else 12.dp
                                ),
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (isUser) "You" else "Sommelier Chef",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = if (isUser) GoldAccent else LightForestGreen
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = msg, fontSize = 12.sp, color = if (isUser) CreamWhite else DarkText, lineHeight = 16.sp)
                                }
                            }
                        }
                    }
                    if (isAiLoading) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(color = LightForestGreen, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Chef is blending spices...", fontSize = 11.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = Color.Gray)
                            }
                        }
                    }
                }

                // Bottom Chat inputs
                Divider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CreamWhite)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = useDeepThinking,
                                onCheckedChange = { useDeepThinking = it },
                                colors = CheckboxDefaults.colors(checkedColor = LightForestGreen)
                            )
                            Text("Deep AI Reasoning (High Thinking)", fontSize = 11.sp, color = DarkText)
                        }
                        TextButton(onClick = { viewModel.clearChat() }) {
                            Text("Clear Chat", color = AccentRed, fontSize = 11.sp)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = sommelierInput,
                            onValueChange = { sommelierInput = it },
                            placeholder = { Text("Ask Sommelier Chef...") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input"),
                            maxLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LightForestGreen,
                                unfocusedBorderColor = Color.LightGray
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (sommelierInput.trim().isNotEmpty()) {
                                    viewModel.sendChatMessage(sommelierInput, useDeepThinking)
                                    sommelierInput = ""
                                }
                            },
                            modifier = Modifier
                                .background(LightForestGreen, CircleShape)
                                .size(44.dp)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                        }
                    }
                }
            }
        } else {
            // STUDIO GENERATION (Veo text-to-video / Gemini-pro-image-preview aspect-ratio)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Veo Promo Studio controls", fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Describe the promotional media you want to generate. Powered by veo-3.1-fast-generate-preview video modeling and gemini-3-pro-image-preview styling.", fontSize = 11.sp, color = Color.Gray)

                            Spacer(modifier = Modifier.height(12.dp))
                            // Media selection
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { generatorMediaType = "Video" }) {
                                    RadioButton(selected = generatorMediaType == "Video", onClick = { generatorMediaType = "Video" }, colors = RadioButtonDefaults.colors(selectedColor = LightForestGreen))
                                    Text("Veo Video Generator", fontSize = 12.sp, color = DarkText)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { generatorMediaType = "Image" }) {
                                    RadioButton(selected = generatorMediaType == "Image", onClick = { generatorMediaType = "Image" }, colors = RadioButtonDefaults.colors(selectedColor = LightForestGreen))
                                    Text("Gemini Image Generator", fontSize = 12.sp, color = DarkText)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = generatorPrompt,
                                onValueChange = { generatorPrompt = it },
                                placeholder = {
                                    Text(
                                        if (generatorMediaType == "Video") "e.g. Cardamoms falling inside boiling milk tea in highly realistic coziness"
                                        else "e.g. Premium whole Indian spice jars sitting on a golden palace shelf, high contrast"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LightForestGreen,
                                    unfocusedBorderColor = Color.LightGray
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            // Options
                            Text("Aspect Ratio:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LightForestGreen)
                            Spacer(modifier = Modifier.height(4.dp))
                            val aspects = listOf("1:1", "16:9", "9:16", "3:4", "21:9")
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                aspects.forEach { asp ->
                                    val isSel = selectedAspect == asp
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedAspect = asp },
                                        colors = CardDefaults.cardColors(containerColor = if (isSel) LightForestGreen else Color.White),
                                        border = BorderStroke(1.dp, if (isSel) GoldAccent else Color.LightGray)
                                    ) {
                                        Text(asp, fontSize = 10.sp, color = if (isSel) GoldAccent else DarkText, textAlign = TextAlign.Center, modifier = Modifier.padding(6.dp))
                                    }
                                }
                            }

                            if (generatorMediaType == "Image") {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Quality Resolution:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LightForestGreen)
                                Spacer(modifier = Modifier.height(4.dp))
                                val sizes = listOf("1K", "2K", "4K")
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    sizes.forEach { sz ->
                                        val isSel = selectedSize == sz
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedSize = sz },
                                            colors = CardDefaults.cardColors(containerColor = if (isSel) LightForestGreen else Color.White),
                                            border = BorderStroke(1.dp, if (isSel) GoldAccent else Color.LightGray)
                                        ) {
                                            Text(sz, fontSize = 10.sp, color = if (isSel) GoldAccent else DarkText, textAlign = TextAlign.Center, modifier = Modifier.padding(6.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    if (generatorPrompt.trim().isNotEmpty()) {
                                        if (generatorMediaType == "Video") {
                                            viewModel.generateAIVideo(generatorPrompt, selectedAspect)
                                        } else {
                                            viewModel.generateAIImage(generatorPrompt, selectedSize, selectedAspect)
                                        }
                                        generatorPrompt = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isGeneratingMedia
                            ) {
                                Text(
                                    if (isGeneratingMedia) "Synthesizing Media..." else "Generate Spice Promo",
                                    color = PremiumDarkGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (generatedVideos.isNotEmpty() || generatedImages.isNotEmpty()) {
                    item {
                        Text(
                            text = "Generated Media Showcase",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = LightForestGreen,
                            fontFamily = FontFamily.Serif
                        )
                    }

                    items(generatedVideos) { desc ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = PremiumDarkGreen),
                            border = BorderStroke(1.dp, GoldAccent)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Menu, contentDescription = "Video", tint = GoldAccent)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Veo Video Generation complete!", fontWeight = FontWeight.Bold, color = GoldAccent, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(desc, fontSize = 11.sp, color = Color.White, lineHeight = 15.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("MAPPED TO: models/veo-3.1-fast-generate-preview", color = Color.LightGray, fontSize = 9.sp)
                            }
                        }
                    }

                    items(generatedImages) { desc ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = LightForestGreen.copy(alpha = 0.1f)),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = "Image", tint = GoldAccent)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Gemini Pro Image generated!", fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(desc, fontSize = 11.sp, color = DarkText, lineHeight = 15.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("MAPPED TO: models/gemini-3-pro-image-preview", color = Color.Gray, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN: TRACKING & ADMIN CENTER (SEO tagger)
// ==========================================
@Composable
fun TrackingScreen(viewModel: MainViewModel) {
    val trackId by viewModel.trackingId.collectAsState()
    val trackedOrders by viewModel.trackedOrders.collectAsState()
    val emailLogs by viewModel.emailLogs.collectAsState()

    var activeTrackingTab by remember { mutableStateOf("Track") }

    // Admin state fields
    var adminUpdateStatusId by remember { mutableStateOf("") }
    var adminUpdateStatusValue by remember { mutableStateOf("Packed") }

    // SEO tagger fields
    var seoProductName by remember { mutableStateOf("Premium Chai Masala") }
    var seoKeywords by remember { mutableStateOf("indian tea masala, premium chai spices, buy chai powder bhopal") }
    var generatedSeoTitle by remember { mutableStateOf("") }
    var generatedSeoDesc by remember { mutableStateOf("") }
    var generatedSeoSchema by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = if (activeTrackingTab == "Track") 0 else if (activeTrackingTab == "Admin") 1 else 2,
            containerColor = PremiumDarkGreen,
            contentColor = GoldAccent
        ) {
            Tab(
                selected = activeTrackingTab == "Track",
                onClick = { activeTrackingTab = "Track" },
                text = { Text("Track Order", color = if (activeTrackingTab == "Track") GoldAccent else LightText, fontSize = 11.sp) }
            )
            Tab(
                selected = activeTrackingTab == "Admin",
                onClick = { activeTrackingTab = "Admin" },
                text = { Text("Admin Console", color = if (activeTrackingTab == "Admin") GoldAccent else LightText, fontSize = 11.sp) }
            )
            Tab(
                selected = activeTrackingTab == "SEO",
                onClick = { activeTrackingTab = "SEO" },
                text = { Text("SEO Tag Generator", color = if (activeTrackingTab == "SEO") GoldAccent else LightText, fontSize = 11.sp) }
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (activeTrackingTab == "Track") {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Live Order Tracking", fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 15.sp)
                            Text("Track your premium spices using your automatically generated Booking ID (e.g. AZ-458726), phone number, or registered email.", fontSize = 11.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = trackId,
                                onValueChange = { viewModel.setTrackingId(it) },
                                placeholder = { Text("Enter Booking ID or Mobile...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tracking_input"),
                                trailingIcon = {
                                    IconButton(onClick = { viewModel.trackOrder() }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Track", tint = LightForestGreen)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LightForestGreen,
                                    unfocusedBorderColor = Color.LightGray
                                )
                            )
                        }
                    }
                }

                if (trackedOrders.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = "Search", tint = Color.LightGray, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No active order tracked.", fontWeight = FontWeight.Bold, color = LightForestGreen)
                            Text("Input a correct Booking ID to see live dispatch stages.", color = Color.Gray, fontSize = 11.sp)
                        }
                    }
                } else {
                    items(trackedOrders) { order ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CreamWhite),
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Booking ID: ${order.bookingId}", fontWeight = FontWeight.Bold, color = LightForestGreen)
                                    Text(order.dateTime.substringBefore(" "), color = Color.Gray, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Customer: ${order.customerName}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Items: ${order.itemsSummary}", fontSize = 12.sp, color = DarkText)
                                Text("Total: ₹${order.totalAmount} | Payment: ${order.paymentMethod}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LightForestGreen)

                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Live Stages of Delivery:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LightForestGreen)
                                Spacer(modifier = Modifier.height(8.dp))

                                val stages = listOf(
                                    "Order Received",
                                    "Packed",
                                    "Dispatched",
                                    "In Transit",
                                    "Out For Delivery",
                                    "Delivered"
                                )
                                val currentStageIndex = stages.indexOf(order.status)

                                stages.forEachIndexed { idx, stage ->
                                    val isCompleted = idx <= currentStageIndex
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.Info,
                                            contentDescription = stage,
                                            tint = if (isCompleted) GoldAccent else Color.LightGray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stage,
                                            color = if (isCompleted) LightForestGreen else Color.Gray,
                                            fontWeight = if (stage == order.status) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 12.sp,
                                            textDecoration = if (idx < currentStageIndex) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeTrackingTab == "Admin") {
                // ADMIN CONSOLE
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PremiumDarkGreen),
                        border = BorderStroke(1.dp, GoldAccent)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Store Dispatch Control Panel", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Update live shipping stages for active Customer bookings here.", color = Color.White, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = adminUpdateStatusId,
                                onValueChange = { adminUpdateStatusId = it },
                                placeholder = { Text("e.g. AZ-458726") },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Enter Order Booking ID to Update") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldAccent,
                                    unfocusedBorderColor = Color.LightGray,
                                    focusedLabelColor = GoldAccent,
                                    unfocusedLabelColor = Color.LightGray
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Select Status Stage:", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            val stagesList = listOf("Packed", "Dispatched", "In Transit", "Out For Delivery", "Delivered")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                stagesList.forEach { st ->
                                    val isSel = adminUpdateStatusValue == st
                                    Card(
                                        modifier = Modifier.clickable { adminUpdateStatusValue = st },
                                        colors = CardDefaults.cardColors(containerColor = if (isSel) GoldAccent else Color.White),
                                        border = BorderStroke(1.dp, if (isSel) GoldAccent else Color.LightGray)
                                    ) {
                                        Text(st, fontSize = 11.sp, color = if (isSel) PremiumDarkGreen else DarkText, modifier = Modifier.padding(8.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (adminUpdateStatusId.isNotEmpty()) {
                                        viewModel.updateOrderStatusAdmin(adminUpdateStatusId, adminUpdateStatusValue)
                                        adminUpdateStatusId = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Update Booking Status", color = PremiumDarkGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Email Notification Simulations logs
                if (emailLogs.isNotEmpty()) {
                    item {
                        Text("Simulated Email Notifications Logs", fontWeight = FontWeight.Bold, color = LightForestGreen)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Real-time email dispatches mapped to samaynoor26@gmail.com:", fontSize = 11.sp, color = Color.Gray)
                    }

                    items(emailLogs.reversed()) { log ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardBackgroundLight),
                            border = BorderStroke(1.dp, Color.LightGray),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = log,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(12.dp),
                                fontFamily = FontFamily.Monospace,
                                color = DarkText
                            )
                        }
                    }
                }
            } else {
                // SEO TAG GENERATOR UTILITY
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("SEO Tag Generator Tool", fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 15.sp)
                            Text("Asli Zaiqa owner can input spices and generate search metadata tags instantly.", fontSize = 11.sp, color = Color.Gray)

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = seoProductName,
                                onValueChange = { seoProductName = it },
                                label = { Text("Product / Page Name") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = seoKeywords,
                                onValueChange = { seoKeywords = it },
                                label = { Text("Target Focus Keywords") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    generatedSeoTitle = "Buy $seoProductName Online | Asli Zaiqa Premium Spices Bhopal"
                                    generatedSeoDesc = "Order authentic, pure $seoProductName prepared under high royal standards. Sourced from organic Indian farmers. Free shipping above 500 INR across Bhopal. Call +91 9649700695."
                                    generatedSeoSchema = """
                                        {
                                          "@context": "https://schema.org/",
                                          "@type": "Product",
                                          "name": "$seoProductName",
                                          "brand": {
                                            "@type": "Brand",
                                            "name": "Asli Zaiqa Foods"
                                          },
                                          "offers": {
                                            "@type": "Offer",
                                            "priceCurrency": "INR",
                                            "seller": "Asli Zaiqa Foods Bhopal"
                                          }
                                        }
                                    """.trimIndent()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LightForestGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Generate SEO Tags", color = Color.White)
                            }
                        }
                    }
                }

                if (generatedSeoTitle.isNotEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CreamWhite),
                            border = BorderStroke(1.dp, GoldAccent)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Generated SEO Results:", fontWeight = FontWeight.Bold, color = LightForestGreen, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(8.dp))

                                Text("Meta Title (SEO Optimized):", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LightForestGreen)
                                Text(generatedSeoTitle, fontSize = 11.sp, color = DarkText)

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Meta Description:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LightForestGreen)
                                Text(generatedSeoDesc, fontSize = 11.sp, color = DarkText)

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Schema JSON-LD Markup:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LightForestGreen)
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CardBackgroundLight)
                                ) {
                                    Text(
                                        generatedSeoSchema,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = DarkText,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("robots.txt Rule generated:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LightForestGreen)
                                Text("User-agent: *\nAllow: /shop/product/${seoProductName.replace(" ", "-").lowercase()}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// OVERLAY: SHOPPING CART DRAWER
// ==========================================
@Composable
fun CartDialog(
    viewModel: MainViewModel,
    onClose: () -> Unit,
    onCheckout: () -> Unit
) {
    val items by viewModel.cartItems.collectAsState()
    val subtotal by viewModel.cartSubtotal.collectAsState()
    val gst by viewModel.gstAmount.collectAsState()
    val shipping by viewModel.shippingFee.collectAsState()
    val discount by viewModel.cartDiscount.collectAsState()
    val total by viewModel.cartTotal.collectAsState()

    var couponInput by remember { mutableStateOf("") }
    val appliedCoupon by viewModel.appliedCoupon.collectAsState()
    val couponError by viewModel.couponError.collectAsState()

    Dialog(onDismissRequest = onClose) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CreamWhite),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(8.dp),
            border = BorderStroke(1.dp, GoldAccent)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Royal Spice Cart", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = LightForestGreen, fontFamily = FontFamily.Serif)
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = LightForestGreen)
                    }
                }

                if (items.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "Empty", tint = Color.LightGray, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Your spice cart is currently empty.", fontWeight = FontWeight.Bold, color = LightForestGreen)
                        Text("Browse our store to find authentic aromas.", color = Color.Gray, fontSize = 11.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items) { item ->
                            CartItemRow(item = item, viewModel = viewModel)
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                    // Coupon Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = couponInput,
                            onValueChange = { couponInput = it },
                            placeholder = { Text("WELOME10, ASLIZAIQA") },
                            modifier = Modifier.weight(1f),
                            label = { Text("Coupon Code") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LightForestGreen,
                                unfocusedBorderColor = Color.LightGray
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (appliedCoupon == null) {
                            Button(
                                onClick = {
                                    if (couponInput.isNotEmpty()) {
                                        viewModel.applyCoupon(couponInput)
                                        couponInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LightForestGreen)
                            ) {
                                Text("Apply", color = Color.White)
                            }
                        } else {
                            IconButton(onClick = { viewModel.removeCoupon() }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove Coupon", tint = AccentRed)
                            }
                        }
                    }

                    if (couponError != null) {
                        Text(text = couponError!!, color = AccentRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                    }
                    if (appliedCoupon != null) {
                        Text(text = "Coupon ${appliedCoupon!!.code} applied! Got ${appliedCoupon!!.discountPercent}% discount.", color = Color(0xFF2E7D32), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Cost Details
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardBackgroundLight)
                            .padding(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal:", fontSize = 12.sp, color = DarkText)
                            Text("₹${String.format("%.2f", subtotal)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (discount > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Coupon Discount:", fontSize = 12.sp, color = Color(0xFF2E7D32))
                                Text("- ₹${String.format("%.2f", discount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("GST (5%):", fontSize = 12.sp, color = DarkText)
                            Text("₹${String.format("%.2f", gst)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Shipping Charges:", fontSize = 12.sp, color = DarkText)
                            Text(if (shipping == 0.0) "FREE" else "₹${String.format("%.2f", shipping)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (shipping == 0.0) Color(0xFF2E7D32) else DarkText)
                        }
                        Divider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Payable:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LightForestGreen)
                            Text("₹${String.format("%.2f", total)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = LightForestGreen)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("checkout_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                    ) {
                        Text("Proceed to Checkout", color = PremiumDarkGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- Cart Item representation ---
@Composable
fun CartItemRow(item: CartItem, viewModel: MainViewModel) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBackgroundLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(LightForestGreen)
            ) {
                Image(
                    painter = painterResource(
                        id = if (item.imageDrawableName == "img_hero_banner") R.drawable.img_hero_banner else R.drawable.img_app_icon
                    ),
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = LightForestGreen)
                Text(text = "${item.weight} | ₹${item.price}", fontSize = 11.sp, color = Color.Gray)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { viewModel.updateCartQuantity(item, item.quantity - 1) },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Decrement")
                }
                Text(text = item.quantity.toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                IconButton(
                    onClick = { viewModel.updateCartQuantity(item, item.quantity + 1) },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increment")
                }
            }
        }
    }
}

// ==========================================
// OVERLAY: CHECKOUT FORM
// ==========================================
@Composable
fun CheckoutDialog(
    viewModel: MainViewModel,
    custName: String,
    custPhone: String,
    custEmail: String,
    custAddress: String,
    selectedPaymentMethod: String,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onPaymentMethodChange: (String) -> Unit,
    onClose: () -> Unit,
    onSubmit: () -> Unit
) {
    val total by viewModel.cartTotal.collectAsState()

    Dialog(onDismissRequest = onClose) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CreamWhite),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(8.dp),
            border = BorderStroke(1.dp, GoldAccent)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Checkout Shipping", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = LightForestGreen, fontFamily = FontFamily.Serif)
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = LightForestGreen)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Input fields
                OutlinedTextField(
                    value = custName,
                    onValueChange = onNameChange,
                    label = { Text("Customer Full Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("name_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LightForestGreen)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = custPhone,
                    onValueChange = onPhoneChange,
                    label = { Text("Contact Phone Number") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_input"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LightForestGreen)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = custEmail,
                    onValueChange = onEmailChange,
                    label = { Text("Email Address") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("email_input"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LightForestGreen)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = custAddress,
                    onValueChange = onAddressChange,
                    label = { Text("Bhopal / National Delivery Address") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("address_input"),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LightForestGreen)
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text("Select Secure Payment Mode:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LightForestGreen)
                Spacer(modifier = Modifier.height(6.dp))

                val methods = listOf("UPI", "Razorpay", "Credit/Debit Card", "COD")
                methods.forEach { m ->
                    val isSel = selectedPaymentMethod == m
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPaymentMethodChange(m) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSel,
                            onClick = { onPaymentMethodChange(m) },
                            colors = RadioButtonDefaults.colors(selectedColor = LightForestGreen)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = m, color = DarkText, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardBackgroundLight)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total Amount Due:", fontWeight = FontWeight.Bold, color = LightForestGreen)
                    Text("₹${String.format("%.2f", total)}", fontWeight = FontWeight.ExtraBold, color = LightForestGreen, fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (custName.isNotEmpty() && custPhone.isNotEmpty() && custEmail.isNotEmpty() && custAddress.isNotEmpty()) {
                            onSubmit()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_checkout_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text("Pay Now", color = PremiumDarkGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// OVERLAY: PAYMENT GATEWAY MOCKUP
// ==========================================
@Composable
fun PaymentGatewayDialog(
    totalAmount: Double,
    method: String,
    onSuccess: () -> Unit,
    onFailure: () -> Unit
) {
    var upiPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onFailure) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkBackground),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            border = BorderStroke(1.5.dp, GoldAccent)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Star, contentDescription = "Security", tint = GoldAccent, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Asli Zaiqa SECURE PAY",
                    color = GoldAccent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "Symmetric 256-bit encryption active",
                    color = Color.LightGray,
                    fontSize = 10.sp
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text("Paying to Asli Zaiqa Foods", color = Color.White, fontSize = 12.sp)
                Text("₹${String.format("%.2f", totalAmount)}", color = GoldAccent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

                Spacer(modifier = Modifier.height(16.dp))
                if (method == "COD") {
                    Text("Cash on Delivery chosen. No instant pin verification needed.", color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onSuccess,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Confirm COD Order", color = PremiumDarkGreen)
                    }
                } else {
                    Text("Enter secure Payment Pin / Passcode:", color = Color.White, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = upiPin,
                        onValueChange = { upiPin = it },
                        placeholder = { Text("Enter secret passcode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 1,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldAccent,
                            unfocusedBorderColor = Color.LightGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    if (pinError) {
                        Text("Invalid credentials entered.", color = AccentRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onFailure, modifier = Modifier.weight(1f)) {
                            Text("Cancel", color = GoldAccent)
                        }
                        Button(
                            onClick = {
                                if (upiPin.length >= 4) {
                                    onSuccess()
                                } else {
                                    pinError = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Authenticate", color = PremiumDarkGreen)
                        }
                    }
                }
            }
        }
    }
}

// --- Helper for quick toasts in dynamic mockup ---
object ToastHelper {
    fun show(context: android.content.Context, message: String) {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun rememberSpeechRecognizer(
    onResult: (String) -> Unit,
    onPartialResult: (String) -> Unit = {},
    onError: (String) -> Unit = {},
    onListeningStateChanged: (Boolean) -> Unit = {}
): SpeechRecognizerState {
    val context = LocalContext.current
    val recognizerState = remember { SpeechRecognizerState(context, onResult, onPartialResult, onError, onListeningStateChanged) }

    DisposableEffect(Unit) {
        onDispose {
            recognizerState.destroy()
        }
    }
    return recognizerState
}

class SpeechRecognizerState(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onListeningStateChanged: (Boolean) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    var isListening by mutableStateOf(false)
        private set

    fun startListening() {
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                        onListeningStateChanged(true)
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        isListening = false
                        onListeningStateChanged(false)
                    }
                    override fun onError(error: Int) {
                        isListening = false
                        onListeningStateChanged(false)
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                            SpeechRecognizer.ERROR_CLIENT -> "Client side error."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions."
                            SpeechRecognizer.ERROR_NETWORK -> "Network error."
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout."
                            SpeechRecognizer.ERROR_NO_MATCH -> "No recognition match found."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy."
                            SpeechRecognizer.ERROR_SERVER -> "Server error."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected."
                            else -> "Speech recognition error code $error."
                        }
                        onError(message)
                    }
                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            onResult(matches[0])
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            onPartialResult(matches[0])
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN") // Support Indian English
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        isListening = false
        onListeningStateChanged(false)
    }

    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}
