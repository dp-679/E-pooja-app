package com.example.data.remote

import androidx.core.text.HtmlCompat
import com.example.data.model.AppConfig
import com.example.data.model.AuthTokens
import com.example.data.model.CartLineItem
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.CheckoutResult
import com.example.data.model.CouponValidation
import com.example.data.model.CustomerAddress
import com.example.data.model.DevoteeProfile
import com.example.data.model.HomeBanner
import com.example.data.model.HomePayload
import com.example.data.model.MarketConfig
import com.example.data.model.OrderDetail
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderSummary
import com.example.data.model.PaginatedProducts
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductAttribute
import com.example.data.model.ProductDetail
import com.example.data.model.ProductItem
import com.example.data.model.ProductReview
import com.example.data.model.ProductVariation
import com.example.data.model.ReviewsSummary
import com.example.data.model.SearchResult
import com.example.data.model.ShipmentTracking
import com.example.data.model.ShippingMethod
import com.example.data.model.TrackingEvent
import org.json.JSONArray
import org.json.JSONObject

/**
 * Defensive, schema-tolerant JSON parser for the WordPress/WooCommerce EPJ v1 REST API.
 * Sanitizes HTML strings and validates all remote URLs to http(s) schemes only.
 */
object EpjJsonParser {

    private const val SITE_ORIGIN = "https://india.policyaihub.com"

    fun extractErrorMessage(rawBody: String?, fallback: String): String {
        if (rawBody.isNullOrBlank()) return fallback
        return runCatching {
            val obj = JSONObject(rawBody)
            obj.optString("message").takeIf { it.isNotBlank() }
                ?: obj.optString("error").takeIf { it.isNotBlank() }
                ?: obj.optJSONObject("data")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: fallback
        }.getOrDefault(fallback)
    }

