package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProduceCatalog
import com.example.data.model.ProduceCategory
import com.example.data.model.MealComboIngredient
import com.example.data.model.MealComboPack
import com.example.data.model.ProduceItem
import com.example.data.repository.CartLineItem
import com.example.util.MarathiFormatters
import kotlinx.coroutines.delay

private fun comboIngredientUnit(names: List<String>, savedUnit: String): String {
    val identity = names.joinToString(" ").let(::normalizeComboIngredientName)
    // Bulb onion is always sold by weight; spring onion (कांदापात) is sold by bunch.
    return when {
        listOf("कांदापात", "springonion", "springonions").any { normalizeComboIngredientName(it) in identity } -> "bunch"
        listOf("कांदा", "onion", "onions", "प्याज", "kanda").any { normalizeComboIngredientName(it) in identity } -> "g"
        else -> savedUnit
    }
}

private fun normalizeComboIngredientName(value: String): String = java.text.Normalizer
    .normalize(value.trim().lowercase(), java.text.Normalizer.Form.NFKC)
    .filterNot { it.code == 8204 || it.code == 8205 || it == '़' }
    .replace(Regex("[\\s\\-_.]+"), "")

private fun comboIngredientAliases(value: String): Set<String> {
    val key = normalizeComboIngredientName(value)
    val groups = listOf(
        setOf("onion", "kanda", "कांदा", "प्याज", "onions"),
        setOf("potato", "batata", "बटाटा", "बटाटे", "आलू", "potatoes"),
        setOf("tomato", "टोमॅटो", "टमाटर"),
        setOf("greenpeas", "peas", "मटार", "मटर", "वाटाणा"),
        setOf("cabbage", "कोबी", "कोभी", "पत्तागोभी", "bandhgobhi", "patta gobhi"),
        setOf("cauliflower", "फुलकोबी", "फूलगोभी", "फ्लॉवर", "फॉल्वर", "flower"),
        setOf("spinach", "पालक", "palak"),
        setOf("coriander", "धनिया", "कोथिंबीर", "कोथिम्बीर", "हराधनिया", "kothimbir"),
        setOf("matki", "mothbeans", "मटकी", "मटकी उसळ"),
        setOf("greenchilli", "हरीमिर्च", "हिरवीमिरची", "हिरवी मिर्च"),
        setOf("ginger", "आले", "अदरक", "आद्राक"),
        setOf("garlic", "लसूण", "लसून", "लहसुन"),
        setOf("lemon", "लिंबू", "नींबू"),
        setOf("carrot", "गाजर"),
        setOf("brinjal", "eggplant", "वांगी", "बैंगन"),
        setOf("bhatta baigan", "bhatta baingan", "भाटा वांगी", "भट्टा बैंगन"),
        setOf("amla", "indian gooseberry", "आवळा", "आवला", "अलावा"),
        setOf("drumstick", "शेवगा", "सहजन"),
        setOf("bottlegourd", "दुधीभोपळा", "लौकी"),
        setOf("beans", "frenchbeans", "greenbeans", "बीन्स"),
        setOf("ivy gourd", "tindora", "tondli", "तोंडली", "तोंडवळी"),
        setOf("cluster beans", "guar", "वालशेंगा", "वालेशेगा"),
        setOf("bell pepper", "capsicum", "शिमला मिर्च", "शिमला मिरची", "ढोबळी मिरची"),
        setOf("bitter gourd", "karela", "कारली"),
        setOf("okra", "bhindi", "भेंडी", "भेड़ी"),
        setOf("beetroot", "beet", "बीट", "बिट"),
        setOf("curry leaves", "कढीपत्ता", "कड़ीपत्ता"),
        setOf("cucumber", "kakdi", "काकडी", "काकड़ी"),
        setOf("ridge gourd", "turai", "दोडके", "दोडका"),
        setOf("sponge gourd", "gilke", "घोसाळे", "गिलके"),
        setOf("radish", "mooli", "मुळा"),
        setOf("fenugreek leaves", "methi", "मेथी"),
        setOf("dill", "shepu", "शेपू"),
        setOf("amaranth greens", "राजगिरा", "माठ"),
        setOf("tandulja", "तांदुळजा"),
        // डांगर is exact-name-only until its local produce identity is confirmed.
        setOf("spring onion", "कांदापात"),
    )
    val group = groups.firstOrNull { aliases -> aliases.any { normalizeComboIngredientName(it) == key } }
    return setOf(key) + group.orEmpty().map(::normalizeComboIngredientName)
}

private class ComboCatalogIndex(private val products: List<ProduceItem>) {
    private val byId = products.associateBy { it.id }
    private val productAliases: List<Set<String>> = products.map { product ->
        // Match only the product's identity fields. Search keywords are broad
        // (e.g. "onion" can be a keyword for spring onion) and must never map
        // कांदापात to the bulb-onion catalog photo.
        listOf(product.id, product.marathiName, product.hindiName, product.englishName)
            .filter { it.isNotBlank() }
            .flatMap { it.split(",", ";", "/", "|") }
            .flatMap(::comboIngredientAliases)
            .toSet()
    }
    private val firstProductForAlias: Map<String, Int> = buildMap {
        productAliases.forEachIndexed { index, aliases ->
            aliases.forEach { alias -> if (!containsKey(alias)) put(alias, index) }
        }
    }

    fun find(savedProductId: String = "", names: List<String> = emptyList()): ProduceItem? {
        val keys = names.filter { it.isNotBlank() }
            .flatMap { it.split(",", ";", "/", "|") }
            .flatMap(::comboIngredientAliases)
            .toSet()
        // Ingredient names take priority over stored IDs: older Admin records may
        // contain an incorrect productId, while the localized name is authoritative.
        val index = keys.mapNotNull(firstProductForAlias::get).minOrNull()
        if (index != null) return products.getOrNull(index)
        return if (keys.isEmpty()) byId[savedProductId] else null
    }
}

private fun findComboCatalogProduct(
    products: List<ProduceItem>,
    savedProductId: String,
    names: List<String>
): ProduceItem? {
    val keys = names.filter { it.isNotBlank() }
        .flatMap { it.split(",", ";", "/", "|") }
        .flatMap(::comboIngredientAliases)
        .toSet()
    val nameMatch = products.firstOrNull { product ->
        listOf(product.id, product.marathiName, product.hindiName, product.englishName)
            .filter { it.isNotBlank() }
            .flatMap { it.split(",", ";", "/", "|") }
            .flatMap(::comboIngredientAliases)
            .any { it in keys }
    }
    if (nameMatch != null) return nameMatch
    return if (keys.isEmpty()) products.firstOrNull { it.id == savedProductId } else null
}

