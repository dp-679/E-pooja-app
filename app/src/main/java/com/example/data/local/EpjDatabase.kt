package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CartLineItem
import com.example.data.model.CategoryItem
import com.example.data.model.CustomerAddress
import com.example.data.model.DevoteeProfile
import com.example.data.model.OrderSummary
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductItem
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val slug: String,
    val description: String,
    val imageUrl: String,
    val parentId: Int,
    val count: Int,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = CategoryItem(
        id = id,
        name = name,
        slug = slug,
        description = description,
        imageUrl = imageUrl,
        parentId = parentId,
        count = count
    )
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val slug: String,
    val sku: String,
    val price: Double,
    val regularPrice: Double,
    val salePrice: Double?,
    val formattedPrice: String,
    val currencySymbol: String,
    val imageUrl: String,
    val shortDescription: String,
    val categoryName: String,
    val categoryId: Int,
    val averageRating: Double,
    val reviewCount: Int,
    val inStock: Boolean,
    val isFeatured: Boolean,
    val isNewArrival: Boolean,
    val isBestseller: Boolean,
    val isPooja: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = ProductItem(
        id = id,
        name = name,
        slug = slug,
        sku = sku,
        price = price,
        regularPrice = regularPrice,
        salePrice = salePrice,
        formattedPrice = formattedPrice,
        currencySymbol = currencySymbol,
        imageUrl = imageUrl,
        shortDescription = shortDescription,
        categoryName = categoryName,
        categoryId = categoryId,
        averageRating = averageRating,
        reviewCount = reviewCount,
        inStock = inStock,
        isFeatured = isFeatured,
        isNewArrival = isNewArrival,
        isBestseller = isBestseller,
        isPooja = isPooja
    )
}

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val itemKey: String,
    val productId: Int,
    val variationId: Int,
    val name: String,
    val imageUrl: String,
    val quantity: Int,
    val unitPrice: Double,
    val lineTotal: Double,
    val variantLabel: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = CartLineItem(
        itemKey = itemKey,
        productId = productId,
        variationId = variationId,
        name = name,
        imageUrl = imageUrl,
        quantity = quantity,
        unitPrice = unitPrice,
        lineTotal = lineTotal,
        variantLabel = variantLabel
    )
}

@Entity(tableName = "wishlist_items")
data class WishlistEntity(
    @PrimaryKey val productId: Int,
    val name: String,
    val price: Double,
    val regularPrice: Double,
    val currencySymbol: String,
    val imageUrl: String,
    val inStock: Boolean,
    val averageRating: Double,
    val addedAt: Long = System.currentTimeMillis()
) {
    fun toProductModel() = ProductItem(
        id = productId,
        name = name,
        price = price,
        regularPrice = regularPrice,
        currencySymbol = currencySymbol,
        imageUrl = imageUrl,
        inStock = inStock,
        averageRating = averageRating
    )
}

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: Int,
    val orderNumber: String,
    val status: String,
    val dateCreated: String,
    val total: Double,
    val currencySymbol: String,
    val itemCount: Int,
    val paymentMethodTitle: String,
    val canCancel: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = OrderSummary(
        id = id,
        orderNumber = orderNumber,
        status = status,
        dateCreated = dateCreated,
        total = total,
        currencySymbol = currencySymbol,
        itemCount = itemCount,
        paymentMethodTitle = paymentMethodTitle,
        canCancel = canCancel
    )
}

@Entity(tableName = "addresses")
data class AddressEntity(
    @PrimaryKey val id: String,
    val type: String,
    val firstName: String,
    val lastName: String,
    val line1: String,
    val line2: String,
    val city: String,
    val state: String,
    val postcode: String,
    val country: String,
    val phone: String,
    val email: String,
    val isDefault: Boolean
) {
    fun toModel() = CustomerAddress(
        id = id,
        type = type,
        firstName = firstName,
        lastName = lastName,
        line1 = line1,
        line2 = line2,
        city = city,
        state = state,
        postcode = postcode,
        country = country,
        phone = phone,
        email = email,
        isDefault = isDefault
    )
}

@Entity(tableName = "devotee_profile")
data class ProfileEntity(
    @PrimaryKey val id: Int,
    val email: String,
    val firstName: String,
    val lastName: String,
    val displayName: String,
    val phone: String,
    val preferredMarket: String,
    val avatarUrl: String,
    val role: String,
    val ordersCount: Int,
    val totalSpent: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = DevoteeProfile(
        id = id,
        email = email,
        firstName = firstName,
        lastName = lastName,
        displayName = displayName,
        phone = phone,
        preferredMarket = preferredMarket,
        avatarUrl = avatarUrl,
        role = role,
        ordersCount = ordersCount,
        totalSpent = totalSpent
    )
}

@Entity(tableName = "payment_methods")
data class PaymentMethodEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val enabled: Boolean,
    val supportsMarket: Boolean,
    val badge: String
) {
    fun toModel() = PaymentMethod(
        id = id,
        title = title,
        description = description,
        enabled = enabled,
        supportsMarket = supportsMarket,
        badge = badge
    )
}

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val key: String,
    val lastSyncedAt: Long,
    val detail: String
)

fun CategoryItem.toEntity() = CategoryEntity(
    id = id, name = name, slug = slug, description = description,
    imageUrl = imageUrl, parentId = parentId, count = count
)