    fun sanitizeHtml(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT)
                .toString()
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        }.getOrElse {
            raw.replace(Regex("<[^>]*>"), "").trim()
        }
    }

    fun sanitizeUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed.replaceFirst("http://", "https://", ignoreCase = true)
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "$SITE_ORIGIN$trimmed"
            else -> "" // Block javascript:, data:, file:, or malformed URLs
        }
    }

    private fun unwrapObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return JSONObject()
        val root = JSONObject(trimmed)
        val dataObj = root.optJSONObject("data")
        return if (dataObj != null && dataObj.length() > 0) dataObj else root
    }

    private fun unwrapArray(raw: String, vararg keys: String): JSONArray {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) return JSONArray(trimmed)
        if (!trimmed.startsWith("{")) return JSONArray()
        val root = JSONObject(trimmed)
        for (k in keys) {
            root.optJSONArray(k)?.let { return it }
        }
        val dataObj = root.optJSONObject("data")
        if (dataObj != null) {
            for (k in keys) {
                dataObj.optJSONArray(k)?.let { return it }
            }
        }
        root.optJSONArray("data")?.let { return it }
        return JSONArray()
    }

    private fun JSONObject.str(vararg keys: String, default: String = ""): String {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val v = opt(key)
                if (v is String && v.isNotBlank()) return v.trim()
                if (v is Number || v is Boolean) return v.toString()
            }
        }
        return default
    }

    private fun JSONObject.dbl(vararg keys: String, default: Double = 0.0): Double {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val v = opt(key)
                when (v) {
                    is Number -> return v.toDouble()
                    is String -> {
                        val cleaned = v.replace(Regex("[^0-9.-]"), "")
                        cleaned.toDoubleOrNull()?.let { return it }
                    }
                }
            }
        }
        return default
    }

    private fun JSONObject.intVal(vararg keys: String, default: Int = 0): Int {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val v = opt(key)
                when (v) {
                    is Number -> return v.toInt()
                    is String -> v.trim().toIntOrNull()?.let { return it }
                }
            }
        }
        return default
    }

    private fun JSONObject.boolVal(vararg keys: String, default: Boolean = false): Boolean {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val v = opt(key)
                when (v) {
                    is Boolean -> return v
                    is Number -> return v.toInt() != 0
                    is String -> {
                        val lower = v.trim().lowercase()
                        if (lower in listOf("true", "1", "yes", "instock", "in_stock", "enabled")) return true
                        if (lower in listOf("false", "0", "no", "outofstock", "out_of_stock", "disabled")) return false
                    }
                }
            }
        }
        return default
    }

    private fun extractImage(obj: JSONObject): String {
        val direct = obj.str("image_url", "thumbnail", "featured_image", "src", "url")
        if (direct.isNotBlank()) return sanitizeUrl(direct)

        val imgObj = obj.optJSONObject("image")
        if (imgObj != null) {
            val fromObj = imgObj.str("src", "url", "thumbnail", "full")
            if (fromObj.isNotBlank()) return sanitizeUrl(fromObj)
        } else {
            val imgStr = obj.optString("image")
            if (imgStr.isNotBlank() && imgStr != "false" && imgStr != "null") {
                return sanitizeUrl(imgStr)
            }
        }

        val images = obj.optJSONArray("images") ?: obj.optJSONArray("gallery")
        if (images != null && images.length() > 0) {
            val first = images.opt(0)
            if (first is String) return sanitizeUrl(first)
            if (first is JSONObject) return sanitizeUrl(first.str("src", "url", "thumbnail", "full"))
        }
        return ""
    }

    fun parseConfig(raw: String): AppConfig {
        val obj = runCatching { unwrapObject(raw) }.getOrDefault(JSONObject())
        val marketsArr = obj.optJSONArray("supported_markets")
            ?: obj.optJSONArray("markets")
            ?: JSONArray()

        val markets = mutableListOf<MarketConfig>()
        for (i in 0 until marketsArr.length()) {
            val item = marketsArr.opt(i)
            when (item) {
                is JSONObject -> {
                    val code = item.str("code", "id", "market", default = "IN").uppercase()
                    markets.add(
                        MarketConfig(
                            code = code,
                            name = item.str("name", "label", default = code),
                            currency = item.str("currency", default = if (code == "IN") "INR" else "USD"),
                            currencySymbol = item.str("currency_symbol", "symbol", default = currencySymbolFor(code))
                        )
                    )
                }
                is String -> {
                    val code = item.uppercase()
                    markets.add(MarketConfig(code, code, if (code == "IN") "INR" else "USD", currencySymbolFor(code)))
                }
            }
        }
        // Also support map-style markets: { "IN": { ... }, "US": { ... } }
        if (markets.isEmpty()) {
            val marketsMap = obj.optJSONObject("supported_markets") ?: obj.optJSONObject("markets")
            if (marketsMap != null) {
                val iter = marketsMap.keys()
                while (iter.hasNext()) {
                    val code = iter.next().uppercase()
                    val mObj = marketsMap.optJSONObject(code) ?: marketsMap.optJSONObject(code.lowercase())
                    markets.add(
                        MarketConfig(
                            code = code,
                            name = mObj?.str("name", "label", default = code) ?: code,
                            currency = mObj?.str("currency", default = if (code == "IN") "INR" else "USD") ?: "INR",
                            currencySymbol = mObj?.str("currency_symbol", "symbol", default = currencySymbolFor(code))
                                ?: currencySymbolFor(code)
                        )
                    )
                }
            }
        }

        val flags = mutableMapOf<String, Boolean>()
        val flagsObj = obj.optJSONObject("feature_flags") ?: obj.optJSONObject("features")
        if (flagsObj != null) {
            val iter = flagsObj.keys()
            while (iter.hasNext()) {
                val key = iter.next()
                flags[key] = flagsObj.optBoolean(key, false)
            }
        }

        val activeMarket = obj.str("active_market", "default_market", "market", default = "IN").uppercase()
        val symbol = obj.str("currency_symbol", "symbol", default = currencySymbolFor(activeMarket))
        return AppConfig(
            storeName = obj.str("store_name", "app_name", "site_name", default = "E-Pooja"),
            activeMarket = activeMarket,
            currency = obj.str("currency", default = if (activeMarket == "IN") "INR" else "USD"),
            currencySymbol = symbol,
            supportedMarkets = if (markets.isNotEmpty()) markets else AppConfig().supportedMarkets,
            featureFlags = flags
        )
    }

    fun parseHome(raw: String, currencySymbol: String): HomePayload {
        val obj = runCatching { unwrapObject(raw) }.getOrDefault(JSONObject())

        val bannersArr = obj.optJSONArray("banners")
            ?: obj.optJSONArray("hero_banners")
            ?: obj.optJSONArray("sliders")
            ?: JSONArray()
        val banners = mutableListOf<HomeBanner>()
        for (i in 0 until bannersArr.length()) {
            val b = bannersArr.optJSONObject(i) ?: continue
            banners.add(
                HomeBanner(
                    id = b.str("id", default = "banner_$i"),
                    title = sanitizeHtml(b.str("title", "heading", "name", default = "Sacred Offerings")),
                    subtitle = sanitizeHtml(b.str("subtitle", "description", "subheading")),
                    imageUrl = extractImage(b),
                    badge = b.str("badge", "tag", "label", default = "Featured"),
                    ctaLabel = b.str("cta_text", "button_text", "cta", default = "Explore"),
                    targetCategoryId = b.intVal("category_id", default = -1).takeIf { it > 0 },
                    targetProductId = b.intVal("product_id", default = -1).takeIf { it > 0 }
                )
            )
        }

        val categories = parseCategoriesArray(
            obj.optJSONArray("categories") ?: obj.optJSONArray("top_categories") ?: JSONArray()
        )
        val newArrivals = parseProductsArray(
            obj.optJSONArray("new_arrivals") ?: obj.optJSONArray("newArrivals") ?: JSONArray(),
            currencySymbol = currencySymbol,
            markNewArrival = true
        )
        val poojas = parseProductsArray(
            obj.optJSONArray("poojas")
                ?: obj.optJSONArray("pooja_services")
                ?: obj.optJSONArray("featured_poojas")
                ?: JSONArray(),
            currencySymbol = currencySymbol,
            markPooja = true
        )
        val featured = parseProductsArray(
            obj.optJSONArray("featured")
                ?: obj.optJSONArray("featured_products")
                ?: JSONArray(),
            currencySymbol = currencySymbol,
            markFeatured = true
        )
        val bestsellers = parseProductsArray(
            obj.optJSONArray("bestsellers")
                ?: obj.optJSONArray("best_sellers")
                ?: JSONArray(),
            currencySymbol = currencySymbol,
            markBestseller = true
        )

        return HomePayload(
            banners = banners,
            categories = categories,
            newArrivals = newArrivals,
            poojas = poojas,
            featured = featured,
            bestsellers = bestsellers
        )
    }

    fun parseCategories(raw: String): List<CategoryItem> {
        val arr = runCatching { unwrapArray(raw, "categories", "items", "terms") }.getOrDefault(JSONArray())
        return parseCategoriesArray(arr)
    }

    fun parseCategoryDetail(raw: String): CategoryItem? {
        val obj = runCatching { unwrapObject(raw) }.getOrNull() ?: return null
        val catObj = obj.optJSONObject("category") ?: obj
        val base = parseCategoryObj(catObj) ?: return null
        val subArr = obj.optJSONArray("subcategories")
            ?: obj.optJSONArray("children")
            ?: catObj.optJSONArray("subcategories")
            ?: catObj.optJSONArray("children")
            ?: JSONArray()
        val subs = parseCategoriesArray(subArr)
        return base.copy(subcategories = if (subs.isNotEmpty()) subs else base.subcategories)
    }

    private fun parseCategoriesArray(arr: JSONArray): List<CategoryItem> {
        val result = mutableListOf<CategoryItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseCategoryObj(obj)?.let { result.add(it) }
        }
        return result
    }

    private fun parseCategoryObj(obj: JSONObject): CategoryItem? {
        val id = obj.intVal("id", "term_id", default = 0)
        val name = sanitizeHtml(obj.str("name", "title", "label"))
        if (name.isBlank()) return null
        val subArr = obj.optJSONArray("subcategories") ?: obj.optJSONArray("children") ?: JSONArray()
        return CategoryItem(
            id = if (id > 0) id else name.hashCode(),
            name = name,
            slug = obj.str("slug", default = name.lowercase().replace(" ", "-")),
            description = sanitizeHtml(obj.str("description")),
            imageUrl = extractImage(obj),
            parentId = obj.intVal("parent", "parent_id", default = 0),
            count = obj.intVal("count", "product_count", default = 0),
            subcategories = parseCategoriesArray(subArr)
        )
    }

    fun parsePaginatedProducts(raw: String, currencySymbol: String): PaginatedProducts {
        val trimmed = raw.trim()
        val products = parseProductsList(raw, currencySymbol)
        if (!trimmed.startsWith("{")) {
            return PaginatedProducts(products, page = 1, totalPages = 1, totalItems = products.size)
        }
        val root = runCatching { JSONObject(trimmed) }.getOrDefault(JSONObject())
        val meta = root.optJSONObject("pagination")
            ?: root.optJSONObject("meta")
            ?: root.optJSONObject("data")?.optJSONObject("pagination")
            ?: root
        val page = meta.intVal("page", "current_page", default = 1)
        val totalPages = meta.intVal("total_pages", "pages", "last_page", default = 1).coerceAtLeast(1)
        val totalItems = meta.intVal("total", "total_items", default = products.size)
        return PaginatedProducts(products, page, totalPages, totalItems)
    }

    fun parseProductsList(
        raw: String,
        currencySymbol: String,
        markFeatured: Boolean = false,
        markNewArrival: Boolean = false,
        markBestseller: Boolean = false,
        markPooja: Boolean = false
    ): List<ProductItem> {
        val arr = runCatching { unwrapArray(raw, "products", "items", "results", "related") }
            .getOrDefault(JSONArray())
        return parseProductsArray(
            arr = arr,
            currencySymbol = currencySymbol,
            markFeatured = markFeatured,
            markNewArrival = markNewArrival,
            markBestseller = markBestseller,
            markPooja = markPooja
        )
    }

    private fun parseProductsArray(
        arr: JSONArray,
        currencySymbol: String,
        markFeatured: Boolean = false,
        markNewArrival: Boolean = false,
        markBestseller: Boolean = false,
        markPooja: Boolean = false
    ): List<ProductItem> {
        val list = mutableListOf<ProductItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseProductObj(
                obj = obj,
                currencySymbol = currencySymbol,
                markFeatured = markFeatured,
                markNewArrival = markNewArrival,
                markBestseller = markBestseller,
                markPooja = markPooja
            )?.let { list.add(it) }
        }
        return list
    }

    private fun parseProductObj(
        obj: JSONObject,
        currencySymbol: String,
        markFeatured: Boolean = false,
        markNewArrival: Boolean = false,
        markBestseller: Boolean = false,
        markPooja: Boolean = false
    ): ProductItem? {
        val id = obj.intVal("id", "product_id", default = 0)
        val name = sanitizeHtml(obj.str("name", "title"))
        if (id <= 0 && name.isBlank()) return null

        val pricingObj = obj.optJSONObject("pricing") ?: obj.optJSONObject("prices")
        val regularPrice = pricingObj?.dbl("regular_price", "mrp", "price")
            ?: obj.dbl("regular_price", "mrp", "price")
        val salePriceRaw = pricingObj?.dbl("sale_price", default = -1.0)
            ?: obj.dbl("sale_price", default = -1.0)
        val activePrice = pricingObj?.dbl("price", "sale_price", "regular_price")
            ?: obj.dbl("price", "sale_price", "regular_price")
        val resolvedPrice = if (activePrice > 0) activePrice else regularPrice
        val resolvedRegular = if (regularPrice > 0) regularPrice else resolvedPrice
        val salePrice = if (salePriceRaw > 0 && salePriceRaw < resolvedRegular) salePriceRaw else null
        val symbol = pricingObj?.str("currency_symbol", "symbol")
            ?.ifBlank { null }
            ?: obj.str("currency_symbol", "symbol", default = currencySymbol)

        val catsArr = obj.optJSONArray("categories")
        var catName = obj.str("category_name", "category")
        var catId = obj.intVal("category_id", default = 0)
        if (catsArr != null && catsArr.length() > 0) {
            val firstCat = catsArr.optJSONObject(0)
            if (firstCat != null) {
                if (catName.isBlank()) catName = sanitizeHtml(firstCat.str("name", "title"))
                if (catId == 0) catId = firstCat.intVal("id", "term_id", default = 0)
            } else if (catName.isBlank()) {
                catName = catsArr.optString(0)
            }
        }

        val stockStatus = obj.str("stock_status", default = "instock").lowercase()
        val inStock = if (obj.has("in_stock")) {
            obj.boolVal("in_stock", default = true)
        } else {
            stockStatus != "outofstock" && stockStatus != "out_of_stock"
        }

        return ProductItem(
            id = if (id > 0) id else name.hashCode(),
            name = name.ifBlank { "Sacred Offering #$id" },
            slug = obj.str("slug"),
            sku = obj.str("sku"),
            price = resolvedPrice,
            regularPrice = resolvedRegular,
            salePrice = salePrice,
            formattedPrice = obj.str("price_formatted", "formatted_price"),
            currencySymbol = symbol,
            imageUrl = extractImage(obj),
            shortDescription = sanitizeHtml(obj.str("short_description", "excerpt", "summary")),
            categoryName = catName,
            categoryId = catId,
            averageRating = obj.dbl("average_rating", "rating", default = 0.0),
            reviewCount = obj.intVal("rating_count", "review_count", "reviews_count", default = 0),
            inStock = inStock,
            isFeatured = markFeatured || obj.boolVal("featured", "is_featured", default = false),
            isNewArrival = markNewArrival || obj.boolVal("is_new", "is_new_arrival", default = false),
            isBestseller = markBestseller || obj.boolVal("is_bestseller", default = false),
            isPooja = markPooja || catName.contains("pooja", ignoreCase = true) || catName.contains("puja", ignoreCase = true)
        )
    }

    fun parseProductDetail(raw: String, currencySymbol: String): ProductDetail? {
        val root = runCatching { unwrapObject(raw) }.getOrNull() ?: return null
        val obj = root.optJSONObject("product") ?: root
        val product = parseProductObj(obj, currencySymbol) ?: return null

        val gallery = mutableListOf<String>()
        val imgArr = obj.optJSONArray("images") ?: obj.optJSONArray("gallery") ?: JSONArray()
        for (i in 0 until imgArr.length()) {
            val el = imgArr.opt(i)
            val url = when (el) {
                is String -> sanitizeUrl(el)
                is JSONObject -> sanitizeUrl(el.str("src", "url", "full", "thumbnail"))
                else -> ""
            }
            if (url.isNotBlank() && url !in gallery) gallery.add(url)
        }
        if (product.imageUrl.isNotBlank() && product.imageUrl !in gallery) {
            gallery.add(0, product.imageUrl)
        }

        val attrs = mutableListOf<ProductAttribute>()
        val attrArr = obj.optJSONArray("attributes") ?: JSONArray()
        for (i in 0 until attrArr.length()) {
            val a = attrArr.optJSONObject(i) ?: continue
            val aName = sanitizeHtml(a.str("name", "label"))
            if (aName.isBlank()) continue
            val opts = mutableListOf<String>()
            val optsArr = a.optJSONArray("options") ?: a.optJSONArray("values") ?: JSONArray()
            for (j in 0 until optsArr.length()) {
                val o = optsArr.opt(j)
                val optStr = when (o) {
                    is String -> o.trim()
                    is JSONObject -> o.str("name", "label", "value")
                    else -> ""
                }
                if (optStr.isNotBlank()) opts.add(optStr)
            }
            if (opts.isNotEmpty()) attrs.add(ProductAttribute(aName, opts))
        }

        val variations = mutableListOf<ProductVariation>()
        val varArr = obj.optJSONArray("variations") ?: JSONArray()
        for (i in 0 until varArr.length()) {
            val v = varArr.optJSONObject(i) ?: continue
            val vId = v.intVal("id", "variation_id", default = 0)
            if (vId <= 0) continue
            val attrMap = mutableMapOf<String, String>()
            val vAttrsObj = v.optJSONObject("attributes")
            if (vAttrsObj != null) {
                val keys = vAttrsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val vVal = vAttrsObj.optString(k)
                    if (vVal.isNotBlank()) attrMap[k] = vVal
                }
            }
            val label = v.str("label", "name", "title")
                .ifBlank { attrMap.values.joinToString(" / ") }
                .ifBlank { "Option ${i + 1}" }
            val vPrice = v.dbl("price", "sale_price", "regular_price", default = product.price)
            val vReg = v.dbl("regular_price", "price", default = vPrice)
            variations.add(
                ProductVariation(
                    id = vId,
                    label = sanitizeHtml(label),
                    price = vPrice,
                    regularPrice = vReg,
                    inStock = v.boolVal("in_stock", default = true),
                    attributes = attrMap
                )
            )
        }

        val tags = mutableListOf<String>()
        val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tagsArr.length()) {
            val t = tagsArr.opt(i)
            val tagStr = when (t) {
                is String -> t.trim()
                is JSONObject -> sanitizeHtml(t.str("name", "label"))
                else -> ""
            }
            if (tagStr.isNotBlank()) tags.add(tagStr)
        }

        val fullDesc = sanitizeHtml(obj.str("description", "full_description", "content"))
            .ifBlank { product.shortDescription }

        return ProductDetail(
            product = product,
            fullDescription = fullDesc,
            galleryImages = gallery,
            attributes = attrs,
            variations = variations,
            tags = tags
        )
    }

    fun parseReviews(raw: String, productId: Int): ReviewsSummary {
        val trimmed = raw.trim()
        val reviews = mutableListOf<ProductReview>()
        var avg = 0.0
        var total = 0

        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val obj = runCatching { unwrapObject(trimmed) }.getOrDefault(JSONObject())
            avg = obj.dbl("average_rating", "average", "rating", default = 0.0)
            total = obj.intVal("total", "count", "review_count", default = 0)
            obj.optJSONArray("reviews") ?: obj.optJSONArray("items") ?: JSONArray()
        }

        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            reviews.add(
                ProductReview(
                    id = r.intVal("id", "comment_ID", default = i + 1),
                    productId = r.intVal("product_id", default = productId),
                    reviewerName = sanitizeHtml(r.str("reviewer", "author", "name", "reviewer_name", default = "Devotee")),
                    rating = r.intVal("rating", default = 5).coerceIn(1, 5),
                    comment = sanitizeHtml(r.str("review", "comment", "content", "message")),
                    dateCreated = r.str("date_created", "date", "created_at").take(10),
                    verified = r.boolVal("verified", "verified_owner", default = false)
                )
            )
        }

        if (total == 0) total = reviews.size
        if (avg == 0.0 && reviews.isNotEmpty()) {
            avg = reviews.map { it.rating }.average()
        }

        return ReviewsSummary(avg, total, reviews)
    }

    fun parseSearch(raw: String, query: String, currencySymbol: String): SearchResult {
        val obj = runCatching { unwrapObject(raw) }.getOrDefault(JSONObject())
        val products = parseProductsList(raw, currencySymbol)
        val suggestions = mutableListOf<String>()
        val sugArr = obj.optJSONArray("suggestions") ?: obj.optJSONArray("did_you_mean") ?: JSONArray()
        for (i in 0 until sugArr.length()) {
            val s = sugArr.opt(i)
            val text = when (s) {
                is String -> s.trim()
                is JSONObject -> sanitizeHtml(s.str("title", "name", "term", "query"))
                else -> ""
            }
            if (text.isNotBlank()) suggestions.add(text)
        }
        val total = obj.intVal("total", "count", default = products.size)
        return SearchResult(query, products, suggestions, total)
    }

    fun parseAuthTokens(raw: String): AuthTokens? {
        val obj = runCatching { unwrapObject(raw) }.getOrNull() ?: return null
        val tokensObj = obj.optJSONObject("tokens") ?: obj
        val access = tokensObj.str("access_token", "token", "jwt")
        if (access.isBlank()) return null
        val refresh = tokensObj.str("refresh_token")
        val expires = tokensObj.intVal("expires_in", default = 3600).toLong()
        return AuthTokens(accessToken = access, refreshToken = refresh, expiresIn = expires)
    }

    fun parseProfile(raw: String): DevoteeProfile? {
        val root = runCatching { unwrapObject(raw) }.getOrNull() ?: return null
        val obj = root.optJSONObject("user")
            ?: root.optJSONObject("customer")
            ?: root.optJSONObject("profile")
            ?: root
        val id = obj.intVal("id", "user_id", "customer_id", default = 0)
        val email = obj.str("email", "user_email")
        val displayName = sanitizeHtml(obj.str("display_name", "name", "full_name", "username"))
        if (id == 0 && email.isBlank() && displayName.isBlank()) return null
        val prefs = obj.optJSONObject("preferences")
        return DevoteeProfile(
            id = if (id > 0) id else email.hashCode(),
            email = email,
            firstName = sanitizeHtml(obj.str("first_name", "firstName")),
            lastName = sanitizeHtml(obj.str("last_name", "lastName")),
            displayName = displayName,
            phone = obj.str("phone", "billing_phone", "mobile"),
            preferredMarket = prefs?.str("market", "preferred_market")
                ?.ifBlank { null }
                ?: obj.str("preferred_market", "market", default = "IN").uppercase(),
            avatarUrl = sanitizeUrl(obj.str("avatar_url", "avatar")),
            role = obj.str("role", default = "devotee"),
            ordersCount = obj.intVal("orders_count", "total_orders", default = 0),
            totalSpent = obj.str("total_spent")
        )
    }

    fun parseAddresses(raw: String): List<CustomerAddress> {
        val trimmed = raw.trim()
        val result = mutableListOf<CustomerAddress>()

        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseAddressObj(it, "shipping", i) }?.let { result.add(it) }
            }
            return result
        }

        val obj = runCatching { unwrapObject(trimmed) }.getOrDefault(JSONObject())
        val arr = obj.optJSONArray("addresses") ?: obj.optJSONArray("items")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseAddressObj(it, "shipping", i) }?.let { result.add(it) }
            }
            return result
        }

        // WooCommerce style { "billing": { ... }, "shipping": { ... } }
        obj.optJSONObject("shipping")?.let { ship ->
            parseAddressObj(ship, "shipping", 0)?.let { if (it.formattedSummary.isNotBlank()) result.add(it) }
        }
        obj.optJSONObject("billing")?.let { bill ->
            parseAddressObj(bill, "billing", 1)?.let { if (it.formattedSummary.isNotBlank()) result.add(it) }
        }
        return result
    }

    private fun parseAddressObj(obj: JSONObject, fallbackType: String, index: Int): CustomerAddress? {
        val type = obj.str("type", "address_type", default = fallbackType).lowercase()
        val id = obj.str("id", "address_id", default = "${type}_$index")
        return CustomerAddress(
            id = id,
            type = type,
            firstName = sanitizeHtml(obj.str("first_name", "firstName")),
            lastName = sanitizeHtml(obj.str("last_name", "lastName")),
            line1 = sanitizeHtml(obj.str("address_1", "line1", "street", "address")),
            line2 = sanitizeHtml(obj.str("address_2", "line2", "landmark")),
            city = sanitizeHtml(obj.str("city")),
            state = sanitizeHtml(obj.str("state", "province")),
            postcode = obj.str("postcode", "zip", "pincode", "postal_code"),
            country = obj.str("country", default = "IN").uppercase(),
            phone = obj.str("phone", "mobile"),
            email = obj.str("email"),
            isDefault = obj.boolVal("is_default", "default", default = index == 0)
        )
    }

    fun parseCart(raw: String, fallbackSymbol: String): CartState {
        val root = runCatching { unwrapObject(raw) }.getOrDefault(JSONObject())
        val obj = root.optJSONObject("cart") ?: root
        val totals = obj.optJSONObject("totals") ?: obj

        val itemsArr = obj.optJSONArray("items") ?: obj.optJSONArray("cart_items") ?: JSONArray()
        val items = mutableListOf<CartLineItem>()
        for (i in 0 until itemsArr.length()) {
            val it = itemsArr.optJSONObject(i) ?: continue
            val key = it.str("item_key", "key", "cart_item_key", default = "item_${it.intVal("product_id", "id", default = i)}")
            val productId = it.intVal("product_id", "id", default = 0)
            val qty = it.intVal("quantity", "qty", default = 1).coerceAtLeast(1)
            val unitPrice = it.dbl("price", "unit_price", default = 0.0)
            val lineTotal = it.dbl("line_total", "subtotal", "total", default = unitPrice * qty)
            items.add(
                CartLineItem(
                    itemKey = key,
                    productId = productId,
                    variationId = it.intVal("variation_id", default = 0),
                    name = sanitizeHtml(it.str("name", "title", "product_name", default = "Offering #$productId")),
                    imageUrl = extractImage(it),
                    quantity = qty,
                    unitPrice = if (unitPrice > 0) unitPrice else (lineTotal / qty),
                    lineTotal = lineTotal,
                    variantLabel = sanitizeHtml(it.str("variation_label", "variant", "variation"))
                )
            )
        }

        val computedSubtotal = items.sumOf { it.lineTotal }
        val subtotal = totals.dbl("subtotal", "items_subtotal", default = computedSubtotal)
        val discount = totals.dbl("discount_total", "discount", default = 0.0)
        val shipping = totals.dbl("shipping_total", "shipping", default = 0.0)
        val tax = totals.dbl("tax_total", "tax", default = 0.0)
        val total = totals.dbl("total", "grand_total", default = (subtotal - discount + shipping + tax).coerceAtLeast(0.0))
        val symbol = totals.str("currency_symbol", "symbol", default = obj.str("currency_symbol", default = fallbackSymbol))
        val couponsArr = obj.optJSONArray("coupons") ?: obj.optJSONArray("applied_coupons")
        val appliedCoupon = obj.str("coupon_code").ifBlank {
            couponsArr?.opt(0)?.let { c ->
                when (c) {
                    is String -> c
                    is JSONObject -> c.str("code")
                    else -> null
                }
            }
        }

        return CartState(
            items = items,
            subtotal = subtotal,
            discountTotal = discount,
            shippingTotal = shipping,
            taxTotal = tax,
            grandTotal = total,
            currencySymbol = symbol,
            appliedCoupon = appliedCoupon?.takeIf { it.isNotBlank() },
            itemCount = obj.intVal("item_count", "items_count", default = items.sumOf { it.quantity })
        )
    }

    fun parseCouponValidation(raw: String, code: String): CouponValidation {
        val obj = runCatching { unwrapObject(raw) }.getOrDefault(JSONObject())
        return CouponValidation(
            code = obj.str("code", default = code).uppercase(),
            valid = obj.boolVal("valid", "success", "is_valid", default = true),
            discountAmount = obj.dbl("discount_amount", "amount", "discount", default = 0.0),
            discountType = obj.str("discount_type", "type", default = "fixed"),
            minimumSpend = obj.dbl("minimum_amount", "min_spend", default = 0.0),
            message = sanitizeHtml(obj.str("message", default = "Coupon applied"))
        )
    }

    fun parseShippingMethods(raw: String): List<ShippingMethod> {
        val arr = runCatching { unwrapArray(raw, "methods", "shipping_methods", "rates", "items") }
            .getOrDefault(JSONArray())
        val list = mutableListOf<ShippingMethod>()
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val id = m.str("id", "method_id", "rate_id", default = "ship_$i")
            list.add(
                ShippingMethod(
                    id = id,
                    title = sanitizeHtml(m.str("title", "label", "name", default = "Standard Shipping")),
                    description = sanitizeHtml(m.str("description", "subtitle")),
                    cost = m.dbl("cost", "price", "rate", default = 0.0),
                    estimatedDays = sanitizeHtml(m.str("estimated_delivery", "eta", "delivery_days"))
                )
            )
        }
        return list
    }

    fun parsePaymentMethods(raw: String): List<PaymentMethod> {
        val arr = runCatching { unwrapArray(raw, "payment_methods", "methods", "gateways", "items") }
            .getOrDefault(JSONArray())
        val list = mutableListOf<PaymentMethod>()
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val id = p.str("id", "gateway_id", "code", default = "pay_$i")
            val enabled = p.boolVal("enabled", "active", "is_enabled", default = true)
            list.add(
                PaymentMethod(
                    id = id,
                    title = sanitizeHtml(p.str("title", "name", "label", default = id.uppercase())),
                    description = sanitizeHtml(p.str("description", "instructions", "subtitle")),
                    enabled = enabled,
                    supportsMarket = p.boolVal("supports_market", "market_supported", default = true),
                    badge = p.str("badge", "tag")
                )
            )
        }
        return list.filter { it.enabled }
    }

    fun parseCheckoutResult(raw: String): CheckoutResult {
        val obj = runCatching { unwrapObject(raw) }.getOrDefault(JSONObject())
        val orderObj = obj.optJSONObject("order") ?: obj
        val orderId = orderObj.intVal("order_id", "id", default = 0)
        return CheckoutResult(
            orderId = orderId,
            orderNumber = orderObj.str("order_number", "number", default = "#$orderId"),
            status = orderObj.str("status", default = "processing"),
            total = orderObj.str("total", "formatted_total"),
            paymentUrl = sanitizeUrl(orderObj.str("payment_url", "redirect_url")),
            message = sanitizeHtml(obj.str("message", default = "Your sacred order has been confirmed."))
        )
    }

    fun parseOrders(raw: String, fallbackSymbol: String): List<OrderSummary> {
        val arr = runCatching { unwrapArray(raw, "orders", "items", "results") }.getOrDefault(JSONArray())
        val list = mutableListOf<OrderSummary>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            parseOrderSummaryObj(o, fallbackSymbol)?.let { list.add(it) }
        }
        return list
    }

    private fun parseOrderSummaryObj(o: JSONObject, fallbackSymbol: String): OrderSummary? {
        val id = o.intVal("id", "order_id", default = 0)
        if (id <= 0) return null
        val status = o.str("status", default = "pending").lowercase()
        val cancellable = o.boolVal("can_cancel", default = status in listOf("pending", "on-hold", "processing"))
        return OrderSummary(
            id = id,
            orderNumber = o.str("order_number", "number", default = "#$id"),
            status = status,
            dateCreated = o.str("date_created", "created_at", "date").take(16),
            total = o.dbl("total", "grand_total", default = 0.0),
            currencySymbol = o.str("currency_symbol", "symbol", default = fallbackSymbol),
            itemCount = o.intVal("item_count", "items_count", default = o.optJSONArray("line_items")?.length() ?: 0),
            paymentMethodTitle = sanitizeHtml(o.str("payment_method_title", "payment_method")),
            canCancel = cancellable
        )
    }

    fun parseOrderDetail(raw: String, fallbackSymbol: String): OrderDetail? {
        val root = runCatching { unwrapObject(raw) }.getOrNull() ?: return null
        val obj = root.optJSONObject("order") ?: root
        val summary = parseOrderSummaryObj(obj, fallbackSymbol) ?: return null

        val itemsArr = obj.optJSONArray("line_items") ?: obj.optJSONArray("items") ?: JSONArray()
        val items = mutableListOf<OrderLineItem>()
        for (i in 0 until itemsArr.length()) {
            val it = itemsArr.optJSONObject(i) ?: continue
            items.add(
                OrderLineItem(
                    productId = it.intVal("product_id", "id", default = 0),
                    name = sanitizeHtml(it.str("name", "title", default = "Item")),
                    quantity = it.intVal("quantity", "qty", default = 1),
                    total = it.dbl("total", "subtotal", "price", default = 0.0),
                    imageUrl = extractImage(it)
                )
            )
        }

        val shipAddr = obj.optJSONObject("shipping")?.let { parseAddressObj(it, "shipping", 0)?.formattedSummary }
            ?: sanitizeHtml(obj.str("shipping_address"))
        val billAddr = obj.optJSONObject("billing")?.let { parseAddressObj(it, "billing", 0)?.formattedSummary }
            ?: sanitizeHtml(obj.str("billing_address"))

        return OrderDetail(
            summary = summary.copy(itemCount = if (summary.itemCount > 0) summary.itemCount else items.sumOf { it.quantity }),
            items = items,
            shippingAddress = shipAddr,
            billingAddress = billAddr,
            subtotal = obj.dbl("subtotal", default = summary.total),
            shippingTotal = obj.dbl("shipping_total", default = 0.0),
            discountTotal = obj.dbl("discount_total", default = 0.0),
            customerNote = sanitizeHtml(obj.str("customer_note", "note"))
        )
    }

    fun parseShipmentTracking(raw: String, orderId: Int): ShipmentTracking {
        val root = runCatching { unwrapObject(raw) }.getOrDefault(JSONObject())
        val obj = root.optJSONObject("tracking") ?: root
        val eventsArr = obj.optJSONArray("events")
            ?: obj.optJSONArray("checkpoints")
            ?: obj.optJSONArray("history")
            ?: JSONArray()
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until eventsArr.length()) {
            val e = eventsArr.optJSONObject(i) ?: continue
            events.add(
                TrackingEvent(
                    status = sanitizeHtml(e.str("status", "title", "stage", default = "Update")),
                    location = sanitizeHtml(e.str("location", "city")),
                    timestamp = e.str("timestamp", "date", "time"),
                    description = sanitizeHtml(e.str("description", "message", "note"))
                )
            )
        }
        return ShipmentTracking(
            orderId = orderId,
            carrier = sanitizeHtml(obj.str("carrier", "provider", "courier", default = "Temple Express")),
            trackingNumber = obj.str("tracking_number", "awb", "code"),
            trackingUrl = sanitizeUrl(obj.str("tracking_url", "url")),
            currentStatus = sanitizeHtml(obj.str("current_status", "status", default = "Preparing shipment")),
            estimatedDelivery = obj.str("estimated_delivery", "eta"),
            events = events
        )
    }

    private fun currencySymbolFor(marketCode: String): String = when (marketCode.uppercase()) {
        "IN", "INR" -> "₹"
        "US", "USD" -> "$"
        "UK", "GB", "GBP" -> "£"
        "EU", "EUR" -> "€"
        "AE", "AED" -> "AED "
        "SG", "SGD" -> "S$"
        else -> "₹"
    }
}