private fun comboDishFallbackImageUrl(comboId: String): String = when (
    comboId.lowercase().removePrefix("starter_").replace('_', '-').removePrefix("prebuilt-")
) {
    "pav-bhaji" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/5/58/Pav-_bhaaji.JPG/330px-Pav-_bhaaji.JPG"
    "misal-pav" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/0/05/Misal_Pav_Thali.jpg/330px-Misal_Pav_Thali.jpg"
    "sambar-mix" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/3/38/Indian_Sambar.jpg/330px-Indian_Sambar.jpg"
    "mix-veg" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e4/Mixed_Vegetable_Curry.JPG/330px-Mixed_Vegetable_Curry.JPG"
    "usal-combo" -> "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/2e/Matki_sprout_usal_chapati_ambehalad_pickel_taak_salad.jpg/330px-Matki_sprout_usal_chapati_ambehalad_pickel_taak_salad.jpg"
    "veg-pulao-combo" -> "https://thumb.wikimedia.org/wikipedia/commons/thumb/7/75/Vegetable_Pulao.jpg/330px-Vegetable_Pulao.jpg"
    "kanda-poha" -> "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d0/Kande_pohe.jpg/330px-Kande_pohe.jpg"
    "aloo-paratha" -> "https://thumb.wikimedia.org/wikipedia/commons/thumb/e/ea/Aloo_Paratha.jpg/500px-Aloo_Paratha.jpg"
    "veg-fried-rice" -> "https://upload.wikimedia.org/wikipedia/commons/f/f9/Veg_Fried_Rice_2026.jpg"
    else -> ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BazaarHomeScreen(
    produceItems: List<ProduceItem>,
    selectedCategory: ProduceCategory,
    searchQuery: String,
    cartItems: List<CartLineItem>,
    selectedDetailItem: ProduceItem?,
    onSelectCategory: (ProduceCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddToCart: (String, Int) -> Unit,
    onAddComboToCart: (MealComboPack) -> Unit,
    onDecreaseQty: (String) -> Unit,
    onOpenDetail: (ProduceItem?) -> Unit,
    onGoToCart: () -> Unit,
    onAskRecipeInChat: (ProduceItem) -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenVoiceSearch: () -> Unit,
    onOpenPhotoSearch: () -> Unit,
    onOpenOffers: () -> Unit,
    onOpenNewArrivals: () -> Unit,
    onOpenLanguageSettings: () -> Unit,
    onOpenOrders: () -> Unit,
    onShareApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveCatalogItems by ProduceCatalog.itemsFlow.collectAsState()
    val liveAdminCombos = remember { mutableStateOf<List<MealComboPack>>(emptyList()) }
    // Keep the Firestore subscription stable while always parsing with the latest catalog.
    val currentCatalogInputs by rememberUpdatedState(produceItems to liveCatalogItems)
    DisposableEffect(Unit) {
        val registration = FirebaseFirestore.getInstance().collection("mealCombos")
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    val (currentProduceItems, currentLiveCatalogItems) = currentCatalogInputs
                    val products = (currentProduceItems + currentLiveCatalogItems).groupBy { it.id }.values
                        .map { matches -> matches.maxByOrNull { it.stockQuantity } ?: matches.first() }
                    val catalogIndex = ComboCatalogIndex(products)
                    val parsed = snapshot.documents.mapNotNull docLoop@ { doc ->
                        val raw = doc.get("ingredients") as? List<*> ?: return@docLoop null
                        val ingredients = raw.mapNotNull ingredientLoop@ { value ->
                            val fields = value as? Map<*, *> ?: return@ingredientLoop null
                            val savedProductId = fields["productId"]?.toString().orEmpty()
                            val names = listOf(fields["nameMr"], fields["nameHi"], fields["nameEn"])
                                .mapNotNull { it?.toString()?.takeIf { value -> value.isNotBlank() } }
                            val product = catalogIndex.find(savedProductId, names)
                            val productId = product?.id.orEmpty()
                            val quantity = (fields["quantityGrams"] as? Number)?.toInt()?.takeIf { it > 0 } ?: return@ingredientLoop null
                            // Keep the Admin combo visible even when an ingredient is not yet
                            // mapped to the live catalog. Its uploaded combo photo and recipe
                            // must not disappear just because one productId is unresolved.
                            MealComboIngredient(
                                productId = productId,
                                nameMr = fields["nameMr"]?.toString()?.takeIf { it.isNotBlank() } ?: product?.marathiName.orEmpty(),
                                nameHi = fields["nameHi"]?.toString()?.takeIf { it.isNotBlank() } ?: product?.hindiName.orEmpty(),
                                nameEn = fields["nameEn"]?.toString()?.takeIf { it.isNotBlank() } ?: product?.englishName.orEmpty(),
                                quantityGrams = quantity,
                                unit = comboIngredientUnit(names, fields["unit"]?.toString() ?: "g")
                            )
                        }
                        if (raw.isEmpty() || ingredients.isEmpty()) return@docLoop null
                        MealComboPack(
                            id = doc.id,
                            nameMr = doc.getString("nameMr").orEmpty(),
                            nameHi = doc.getString("nameHi").orEmpty(),
                            nameEn = doc.getString("nameEn").orEmpty(),
                            priceRupees = 0.0,
                            ingredients = ingredients,
                            imageUrl = doc.getString("imageUrl").orEmpty(),
                            servings = 500
                        )
                    }
                    liveAdminCombos.value = parsed
                }
            }
        onDispose { registration.remove() }
    }
    val qtyMap = remember(cartItems) {
        cartItems.groupBy { it.produce.id }.mapValues { (_, lines) -> lines.sumOf { it.quantity } }
    }
    val totalCartQty = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val totalCartAmount = remember(cartItems) { cartItems.sumOf { it.lineTotalRupees } }
    var weightDialogItem by remember { mutableStateOf<ProduceItem?>(null) }
    var showProductRequest by remember { mutableStateOf(false) }
    var requestedProductName by remember { mutableStateOf("") }
    var requestedProductQuantity by remember { mutableStateOf("") }
    var requestedProductNote by remember { mutableStateOf("") }
    var productRequestSending by remember { mutableStateOf(false) }
    var productRequestMessage by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val favoritePrefs = remember { context.getSharedPreferences("annapurna_favorites", android.content.Context.MODE_PRIVATE) }
    val favoriteIds = remember { mutableStateListOf<String>().apply {
        addAll(favoritePrefs.getStringSet("ids", emptySet()) ?: emptySet())
    } }
    fun toggleFavorite(id: String) {
        if (id in favoriteIds) favoriteIds.remove(id) else favoriteIds.add(id)
        favoritePrefs.edit().putStringSet("ids", favoriteIds.toSet()).apply()
    }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var showMealCombos by remember { mutableStateOf(false) }
    LaunchedEffect(selectedCategory) {
        if (selectedCategory == ProduceCategory.COMBO_PACKS) showMealCombos = true
    }
    val visibleItems = remember(produceItems, favoriteIds.toList(), showFavoritesOnly) {
        if (showFavoritesOnly) produceItems.filter { it.id in favoriteIds } else produceItems
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = if (totalCartQty > 0) 104.dp else 28.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("produce_grid")
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                StoreBrandHeader()
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SearchAndFilterBar(
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    onSearchQueryChange = onSearchQueryChange,
                    onSelectCategory = onSelectCategory
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                CustomerOffersStrip(onOfferClick = onOpenOffers) {
                    HeroMarketBanner(onShopNow = { onSelectCategory(ProduceCategory.VEGETABLE) })
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                CategoryFilterRow(
                    selectedCategory = selectedCategory,
                    onSelectCategory = onSelectCategory,
                    onRequestProduct = { showProductRequest = true },
                    onOpenOffers = onOpenOffers
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (selectedCategory == ProduceCategory.ALL) stringResource(R.string.bazaar_today_title) else when (selectedCategory) {
                                ProduceCategory.ALL -> stringResource(R.string.cat_all)
                                ProduceCategory.VEGETABLE -> stringResource(R.string.cat_vegetables)
                                ProduceCategory.FRUIT -> stringResource(R.string.cat_fruits)
                                ProduceCategory.LEAFY_GREENS -> customerText("पालेभाज्या", "हरी पत्तेदार", "Leafy Greens")
                                ProduceCategory.ORGANIC -> customerText("सेंद्रिय उत्पादने", "ऑर्गेनिक उत्पाद", "Organic Products")
                                ProduceCategory.DAILY_NEEDS -> customerText("दैनंदिन गरजा", "दैनिक ज़रूरतें", "Daily Needs")
                                ProduceCategory.COMBO_PACKS -> customerText("कॉम्बो पॅक्स", "कॉम्बो पैक", "Combo Packs")
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.bazaar_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = customerNumber(visibleItems.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (visibleItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyProduceState(onResetFilter = {
                        onSearchQueryChange("")
                        onSelectCategory(ProduceCategory.ALL)
                    })
                }
            } else {
                items(
                    items = visibleItems,
                    key = { it.id }
                ) { item ->
                    ProduceGridCard(
                        item = item,
                        quantityInCart = qtyMap[item.id] ?: 0,
                        onCardClick = { if (!item.isOutOfStock) onOpenDetail(item) },
                        isFavorite = item.id in favoriteIds,
                        onToggleFavorite = { toggleFavorite(item.id) },
                        onAdd = { weightDialogItem = item },
                        onDecrease = { onDecreaseQty(item.id) }
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                AnnapurnaAiHomeCard(onClick = onOpenAssistant)
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                CustomerFeatureShortcuts(
                    onOffers = onOpenOffers,
                    onNewArrivals = onOpenNewArrivals,
                    onLanguage = onOpenLanguageSettings,
                    onVoiceSearch = onOpenVoiceSearch,
                    onPhotoSearch = onOpenPhotoSearch,
                    onRefer = onShareApp,
                    onWishlist = { showFavoritesOnly = !showFavoritesOnly },
                    onNotifications = onOpenOrders,
                    wishlistSelected = showFavoritesOnly
                )
            }
        }
        
        AnimatedVisibility(
            visible = totalCartQty > 0,
            enter = slideInVertically(animationSpec = spring()) { it } + fadeIn(),
            exit = slideOutVertically(animationSpec = spring()) { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            FloatingCartBanner(
                totalItems = totalCartQty,
                totalRupees = totalCartAmount,
                onGoToCart = onGoToCart
            )
        }
    }

    if (showMealCombos) {
        MealComboDialog(
            produceItems = produceItems,
            adminCombos = liveAdminCombos.value,
            onDismiss = { showMealCombos = false },
            onAddCombo = { combo ->
                onAddComboToCart(combo)
                showMealCombos = false
            },
            onAddIngredient = { ingredient ->
                val product = (produceItems + liveCatalogItems).filter { it.id == ingredient.productId }
                    .maxByOrNull { it.stockQuantity }
                if (product != null && product.stockQuantity > 0.0) {
                    if (ingredient.unit == "g") {
                        onAddToCart(product.id, ingredient.quantityGrams)
                    } else {
                        // Use the same 1-unit cart key as the regular product card so
                        // combo-added Nos/Judi merge into the existing product line.
                        repeat(ingredient.quantityGrams.coerceAtLeast(1)) {
                            onAddToCart(product.id, 1000)
                        }
                    }
                }
            }
        )
    }

    val productRequestFailureText = customerText(
        "विनंती पाठवता आली नाही. कृपया पुन्हा प्रयत्न करा.",
        "अनुरोध नहीं भेजा जा सका। कृपया फिर कोशिश करें।",
        "Could not send request. Please try again."
    )
    if (showProductRequest) {
        AlertDialog(
            onDismissRequest = { if (!productRequestSending) showProductRequest = false },
            title = { Text(customerText("नवीन वस्तू मागवा", "नई चीज़ मँगवाएँ", "Request a new item")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = requestedProductName,
                        onValueChange = { requestedProductName = it },
                        label = { Text(customerText("वस्तूचे नाव", "वस्तु का नाम", "Item name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = requestedProductQuantity,
                        onValueChange = { requestedProductQuantity = it },
                        label = { Text(customerText("प्रमाण (उदा. २ किलो)", "मात्रा (जैसे २ किलो)", "Quantity (e.g. 2 kg)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = requestedProductNote,
                        onValueChange = { requestedProductNote = it },
                        label = { Text(customerText("अधिक माहिती (ऐच्छिक)", "अधिक जानकारी (वैकल्पिक)", "Extra details (optional)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    productRequestMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                }
            },
            confirmButton = {
                Button(
                    enabled = requestedProductName.isNotBlank() && !productRequestSending,
                    onClick = {
                        productRequestSending = true
                        val request = hashMapOf<String, Any>(
                            "productName" to requestedProductName.trim(),
                            "quantity" to requestedProductQuantity.trim(),
                            "note" to requestedProductNote.trim(),
                            "status" to "pending",
                            "source" to "customer_app",
                            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                            "createdAtMillis" to System.currentTimeMillis()
                        )
                        FirebaseFirestore.getInstance().collection("productRequests").add(request)
                            .addOnSuccessListener {
                                productRequestSending = false
                                showProductRequest = false
                                requestedProductName = ""
                                requestedProductQuantity = ""
                                requestedProductNote = ""
                                productRequestMessage = null
                            }
                            .addOnFailureListener { error ->
                                productRequestSending = false
                                productRequestMessage = productRequestFailureText
                            }
                    }
                ) { Text(if (productRequestSending) customerText("पाठवत आहे…", "भेज रहे हैं…", "Sending…") else customerText("विनंती पाठवा", "अनुरोध भेजें", "Send request")) }
            },
            dismissButton = {
                TextButton(onClick = { showProductRequest = false }) { Text(customerText("रद्द करा", "रद्द करें", "Cancel")) }
            }
        )
    }

    if (weightDialogItem != null) {
        WeightSelectionDialog(
            item = weightDialogItem!!,
            onDismiss = { weightDialogItem = null },
            onConfirm = { grams ->
                onAddToCart(weightDialogItem!!.id, grams)
                weightDialogItem = null
            }
        )
    }

    if (selectedDetailItem != null) {
        Dialog(
            onDismissRequest = { onOpenDetail(null) },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(customerText("उत्पादनाची माहिती", "उत्पाद की जानकारी", "Product details"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onOpenDetail(null) }) { Icon(Icons.Default.Clear, contentDescription = customerText("बंद करा", "बंद करें", "Close")) }
                    }
                    ProduceDetailSheetContent(
                        item = selectedDetailItem,
                        isFavorite = selectedDetailItem.id in favoriteIds,
                        onToggleFavorite = { toggleFavorite(selectedDetailItem.id) },
                        onAdd = { weightDialogItem = selectedDetailItem }
                    )
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(customerText("इतर उत्पादने", "अन्य उत्पाद", "Other products"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(produceItems.filter { it.id != selectedDetailItem.id }.take(12), key = { it.id }) { other ->
                                Card(
                                    modifier = Modifier.width(142.dp).clickable { onOpenDetail(other) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ProducePhoto(
                                            item = other,
                                            modifier = Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(12.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(other.displayName(), fontWeight = customerFontWeight(FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("₹${MarathiFormatters.formatRupees(other.priceRupees)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnapurnaAiHomeCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color(0xFFEAF6EC),
        contentColor = Color(0xFF145C2C),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD5EAD8)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = Color(0xFFD4EED9),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Annapurna AI",
                        tint = Color(0xFF14743A),
                        modifier = Modifier.size(27.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Annapurna AI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF145C2C)
                )
                Text(
                    text = customerText(
                        "भाजी-फळांची माहिती, पाककृती आणि शोधासाठी AI ला विचारा",
                        "सब्ज़ियों-फलों की जानकारी, रेसिपी और खोज के लिए AI से पूछें",
                        "Ask AI about produce, recipes and finding products"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF416B4D),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color(0xFF14743A)
            )
        }
    }
}

@Composable
private fun CustomerFeatureShortcuts(
    onOffers: () -> Unit,
    onNewArrivals: () -> Unit,
    onLanguage: () -> Unit,
    onVoiceSearch: () -> Unit,
    onPhotoSearch: () -> Unit,
    onRefer: () -> Unit,
    onWishlist: () -> Unit,
    onNotifications: () -> Unit,
    wishlistSelected: Boolean
) {
    val tiles = listOf(
        Triple("🎁", customerText("थेट ऑफर्स", "लाइव ऑफ़र", "Live Offers"), onOffers),
        Triple("🆕", customerText("नवीन आगमन", "नए उत्पाद", "New Arrivals"), onNewArrivals),
        Triple("🌐", customerText("भाषा", "भाषा", "Language"), onLanguage),
        Triple("🎙️", customerText("आवाज शोध", "आवाज़ से खोजें", "Voice Search"), onVoiceSearch),
        Triple("📷", customerText("फोटोने शोधा", "फोटो से खोजें", "Search by Photo"), onPhotoSearch),
        Triple("👥", customerText("मित्रांना सांगा", "दोस्तों को बताएँ", "Refer & Earn"), onRefer),
        Triple("❤️", customerText("आवडती यादी", "पसंदीदा सूची", "Wishlist"), onWishlist),
        Triple("🔔", customerText("ऑर्डर सूचना", "ऑर्डर सूचनाएँ", "Notifications"), onNotifications)
    )
    Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            customerText("तुमच्यासाठी खास सुविधा", "आपके लिए खास सुविधाएँ", "Quick features"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            userScrollEnabled = false,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.height(176.dp)
        ) {
            items(tiles.size) { index ->
                val tile = tiles[index]
                Surface(
                    onClick = tile.third,
                    color = if (index == 6 && wishlistSelected) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF1F8F2),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 7.dp)
                    ) {
                        Text(tile.first, style = MaterialTheme.typography.titleLarge)
                        Text(
                            tile.second,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = customerFontWeight(FontWeight.SemiBold),
                            maxLines = 2,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun customerNumber(value: Int): String {
    val language = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
    return if (language == "en") value.toString() else MarathiFormatters.toMarathiNumber(value)
}

@Composable
private fun StoreBrandHeader() {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = Color(0xFFE8F5E9),
                    modifier = Modifier.size(56.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_launcher_logo),
                        contentDescription = stringResource(R.string.brand_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF12652F)
                    )
                    Text(
                        text = stringResource(R.string.brand_tagline),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF52745B)
                    )
                }
            }
            Surface(
                color = Color(0xFFE8F5E9),
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = null,
                        tint = Color(0xFF16843B),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.brand_fresh_daily),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF12652F),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Surface(
            color = Color(0xFFF0F8EF),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color(0xFF16843B),
                    modifier = Modifier.size(21.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        customerText("डिलिव्हरी कुठे हवी आहे?", "डिलीवरी कहाँ चाहिए?", "Delivering to"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF52745B)
                    )
                    Text(
                        customerText("तुमचा पत्ता ऑर्डर करताना भरा", "ऑर्डर करते समय अपना पता भरें", "Add your address at checkout"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = customerFontWeight(FontWeight.SemiBold),
                        color = Color(0xFF174B29)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color(0xFF16843B),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroMarketBanner(onShopNow: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_market_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_banner),
                contentDescription = stringResource(R.string.store_title_marathi),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.18f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Eco,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.hero_badge_fresh),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Column {
                    Text(
                        text = stringResource(R.string.hero_headline),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.hero_subtext),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(9.dp))
                    Button(
                        onClick = onShopNow,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF12652F)
                        ),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            customerText("आत्ताच खरेदी करा", "अभी खरीदें", "Shop Now"),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchAndFilterBar(
    searchQuery: String,
    selectedCategory: ProduceCategory,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ProduceCategory) -> Unit
) {
    val catalogItems = remember { ProduceCatalog.items }
    val allCount = catalogItems.size
    val vegCount = remember(catalogItems) { catalogItems.count { it.category == ProduceCategory.VEGETABLE } }
    val fruitCount = remember(catalogItems) { catalogItems.count { it.category == ProduceCategory.FRUIT } }
    var suggestionQuery by remember { mutableStateOf(searchQuery) }
    LaunchedEffect(searchQuery) {
        delay(180)
        suggestionQuery = searchQuery
    }
    val suggestions = remember(suggestionQuery, catalogItems) {
        val query = suggestionQuery.trim()
        if (query.isBlank()) emptyList()
        else catalogItems.filter { item ->
            item.displayName().contains(query, ignoreCase = true) ||
                item.englishKeywords.contains(query, ignoreCase = true) ||
                item.englishName.contains(query, ignoreCase = true) ||
                item.hindiName.contains(query, ignoreCase = true)
        }.take(5)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.search_clear_desc)
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFFFFFFF),
                unfocusedContainerColor = Color(0xFFFFFFFF),
                focusedBorderColor = Color(0xFF16843B),
                unfocusedBorderColor = Color(0xFFDCEBDD),
                cursorColor = Color(0xFF16843B),
                focusedLeadingIconColor = Color(0xFF16843B),
                unfocusedLeadingIconColor = Color(0xFF66836C)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .testTag("search_produce_input")
        )

        // Blinkit-style live suggestions appear while the customer types.
        if (suggestions.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = customerText("तुम्ही हे शोधत आहात", "आप यह खोज रहे हैं", "You are searching for"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                    suggestions.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSearchQueryChange(item.displayName()) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = item.displayName(),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }


    }
}


@Composable
private fun CategoryFilterRow(
    selectedCategory: ProduceCategory,
    onSelectCategory: (ProduceCategory) -> Unit,
    onRequestProduct: () -> Unit,
    onOpenOffers: () -> Unit
) {
    data class HomeCategory(
        val emoji: String,
        val mr: String,
        val hi: String,
        val en: String,
        val category: ProduceCategory?,
        val request: Boolean = false,
        val offers: Boolean = false
    )
    val categories = listOf(
        HomeCategory("🥬", "भाज्या", "सब्ज़ियाँ", "Vegetables", ProduceCategory.VEGETABLE),
        HomeCategory("🍎", "फळे", "फल", "Fruits", ProduceCategory.FRUIT),
        HomeCategory("🌿", "पालेभाज्या", "हरी पत्तेदार", "Leafy Greens", ProduceCategory.LEAFY_GREENS),
        HomeCategory("🎁", "ऑफर्स", "ऑफर", "Offers", null, offers = true),
        HomeCategory("🌱", "सेंद्रिय", "ऑर्गेनिक", "Organic", ProduceCategory.ORGANIC),
        HomeCategory("🧺", "दैनंदिन गरजा", "रोज़मर्रा", "Daily Needs", ProduceCategory.DAILY_NEEDS),
        HomeCategory("📦", "कॉम्बो पॅक", "कॉम्बो पैक", "Combo Packs", ProduceCategory.COMBO_PACKS),
        HomeCategory("＋", "अधिक", "और", "More", null, request = true)
    )
    val language = androidx.compose.ui.platform.LocalContext.current.resources.configuration.locales[0].language
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            customerText("कॅटेगरी निवडा", "श्रेणी चुनें", "Shop by category"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            userScrollEnabled = false,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.height(174.dp)
        ) {
            items(categories.size) { index ->
                val item = categories[index]
                val label = when (language) {
                    "hi" -> item.hi
                    "en" -> item.en
                    else -> item.mr
                }
                val selected = item.category != null && selectedCategory == item.category &&
                    (item.category != ProduceCategory.ALL)
                Surface(
                    onClick = {
                        when {
                            item.request -> onRequestProduct()
                            item.offers -> onOpenOffers()
                            else -> item.category?.let(onSelectCategory)
                        }
                    },
                    color = if (selected) Color(0xFFE1F2E4) else Color(0xFFF3F8F2),
                    shape = RoundedCornerShape(15.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) Color(0xFF16843B) else Color(0xFFE1ECE1)
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp)
                    ) {
                        Text(item.emoji, style = MaterialTheme.typography.titleLarge)
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = customerFontWeight(FontWeight.SemiBold),
                            maxLines = 2,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = Color(0xFF315C3A)
                        )
                    }
                }
            }
        }
    }
}

private fun fallbackIngredientFor(item: ProduceItem): MealComboIngredient = MealComboIngredient(
    productId = item.id,
    nameMr = item.marathiName,
    nameHi = item.hindiName,
    nameEn = item.englishName.ifBlank { item.englishKeywords }
)

@Composable
fun ProducePhoto(
    item: ProduceItem,
    modifier: Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f
) {
    val ingredient = fallbackIngredientFor(item)
    val localFallbackRes = item.imageRes.takeIf { it != 0 } ?: comboIngredientFallbackImage(ingredient)
    val remoteFallbackUrl = comboIngredientFallbackImageUrl(ingredient)
    val imageModel = item.imageUrl?.takeIf { it.isNotBlank() } ?: remoteFallbackUrl
    Box(modifier.background(Color(0xFFEAF4E9))) {
        if (!imageModel.isNullOrBlank()) {
            AsyncImage(
                model = imageModel,
                contentDescription = item.displayName(),
                contentScale = contentScale,
                placeholder = localFallbackRes.takeIf { it != 0 }?.let { painterResource(it) },
                error = localFallbackRes.takeIf { it != 0 }?.let { painterResource(it) },
                modifier = Modifier.fillMaxSize().alpha(alpha)
            )
        } else if (localFallbackRes != 0) {
            Image(
                painter = painterResource(localFallbackRes),
                contentDescription = item.displayName(),
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize().alpha(alpha)
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("🥬", style = MaterialTheme.typography.headlineLarge)
            }
        }
    }
}

@Composable
private fun ProduceGridCard(
    item: ProduceItem,
    quantityInCart: Int,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onCardClick: () -> Unit,
    onAdd: () -> Unit,
    onDecrease: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE6EEE6)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("produce_card_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                ProducePhoto(
                    item = item,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = if (item.isOutOfStock) 0.32f else 1f
                )
                if (item.isOutOfStock) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = customerText("संपला आहे", "माल खत्म", "Out of Stock"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) customerText("आवडीतून काढा", "पसंदीदा से हटाएँ", "Remove from favorites") else customerText("आवडीत जोडा", "पसंदीदा में जोड़ें", "Add to favorites"),
                            tint = if (isFavorite) Color(0xFFE53935) else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(bottomEnd = 12.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = item.displayBadge(),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text(
                    text = item.displayName(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = customerFontWeight(FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.displayUnit(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "₹${MarathiFormatters.formatRupees(item.priceRupees)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (item.isPieceBased) customerText("/ नग किंवा जुडी", "/ नग या गट्ठा", "/ piece or bunch") else customerText("/ किलो", "/ किलो", "/ kg"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (item.isOutOfStock) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = customerText("साठा संपला आहे", "स्टॉक खत्म है", "Out of Stock"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (quantityInCart == 0) {
                    Button(
                        onClick = onAdd,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("add_to_cart_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.btn_add_to_cart),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp)
                        ) {
                            FilledIconButton(
                                onClick = onDecrease,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("qty_minus_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = stringResource(R.string.cd_decrease_qty)
                                )
                            }

                            Text(
                                text = customerNumber(quantityInCart),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )

                            FilledIconButton(
                                onClick = onAdd,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("qty_plus_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.cd_increase_qty)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingCartBanner(
    totalItems: Int,
    totalRupees: Double,
    onGoToCart: () -> Unit
) {
    Surface(
        onClick = onGoToCart,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = MaterialTheme.shapes.medium,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("floating_cart_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(
                        R.string.cart_items_summary_format,
                        customerNumber(totalItems),
                        MarathiFormatters.formatRupees(totalRupees)
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.floating_cart_cta),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyProduceState(onResetFilter: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Eco,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.empty_search_title),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.empty_search_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onResetFilter,
                modifier = Modifier.height(48.dp)
            ) {
                Text(text = stringResource(R.string.cat_all))
            }
        }
    }
}

@Composable
private fun ProduceDetailSheetContent(
    item: ProduceItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onAdd: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        ProducePhoto(
            item = item,
            modifier = Modifier.fillMaxWidth().height(220.dp).clip(MaterialTheme.shapes.large),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName(),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = item.displayUnit(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "₹${MarathiFormatters.formatRupees(item.priceRupees)}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (item.isPieceBased) stringResource(R.string.unit_per_piece_bundle) else stringResource(R.string.unit_per_kg),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = item.displayDescription(),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(18.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onAdd,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_add_to_cart))
            }
            OutlinedButton(
                onClick = onToggleFavorite,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isFavorite) Color(0xFFE53935) else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isFavorite) customerText("आवडत्या यादीत", "पसंदीदा में", "Wishlisted") else customerText("आवडतीत जोडा", "पसंदीदा में जोड़ें", "Add Favourite"))
            }
        }
    }
}


@Composable
private fun CustomerOffersStrip(onOfferClick: () -> Unit, onNoOffers: @Composable () -> Unit) {
    val offers = remember { mutableStateListOf<Map<String, Any>>() }
    DisposableEffect(Unit) {
        val registration = FirebaseFirestore.getInstance()
            .collection("customerOffers")
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    offers.clear()
                    offers.addAll(
                        snapshot.documents.mapNotNull { document ->
                            document.data?.let { data -> mapOf("offerId" to document.id) + data }
                        }.sortedByDescending { offer ->
                            (offer["createdAt"] as? com.google.firebase.Timestamp)?.toDate()?.time ?: 0L
                        }
                    )
                }
            }
        onDispose { registration.remove() }
    }

    val offerIds = offers.map { it["offerId"]?.toString().orEmpty() }
    var currentOfferIndex by remember { mutableStateOf(0) }
    LaunchedEffect(offerIds) {
        currentOfferIndex = 0
        if (offerIds.isNotEmpty()) {
            while (true) {
                kotlinx.coroutines.delay(4000)
                if (offers.isNotEmpty()) {
                    currentOfferIndex = (currentOfferIndex + 1) % offers.size
                }
            }
        }
    }

    if (offers.isEmpty()) {
        onNoOffers()
    } else {
        val offer = offers[currentOfferIndex.coerceIn(0, offers.lastIndex)]
        val imageUrl = offer["imageUrl"]?.toString().orEmpty()
        val offerLanguage = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]?.language ?: "mr"
        val offerTitle = when (offerLanguage) {
            "hi" -> offer["titleHi"]?.toString().orEmpty().ifBlank { offer["title"]?.toString().orEmpty() }
            "en" -> offer["titleEn"]?.toString().orEmpty().ifBlank { offer["title"]?.toString().orEmpty() }
            else -> offer["titleMr"]?.toString().orEmpty().ifBlank { offer["title"]?.toString().orEmpty() }
        }
        val offerDescription = when (offerLanguage) {
            "hi" -> offer["descriptionHi"]?.toString().orEmpty().ifBlank { offer["description"]?.toString().orEmpty() }
            "en" -> offer["descriptionEn"]?.toString().orEmpty().ifBlank { offer["description"]?.toString().orEmpty() }
            else -> offer["descriptionMr"]?.toString().orEmpty().ifBlank { offer["description"]?.toString().orEmpty() }
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(170.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onOfferClick)
                .background(Brush.linearGradient(colors = listOf(Color(0xFF238B45), Color(0xFF075B2A))))
        ) {
            // Show the exact active offer image uploaded from Admin. If no image
            // was uploaded, use the approved grocery hero artwork as the fallback.
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = offerTitle.ifBlank {
                        customerText("ताज्या भाज्या आणि फळे", "ताज़ी सब्ज़ियाँ और फल", "Fresh vegetables and fruits")
                    },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = customerText("ताज्या भाज्या आणि फळे", "ताज़ी सब्ज़ियाँ और फल", "Fresh vegetables and fruits"),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Color.Transparent, Color(0x99000000), Color(0xE6000000)))))
            Column(Modifier.align(Alignment.BottomStart).padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(color = Color(0xFFFFD54F), shape = RoundedCornerShape(50)) {
                    Text(customerText("आजची खास ऑफर", "आज का खास ऑफ़र", "Today’s special offer"), color = Color(0xFF3E2723), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
                Text(offerTitle, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(offerDescription, color = Color.White.copy(alpha = 0.94f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
@Composable
private fun customerText(mr: String, hi: String, en: String): String {
    val language = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]?.language ?: "mr"
    return when (language) { "hi" -> hi; "en" -> en; else -> mr }
}

@Composable
private fun customerFontWeight(defaultWeight: FontWeight): FontWeight {
    val language = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]?.language ?: "mr"
    return if (language == "en") FontWeight.Bold else defaultWeight
}

private data class MealCombo(val titleMr: String, val titleHi: String, val titleEn: String, val emoji: String, val ingredients: List<Pair<List<String>, Int>>)
private val annapurnaMealCombos = listOf(
    MealCombo("पावभाजी", "पाव भाजी", "Pav Bhaji", "🍲", listOf(listOf("बटाटा", "potato", "आलू") to 100, listOf("टोमॅटो", "tomato", "टमाटर") to 40, listOf("कांदा", "onion", "प्याज") to 30, listOf("फुलकोबी", "cauliflower", "फूलगोभी") to 30, listOf("कोबी", "cabbage", "पत्ता गोभी", "patta gobhi", "bandh gobhi", "band gobhi") to 20, listOf("मटार", "मटर", "matar", "peas", "green peas") to 20, listOf("ढोबळी मिरची", "capsicum", "bell pepper", "शिमला मिर्च", "shimla mirch", "simla mirch") to 20, listOf("आले", "ginger", "अदरक") to 3, listOf("लसूण", "garlic", "लहसुन") to 3, listOf("कोथिंबीर", "coriander", "धनिया") to 5, listOf("लिंबू", "lemon", "नींबू") to 15)),
    MealCombo("मिसळ पाव", "मिसल पाव", "Misal Pav", "🌶️", listOf(listOf("मटकी", "moth beans", "matki") to 60, listOf("कांदा", "onion", "प्याज") to 30, listOf("टोमॅटो", "tomato", "टमाटर") to 40, listOf("कोथिंबीर", "coriander", "धनिया") to 5, listOf("लिंबू", "lemon", "नींबू") to 20, listOf("आले", "ginger", "अदरक") to 5, listOf("हिरवी मिरची", "green chilli", "green chili", "हरी मिर्च", "hari mirch", "green pepper") to 3)),
    MealCombo("सांबार मिक्स", "सांभर मिक्स", "Sambar Mix", "🥘", listOf(listOf("शेवगा", "drumstick", "सहजन") to 30, listOf("दुधी भोपळा", "bottle gourd", "लौकी") to 30, listOf("गाजर", "carrot") to 25, listOf("वांगी", "brinjal", "बैंगन") to 25, listOf("टोमॅटो", "tomato", "टमाटर") to 30, listOf("कांदा", "onion", "प्याज") to 20, listOf("कोथिंबीर", "coriander", "धनिया") to 5)),
    MealCombo("मिक्स व्हेज", "मिक्स वेज", "Mix Veg", "🥦", listOf(listOf("फुलकोबी", "cauliflower", "फूलगोभी") to 35, listOf("गाजर", "carrot") to 30, listOf("मटार", "मटर", "matar", "peas", "green peas") to 25, listOf("बटाटा", "potato", "आलू") to 40, listOf("ढोबळी मिरची", "capsicum", "bell pepper", "शिमला मिर्च", "shimla mirch", "simla mirch") to 20, listOf("बीन्स", "beans", "फली", "फ्रेंच बीन्स", "french beans", "green beans") to 25)),
    MealCombo("उसळ कॉम्बो", "उसळ कॉम्बो", "Usal Combo", "🫘", listOf(listOf("मटकी", "moth beans", "matki") to 60, listOf("कांदा", "onion", "प्याज") to 30, listOf("टोमॅटो", "tomato", "टमाटर") to 40, listOf("कोथिंबीर", "coriander", "धनिया") to 5, listOf("हिरवी मिरची", "green chilli", "green chili", "हरी मिर्च", "hari mirch", "green pepper") to 3, listOf("लिंबू", "lemon", "नींबू") to 20)),
    MealCombo("व्हेज पुलाव कॉम्बो", "वेज पुलाव कॉम्बो", "Veg Pulao Combo", "🍚", listOf(listOf("गाजर", "carrot") to 25, listOf("मटार", "मटर", "matar", "peas", "green peas") to 25, listOf("बीन्स", "beans", "फली", "फ्रेंच बीन्स", "french beans", "green beans") to 25, listOf("कांदा", "onion", "प्याज") to 25, listOf("बटाटा", "potato", "आलू") to 35, listOf("कोथिंबीर", "coriander", "धनिया") to 5)),
    MealCombo("कांदे पोहे", "कांदा पोहा", "Kanda Poha", "🍋", listOf(listOf("कांदा", "onion", "प्याज") to 35, listOf("बटाटा", "potato", "आलू") to 40, listOf("हिरवी मिरची", "green chilli", "green chili", "हरी मिर्च", "hari mirch", "green pepper") to 3, listOf("लिंबू", "lemon", "नींबू") to 15, listOf("कोथिंबीर", "coriander", "धनिया") to 5)),
    MealCombo("आलू पराठा", "आलू पराठा", "Aloo Paratha", "🥔", listOf(listOf("बटाटा", "potato", "आलू") to 120, listOf("हिरवी मिरची", "green chilli", "green chili", "हरी मिर्च", "hari mirch", "green pepper") to 3, listOf("कोथिंबीर", "coriander", "धनिया") to 5, listOf("आले", "ginger", "अदरक") to 3)),
    MealCombo("व्हेज फ्राईड राईस", "वेज फ्राइड राइस", "Veg Fried Rice", "🍚", listOf(listOf("गाजर", "carrot") to 25, listOf("बीन्स", "beans", "फली", "फ्रेंच बीन्स", "french beans", "green beans") to 25, listOf("कोबी", "cabbage", "पत्ता गोभी", "patta gobhi", "bandh gobhi", "band gobhi") to 25, listOf("ढोबळी मिरची", "capsicum", "bell pepper", "शिमला मिर्च", "shimla mirch", "simla mirch") to 20, listOf("कांदा", "onion", "प्याज") to 25, listOf("हिरवी मिरची", "green chilli", "green chili", "हरी मिर्च", "hari mirch", "green pepper") to 3))
)

@Composable private fun MealComboEntry(onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color(0xFFEAF6EC), contentColor = Color(0xFF145C2C), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD5EAD8)), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("🍲", style = MaterialTheme.typography.headlineMedium)
            Column(Modifier.weight(1f)) {
                Text(customerText("रेसिपीनुसार भाजी कॉम्बो", "रेसिपी के अनुसार सब्ज़ी कॉम्बो", "Recipe Vegetable Combos"), fontWeight = FontWeight.Bold)
                Text(customerText("पावभाजी • मिसळ • सांबार आणि आणखी", "पावभाजी • मिसल • सांभर और भी", "Pav Bhaji • Misal • Sambar & more"), style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}


private fun comboIngredientFallbackImageUrl(ingredient: MealComboIngredient): String? {
    val ingredientNames = listOf(ingredient.nameMr, ingredient.nameHi, ingredient.nameEn)
        .filter { it.isNotBlank() }
    val ingredientAliases = ingredientNames.flatMap(::comboIngredientAliases).toSet()
    fun matches(vararg candidates: String): Boolean = candidates.any { candidate ->
        comboIngredientAliases(candidate).any { it in ingredientAliases }
    }
    // Exact, verified Wikimedia thumbnail URLs for ingredients without bundled local photos.
    return when {
        matches("matki", "moth beans", "मटकी") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/2f/Matki.JPG/330px-Matki.JPG"
        matches("cabbage", "कोबी", "पत्ता गोभी", "bandh gobhi", "patta gobhi") ->
            "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b9/Cabbage_vegetables.jpg/330px-Cabbage_vegetables.jpg"
        matches("peas", "मटार", "मटर") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/6/62/Green_Peas.jpg/330px-Green_Peas.jpg"
        matches("capsicum", "bell pepper", "ढोबळी मिरची", "शिमला मिर्च") ->
            "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b8/Green_capsicum.jpg/330px-Green_capsicum.jpg"
        matches("ginger", "आले", "अदरक") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/7/7f/Ginger_Root_%28Zingiber_officinale%29.jpg/250px-Ginger_Root_%28Zingiber_officinale%29.jpg"
        matches("garlic", "लसूण", "लहसुन") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/9/9a/Garlic_bulbs_and_cloves.jpg/330px-Garlic_bulbs_and_cloves.jpg"
        matches("coriander", "कोथिंबीर", "धनिया") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/c/c2/Coriander_Leaves.jpg/330px-Coriander_Leaves.jpg"
        matches("lemon", "लिंबू", "नींबू") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/c/cf/Lemon_fruit.jpg/330px-Lemon_fruit.jpg"
        matches("green chilli", "green chili", "हिरवी मिरची", "हरी मिर्च") ->
            "https://upload.wikimedia.org/wikipedia/commons/8/84/Green_chilli.jpg"
        matches("drumstick", "शेवगा", "सहजन") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/2a/Drumsticks_or_Moringa.jpg/330px-Drumsticks_or_Moringa.jpg"
        matches("bottle gourd", "दुधी भोपळा", "लौकी") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/6/6e/Bottle_gourd_Vegetable.jpg/330px-Bottle_gourd_Vegetable.jpg"
        matches("cucumber", "काकडी", "खीरा") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/1/1b/Cucumber_fruit.jpg/330px-Cucumber_fruit.jpg"
        matches("ridge gourd", "दोडका", "तुरई") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/e/ef/Ridge_Gourd.jpg/330px-Ridge_Gourd.jpg"
        matches("bitter gourd", "कारले", "करेला") ->
            "https://upload.wikimedia.org/wikipedia/commons/thumb/9/9b/%E0%A4%95%E0%A4%BE%E0%A4%B0%E0%A4%B2%E0%A5%80_Bitter_gourd.jpg/330px-%E0%A4%95%E0%A4%BE%E0%A4%B0%E0%A4%B2%E0%A5%80_Bitter_gourd.jpg"
        matches("fenugreek", "methi", "मेथी") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/4/49/Methi_leaves.jpg/330px-Methi_leaves.jpg"
        matches("pumpkin", "भोपळा", "कद्दू") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/0/0f/Pumpkin_vegetable.jpg/330px-Pumpkin_vegetable.jpg"
        matches("grapes", "द्राक्षे", "अंगूर") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/b/b2/Grapes_fruit.jpg/330px-Grapes_fruit.jpg"
        matches("orange", "संत्रे", "संतरा") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/e/e9/Oranges_%28fruits%29.jpg/330px-Oranges_%28fruits%29.jpg"
        matches("guava", "पेरू", "अमरूद") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/b/b8/Guava_Fruit.jpg/500px-Guava_Fruit.jpg"
        matches("papaya", "पपई", "पपीता") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/4/45/Fresh_papaya_fruit.jpg/500px-Fresh_papaya_fruit.jpg"
        matches("watermelon", "कलिंगड", "तरबूज") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d8/Watermelon_fruit_image.jpg/330px-Watermelon_fruit_image.jpg"
        matches("french beans", "green beans", "beans", "फ्रेंच बीन्स", "बीन्स", "फली") ->
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/1/15/Green_beans_in_a_pile.JPG/330px-Green_beans_in_a_pile.JPG"
        else -> null
    }
}

private fun comboIngredientFallbackImage(ingredient: MealComboIngredient): Int {
    val ingredientNames = listOf(ingredient.nameMr, ingredient.nameHi, ingredient.nameEn)
        .filter { it.isNotBlank() }
    val ingredientAliases = ingredientNames.flatMap(::comboIngredientAliases).toSet()
    fun matches(vararg candidates: String): Boolean = candidates.any { candidate ->
        comboIngredientAliases(candidate).any { it in ingredientAliases }
    }
    return when {
        matches("potato", "बटाटा", "आलू") -> R.drawable.img_prod_potato
        matches("tomato", "टोमॅटो", "टमाटर") -> R.drawable.img_prod_tomato
        // Exact aliases keep कांदा (onion) separate from कांदापात (spring onion).
        matches("onion", "kanda", "कांदा", "प्याज") -> R.drawable.img_prod_onion
        matches("carrot", "गाजर") -> R.drawable.img_prod_carrot
        matches("cauliflower", "फुलकोबी", "फूलगोभी") -> R.drawable.img_prod_cauliflower
        matches("brinjal", "eggplant", "वांगी", "बैंगन") -> R.drawable.img_prod_brinjal
        matches("spinach", "पालक") -> R.drawable.img_prod_spinach
        matches("okra", "भेंडी", "भिंडी") -> R.drawable.img_prod_okra
        matches("apple", "सफरचंद", "सेब") -> R.drawable.img_prod_apple
        matches("banana", "केळी", "केला") -> R.drawable.img_prod_banana
        matches("mango", "आंबा", "आम") -> R.drawable.img_prod_mango
        matches("pomegranate", "डाळिंब", "अनार") -> R.drawable.img_prod_pomegranate
        // No unrelated local image exists for spring onion; let the UI show unavailable
        // instead of incorrectly displaying the bulb onion photo.
        else -> 0
    }
}
@Composable
private fun MealComboDialog(
    produceItems: List<ProduceItem>,
    adminCombos: List<MealComboPack>,
    onDismiss: () -> Unit,
    onAddCombo: (MealComboPack) -> Unit,
    onAddIngredient: (MealComboIngredient) -> Unit
) {
    var selectedId by remember { mutableStateOf<String?>(null) }
    var comboAmountText by remember { mutableStateOf("500") }
    var customWeightSelected by remember { mutableStateOf(false) }
    val comboAmountGrams = comboAmountText.toIntOrNull()?.takeIf { if (customWeightSelected) it in 1..10000 else it in setOf(250, 500, 1000) } ?: 0
    val language = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]?.language ?: "mr"
    val liveCatalogItems by ProduceCatalog.itemsFlow.collectAsState()
    val catalog = remember(produceItems, liveCatalogItems) {
        (produceItems + liveCatalogItems).groupBy { it.id }.values
            .map { matches -> matches.maxByOrNull { it.stockQuantity } ?: matches.first() }
    }
    val catalogIndex = remember(catalog) { ComboCatalogIndex(catalog) }
    fun normalized(value: String): String = java.text.Normalizer
        .normalize(value.trim().lowercase(), java.text.Normalizer.Form.NFKC)
        .filterNot { it.code == 8204 || it.code == 8205 || it == '़' }
        .replace(Regex("[\\s\\-_.]+"), "")
    fun findProduct(names: List<String>): ProduceItem? = catalogIndex.find(names = names)
    fun comboQuantity(product: ProduceItem?, isMainIngredient: Boolean): Pair<Int, String> {
        val bunchUnit = product?.unitMarathi.orEmpty().let { it.contains("जुडी") || it.contains("जोडी") || it.contains("गड्डी") || it.contains("bunch", true) }
        val count = when (comboAmountGrams) { 250 -> 1; 500 -> 2; 1000 -> 4; 2000 -> 6; else -> if (comboAmountGrams > 0) kotlin.math.ceil(comboAmountGrams / 250.0).toInt() else 0 }
        val bunchCount = if (comboAmountGrams > 1000) kotlin.math.ceil(comboAmountGrams / 1000.0).toInt() else 1
        return when {
            bunchUnit -> bunchCount to "bunch"
            product?.isPieceBased == true -> count to "nos"
            else -> (if (isMainIngredient) comboAmountGrams else comboAmountGrams / 2) to "g"
        }
    }
    fun ingredientPrice(product: ProduceItem?, ingredient: MealComboIngredient): Double {
        if (product == null) return 0.0
        return when (ingredient.unit) {
            "nos", "bunch" -> product.priceRupees * ingredient.quantityGrams
            else -> product.priceRupees * ingredient.quantityGrams / 1000.0
        }
    }
    fun quantityLabel(ingredient: MealComboIngredient): String = when (ingredient.unit) {
        "nos" -> "${ingredient.quantityGrams} ${when (language) { "hi" -> "नग"; "en" -> "Nos"; else -> "नग" }}"
        "bunch" -> "${ingredient.quantityGrams} ${when (language) { "hi" -> "गुच्छा"; "en" -> "bunch"; else -> "जुडी" }}"
        else -> if (ingredient.quantityGrams >= 1000 && ingredient.quantityGrams % 1000 == 0) "${ingredient.quantityGrams / 1000} kg" else "${ingredient.quantityGrams} g"
    }
    val combos = remember(catalog, comboAmountGrams, adminCombos) {
        if (adminCombos.isNotEmpty()) {
            adminCombos.mapNotNull { base ->
                val ingredients = base.ingredients.mapIndexed { index, original ->
                    val product = catalogIndex.find(
                        original.productId.takeUnless { it.startsWith("missing-") }.orEmpty(),
                        listOf(original.nameMr, original.nameHi, original.nameEn)
                    )
                    val quantity = when (original.unit) {
                        "nos" -> when (comboAmountGrams) { 250 -> 1; 500 -> 2; 1000 -> 4; 2000 -> 6; else -> if (comboAmountGrams > 0) kotlin.math.ceil(original.quantityGrams * comboAmountGrams / 500.0).toInt() else 0 }
                        "bunch" -> if (comboAmountGrams > 1000) kotlin.math.ceil(comboAmountGrams / 1000.0).toInt() else if (comboAmountGrams > 0) 1 else 0
                        // The first Admin recipe ingredient is the main vegetable.
                        // It follows the selected combo weight; every other weight-based
                        // vegetable is always half of that amount (250/125, 500/250, etc.).
                        else -> if (index == 0) comboAmountGrams else comboAmountGrams / 2
                    }
                    original.copy(quantityGrams = quantity)
                }
                if (comboAmountGrams == 0) return@mapNotNull null
                val resolvedIngredients = ingredients.map { ingredient ->
                    val product = catalogIndex.find(
                        ingredient.productId.takeUnless { it.startsWith("missing-") }.orEmpty(),
                        listOf(ingredient.nameMr, ingredient.nameHi, ingredient.nameEn)
                    )
                    if (product == null) ingredient else ingredient.copy(productId = product.id)
                }
                val price = resolvedIngredients.sumOf { ingredient ->
                    val product = catalog.firstOrNull { it.id == ingredient.productId }
                    ingredientPrice(product, ingredient)
                }
                base.copy(priceRupees = kotlin.math.ceil(price), ingredients = resolvedIngredients, servings = comboAmountGrams)
            }
        } else {
            annapurnaMealCombos.mapNotNull { recipe ->
            val ingredients = recipe.ingredients.mapIndexed { index, (names, _) ->
                val product = findProduct(names)
                val (quantity, unit) = comboQuantity(product, index == 0)
                MealComboIngredient(
                    productId = product?.id ?: "missing-${normalized(names.firstOrNull().orEmpty())}",
                    nameMr = product?.marathiName ?: names.firstOrNull().orEmpty(),
                    nameHi = product?.hindiName?.ifBlank { null } ?: names.getOrNull(2).orEmpty().ifBlank { names.firstOrNull().orEmpty() },
                    nameEn = product?.englishName?.ifBlank { null } ?: names.getOrNull(1).orEmpty().ifBlank { names.firstOrNull().orEmpty() },
                    quantityGrams = quantity,
                    unit = unit
                )
            }
            // Keep every recipe visible even when some ingredients are not yet mapped
            // in the live catalog. Missing ingredients remain clearly marked in the
            // detail view and disable ordering until Admin maps the products.
            val price = ingredients.sumOf { ingredient ->
                val product = catalog.firstOrNull { it.id == ingredient.productId }
                ingredientPrice(product, ingredient)
            }
            val slug = recipe.titleEn.lowercase().replace(" ", "-")
            // Real dish photographs hosted on Wikimedia Commons. Each photo is
            // tied to its exact recipe; never reuse an unrelated product thumbnail.
            val dishPhotoUrl = when (slug) {
                "pav-bhaji" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/5/58/Pav-_bhaaji.JPG/330px-Pav-_bhaaji.JPG"
                "misal-pav" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/0/05/Misal_Pav_Thali.jpg/330px-Misal_Pav_Thali.jpg"
                "sambar-mix" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/3/38/Indian_Sambar.jpg/330px-Indian_Sambar.jpg"
                "mix-veg" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e4/Mixed_Vegetable_Curry.JPG/330px-Mixed_Vegetable_Curry.JPG"
                "usal-combo" -> "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/2e/Matki_sprout_usal_chapati_ambehalad_pickel_taak_salad.jpg/330px-Matki_sprout_usal_chapati_ambehalad_pickel_taak_salad.jpg"
                "veg-pulao-combo" -> "https://thumb.wikimedia.org/wikipedia/commons/thumb/7/75/Vegetable_Pulao.jpg/330px-Vegetable_Pulao.jpg"
                "kanda-poha" -> "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d0/Kande_pohe.jpg/330px-Kande_pohe.jpg"
                "aloo-paratha" -> "https://thumb.wikimedia.org/wikipedia/commons/thumb/e/ea/Aloo_Paratha.jpg/500px-Aloo_Paratha.jpg"
                "veg-fried-rice" -> "https://upload.wikimedia.org/wikipedia/commons/f/f9/Veg_Fried_Rice_2026.jpg"
                else -> ""
            }
            MealComboPack(
                id = "prebuilt-$slug",
                nameMr = recipe.titleMr,
                nameHi = recipe.titleHi,
                nameEn = recipe.titleEn,
                priceRupees = kotlin.math.ceil(price),
                ingredients = ingredients,
                servings = comboAmountGrams,
                imageUrl = dishPhotoUrl
            )
        }
        }
    }
    val combo = combos.firstOrNull { it.id == selectedId } ?: combos.firstOrNull()
    // Any positive Admin stock is available for this combo. Ingredient quantity
    // is the selected combo weight ratio, not a threshold for hiding the ingredient.
    val outOfStockIngredients = combo?.ingredients?.filter { ingredient ->
        val product = catalog.firstOrNull { it.id == ingredient.productId }
        product == null || product.stockQuantity <= 0.0
    }.orEmpty()
    val availableCartIngredients = combo?.ingredients?.filter { ingredient ->
        val product = catalog.firstOrNull { it.id == ingredient.productId }
        product != null && product.stockQuantity > 0.0
    }.orEmpty()
    val comboCatalogPrice = combo?.ingredients.orEmpty().sumOf { ingredient ->
        val product = catalog.firstOrNull { it.id == ingredient.productId }
        ingredientPrice(product, ingredient)
    }
    val availableCartPrice = availableCartIngredients.sumOf { ingredient ->
        val product = catalog.firstOrNull { it.id == ingredient.productId }
        ingredientPrice(product, ingredient)
    }
    val cartCombo = combo?.copy(
        ingredients = availableCartIngredients,
        priceRupees = kotlin.math.ceil(availableCartPrice)
    )
    val canAdd = combo != null && comboAmountGrams > 0 && availableCartIngredients.isNotEmpty() && availableCartPrice > 0.0
    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f), color = MaterialTheme.colorScheme.background, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(customerText("कॉम्बो पॅक्स", "कॉम्बो पैक", "Combo Packs"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(customerText("आधीपासून तयार रेसिपी कॉम्बो", "पहले से तैयार रेसिपी कॉम्बो", "Ready-made recipe combos"), style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Clear, contentDescription = customerText("बंद करा", "बंद करें", "Close")) }
                }
                Text(
                    customerText("तुमचा आवडता कॉम्बो निवडा", "अपना पसंदीदा कॉम्बो चुनें", "Choose your favourite combo"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(combos.size) { index ->
                        val item = combos[index]
                        val selected = item.id == combo?.id
                        Surface(
                            onClick = { selectedId = item.id },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) Color(0xFF23833B) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.width(124.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (item.imageUrl.isNotBlank() || comboDishFallbackImageUrl(item.id).isNotBlank()) {
                                    AsyncImage(
                                        model = item.imageUrl.takeIf { it.isNotBlank() } ?: comboDishFallbackImageUrl(item.id),
                                        contentDescription = item.displayName(language),
                                        error = null,
                                        placeholder = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(100.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().height(100.dp)
                                            .background(Color(0xFFEAF4E9)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            customerText("फोटो उपलब्ध नाही", "फोटो उपलब्ध नहीं", "Photo unavailable"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Text(
                                    item.displayName(language),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 3.dp),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    minLines = 2,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    item {
                    Text(combo?.displayName(language).orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (combo != null && (combo.imageUrl.isNotBlank() || comboDishFallbackImageUrl(combo.id).isNotBlank())) AsyncImage(
                        model = combo.imageUrl.takeIf { it.isNotBlank() } ?: comboDishFallbackImageUrl(combo.id), contentDescription = combo.displayName(language),
                         error = null,
                         placeholder = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(14.dp))
                    )
                    Text(customerText("कॉम्बोचे वजन निवडा", "कॉम्बो का वजन चुनें", "Choose combo weight"), fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("250 g" to "250", "500 g" to "500", "1 kg" to "1000").forEach { (label, grams) ->
                            FilterChip(selected = !customWeightSelected && comboAmountText == grams, onClick = { customWeightSelected = false; comboAmountText = grams }, label = { Text(label, style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.weight(1f))
                        }
                        FilterChip(selected = customWeightSelected, onClick = { customWeightSelected = true; comboAmountText = "" }, label = { Text(customerText("कस्टम", "कस्टम", "Custom"), style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = comboAmountText,
                        onValueChange = { value -> if (customWeightSelected) comboAmountText = value.filter { it.isDigit() }.take(5) },
                        label = { Text(if (customWeightSelected) customerText("स्वतःचे वजन (ग्रॅम)", "अपना वजन (ग्राम)", "Custom weight (grams)") else customerText("निवडलेले वजन (ग्रॅम)", "चुना हुआ वजन (ग्राम)", "Selected weight (grams)")) },
                        supportingText = { Text(if (comboAmountGrams > 0) customerText("$comboAmountGrams ग्रॅम कॉम्बोसाठी", "$comboAmountGrams ग्राम कॉम्बो", "For ${if (comboAmountGrams >= 1000) "${comboAmountGrams / 1000} kg" else "$comboAmountGrams g"} combo") else customerText("250 g, 500 g, 1 kg किंवा Custom वजन निवडा", "250 ग्राम, 500 ग्राम, 1 किलो या कस्टम वजन चुनें", "Choose 250 g, 500 g, 1 kg or enter custom grams")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(customerText("या कॉम्बोमध्ये मिळणाऱ्या भाज्या आणि प्रमाण", "इस कॉम्बो में शामिल सब्ज़ियाँ और मात्रा", "Vegetables and quantities included"), fontWeight = FontWeight.SemiBold)
                    }
                    items(items = combo?.ingredients.orEmpty()) { ingredient ->
                        val product = catalog.firstOrNull { it.id == ingredient.productId }
                        val insufficientStock = product == null || product.stockQuantity <= 0.0
                        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(ingredient.displayName(language), fontWeight = FontWeight.Medium)
                                Text(
                                    if (insufficientStock) "${quantityLabel(ingredient)} • " + customerText("संपला आहे", "माल खत्म", "OUT OF STOCK")
                                    else quantityLabel(ingredient),
                                    color = if (insufficientStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                // Always retain a visible ingredient image; blur it and overlay the stock status when unavailable.
                                val photoUnavailable = insufficientStock
                                // Never substitute an unrelated catalog thumbnail for a different ingredient.
                                // Use only a name-matched local photo when the Admin photo is unavailable.
                                val fallbackImageRes = comboIngredientFallbackImage(ingredient)
                                val fallbackImageUrl = comboIngredientFallbackImageUrl(ingredient)
                                Box(
                                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        product?.imageUrl?.isNotBlank() == true -> AsyncImage(
                                            model = product.imageUrl,
                                            contentDescription = ingredient.displayName(language),
                                            error = if (fallbackImageRes != 0) painterResource(fallbackImageRes) else null,
                                            placeholder = if (fallbackImageRes != 0) painterResource(fallbackImageRes) else null,
                                            modifier = Modifier.fillMaxSize().then(if (photoUnavailable) Modifier.blur(7.dp) else Modifier),
                                            contentScale = ContentScale.Crop
                                        )
                                        fallbackImageRes != 0 -> Image(
                                            painter = painterResource(fallbackImageRes),
                                            contentDescription = ingredient.displayName(language),
                                            modifier = Modifier.fillMaxSize().then(if (photoUnavailable) Modifier.blur(7.dp) else Modifier),
                                            contentScale = ContentScale.Crop
                                        )
                                        !fallbackImageUrl.isNullOrBlank() -> AsyncImage(
                                            model = fallbackImageUrl,
                                            contentDescription = ingredient.displayName(language),
                                            modifier = Modifier.fillMaxSize().then(if (photoUnavailable) Modifier.blur(7.dp) else Modifier),
                                            contentScale = ContentScale.Crop
                                        )
                                        else -> Box(
                                            modifier = Modifier.fillMaxSize().background(Color(0xFFEAF4E9)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                customerText("फोटो उपलब्ध नाही", "फोटो उपलब्ध नहीं", "Photo unavailable"),
                                                style = MaterialTheme.typography.labelSmall,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    if (photoUnavailable) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().background(Color(0x99000000)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                customerText("संपला आहे", "माल खत्म", "OUT OF STOCK"),
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                style = MaterialTheme.typography.labelSmall,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                Text(
                                    if (product == null) customerText("दर उपलब्ध नाही", "कीमत उपलब्ध नहीं", "Price unavailable")
                                    else "₹${kotlin.math.ceil(ingredientPrice(product, ingredient)).toInt()}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (product == null) MaterialTheme.colorScheme.error else Color(0xFF23833B)
                                )
                                OutlinedButton(
                                    onClick = { onAddIngredient(ingredient) },
                                    enabled = product != null && product.stockQuantity > 0.0,
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(customerText("कार्टमध्ये", "कार्ट में", "Add"), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    item {
                        Text("₹${kotlin.math.ceil(availableCartPrice).toInt()}", style = MaterialTheme.typography.headlineSmall, color = Color(0xFF23833B), fontWeight = FontWeight.Bold)
                    if (outOfStockIngredients.isNotEmpty()) {
                        Text(
                            customerText(
                                "ही उपलब्ध भाज्यांची किंमत आहे. संपलेल्या भाज्यांचे पैसे घेतले जाणार नाहीत.",
                                "यह उपलब्ध सब्ज़ियों की कीमत है। खत्म सब्ज़ियों के पैसे नहीं लिए जाएंगे।",
                                "This is the price of available vegetables only. Out-of-stock items are not charged."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(customerText("किंमत सध्याच्या भाजीपाल्याच्या दरानुसार मोजली आहे.", "कीमत मौजूदा सब्ज़ियों के दाम के अनुसार है।", "Price is calculated from current vegetable catalog rates."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (outOfStockIngredients.isNotEmpty()) {
                    Text(
                        customerText(
                            "संपलेली भाजी उपलब्ध घटकांच्या ऑर्डरमध्ये समाविष्ट होणार नाही; बाकी कॉम्बो ऑर्डर करता येईल.",
                            "जो सब्ज़ी खत्म है वह ऑर्डर में शामिल नहीं होगी; बाकी कॉम्बो ऑर्डर कर सकते हैं।",
                            "Out-of-stock ingredients are excluded; the available items in this combo can still be ordered."
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(
                    onClick = { cartCombo?.let(onAddCombo) },
                    enabled = canAdd,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("ADD ALL TO CART", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