fun ProductItem.toEntity() = ProductEntity(
    id = id, name = name, slug = slug, sku = sku, price = price,
    regularPrice = regularPrice, salePrice = salePrice,
    formattedPrice = formattedPrice, currencySymbol = currencySymbol,
    imageUrl = imageUrl, shortDescription = shortDescription,
    categoryName = categoryName, categoryId = categoryId,
    averageRating = averageRating, reviewCount = reviewCount,
    inStock = inStock, isFeatured = isFeatured, isNewArrival = isNewArrival,
    isBestseller = isBestseller, isPooja = isPooja
)

fun CartLineItem.toEntity() = CartItemEntity(
    itemKey = itemKey, productId = productId, variationId = variationId,
    name = name, imageUrl = imageUrl, quantity = quantity,
    unitPrice = unitPrice, lineTotal = lineTotal, variantLabel = variantLabel
)

fun ProductItem.toWishlistEntity() = WishlistEntity(
    productId = id, name = name, price = price, regularPrice = regularPrice,
    currencySymbol = currencySymbol, imageUrl = imageUrl,
    inStock = inStock, averageRating = averageRating
)

fun OrderSummary.toEntity() = OrderEntity(
    id = id, orderNumber = orderNumber, status = status,
    dateCreated = dateCreated, total = total, currencySymbol = currencySymbol,
    itemCount = itemCount, paymentMethodTitle = paymentMethodTitle,
    canCancel = canCancel
)

fun CustomerAddress.toEntity() = AddressEntity(
    id = id, type = type, firstName = firstName, lastName = lastName,
    line1 = line1, line2 = line2, city = city, state = state,
    postcode = postcode, country = country, phone = phone,
    email = email, isDefault = isDefault
)

fun DevoteeProfile.toEntity() = ProfileEntity(
    id = id, email = email, firstName = firstName, lastName = lastName,
    displayName = displayName, phone = phone, preferredMarket = preferredMarket,
    avatarUrl = avatarUrl, role = role, ordersCount = ordersCount,
    totalSpent = totalSpent
)

fun PaymentMethod.toEntity() = PaymentMethodEntity(
    id = id, title = title, description = description, enabled = enabled,
    supportsMarket = supportsMarket, badge = badge
)

@Dao
interface EpjDao {
    // Categories
    @Query("SELECT * FROM categories ORDER BY parentId ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(items: List<CategoryEntity>)

    // Products
    @Query("SELECT * FROM products ORDER BY updatedAt DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isFeatured = 1 ORDER BY updatedAt DESC")
    fun observeFeaturedProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isNewArrival = 1 ORDER BY updatedAt DESC")
    fun observeNewArrivals(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isBestseller = 1 ORDER BY updatedAt DESC")
    fun observeBestsellers(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isPooja = 1 ORDER BY updatedAt DESC")
    fun observePoojas(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Int): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(items: List<ProductEntity>)

    // Cart
    @Query("SELECT * FROM cart_items ORDER BY updatedAt DESC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItems(items: List<CartItemEntity>)

    @Query("DELETE FROM cart_items")
    suspend fun clearCartItems()

    // Wishlist
    @Query("SELECT * FROM wishlist_items ORDER BY addedAt DESC")
    fun observeWishlist(): Flow<List<WishlistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlist(items: List<WishlistEntity>)

    @Query("DELETE FROM wishlist_items WHERE productId = :productId")
    suspend fun deleteWishlistItem(productId: Int)

    @Query("DELETE FROM wishlist_items")
    suspend fun clearWishlist()

    // Orders
    @Query("SELECT * FROM orders ORDER BY id DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(items: List<OrderEntity>)

    @Query("DELETE FROM orders")
    suspend fun clearOrders()

    // Addresses
    @Query("SELECT * FROM addresses ORDER BY isDefault DESC, type ASC")
    fun observeAddresses(): Flow<List<AddressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAddresses(items: List<AddressEntity>)

    @Query("DELETE FROM addresses WHERE id = :id")
    suspend fun deleteAddress(id: String)

    @Query("DELETE FROM addresses")
    suspend fun clearAddresses()

    // Profile
    @Query("SELECT * FROM devotee_profile LIMIT 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("DELETE FROM devotee_profile")
    suspend fun clearProfile()

    // Payment methods
    @Query("SELECT * FROM payment_methods WHERE enabled = 1")
    fun observePaymentMethods(): Flow<List<PaymentMethodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaymentMethods(methods: List<PaymentMethodEntity>)

    @Query("DELETE FROM payment_methods")
    suspend fun clearPaymentMethods()

    // Sync Metadata
    @Query("SELECT * FROM sync_metadata WHERE `key` = :key LIMIT 1")
    fun observeSyncMeta(key: String): Flow<SyncMetadataEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMeta(meta: SyncMetadataEntity)
}

@Database(
    entities = [
        CategoryEntity::class,
        ProductEntity::class,
        CartItemEntity::class,
        WishlistEntity::class,
        OrderEntity::class,
        AddressEntity::class,
        ProfileEntity::class,
        PaymentMethodEntity::class,
        SyncMetadataEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EpjDatabase : RoomDatabase() {
    abstract fun epjDao(): EpjDao

    companion object {
        @Volatile
        private var INSTANCE: EpjDatabase? = null

        fun getInstance(context: Context): EpjDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EpjDatabase::class.java,
                    "epj_devotee_store.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
