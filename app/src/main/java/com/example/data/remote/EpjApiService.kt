package com.example.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Complete Retrofit contract covering all 39 endpoints of:
 * https://india.policyaihub.com/wp-json/epj/v1/
 */
interface EpjApiService {

    // 1. Config & Home
    @GET("config")
    suspend fun getConfig(@Query("market") market: String? = null): Response<ResponseBody>

    @GET("home")
    suspend fun getHome(@Query("market") market: String? = null): Response<ResponseBody>

    // 2. Categories
    @GET("categories")
    suspend fun getCategories(@Query("market") market: String? = null): Response<ResponseBody>

    @GET("categories/{id}")
    suspend fun getCategoryDetail(
        @Path("id") id: Int,
        @Query("market") market: String? = null
    ): Response<ResponseBody>

    // 3. Products & Reviews
    @GET("products")
    suspend fun getProducts(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 16,
        @Query("category") categoryId: Int? = null,
        @Query("orderby") orderBy: String? = null,
        @Query("order") order: String? = null,
        @Query("in_stock") inStock: Boolean? = null,
        @Query("market") market: String? = null
    ): Response<ResponseBody>

    @GET("products/{id}")
    suspend fun getProductDetail(
        @Path("id") id: Int,
        @Query("market") market: String? = null
    ): Response<ResponseBody>

    @GET("products/featured")
    suspend fun getFeaturedProducts(@Query("market") market: String? = null): Response<ResponseBody>

    @GET("products/new-arrivals")
    suspend fun getNewArrivals(@Query("market") market: String? = null): Response<ResponseBody>

    @GET("products/bestsellers")
    suspend fun getBestsellers(@Query("market") market: String? = null): Response<ResponseBody>

    @GET("products/{id}/related")
    suspend fun getRelatedProducts(
        @Path("id") id: Int,
        @Query("market") market: String? = null
    ): Response<ResponseBody>

    @GET("products/{id}/reviews")
    suspend fun getProductReviews(@Path("id") id: Int): Response<ResponseBody>

    @POST("products/{id}/reviews")
    suspend fun submitProductReview(
        @Path("id") id: Int,
        @Body body: RequestBody
    ): Response<ResponseBody>

    // 4. Search
    @GET("search")
    suspend fun searchProducts(
        @Query("q") query: String,
        @Query("search") searchAlias: String = query,
        @Query("market") market: String? = null
    ): Response<ResponseBody>

    // 5. Authentication
    @POST("auth/register")
    suspend fun register(@Body body: RequestBody): Response<ResponseBody>

    @POST("auth/login")
    suspend fun login(@Body body: RequestBody): Response<ResponseBody>

    @POST("auth/logout")
    suspend fun logout(@Body body: RequestBody): Response<ResponseBody>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body body: RequestBody): Response<ResponseBody>

    @GET("auth/me")
    suspend fun getAuthMe(): Response<ResponseBody>

    // 6. Customer Profile & Addresses
    @GET("customer/profile")
    suspend fun getCustomerProfile(): Response<ResponseBody>

    @PUT("customer/profile")
    suspend fun updateCustomerProfile(@Body body: RequestBody): Response<ResponseBody>

    @GET("customer/addresses")
    suspend fun getCustomerAddresses(): Response<ResponseBody>

    @POST("customer/addresses")
    suspend fun saveCustomerAddress(@Body body: RequestBody): Response<ResponseBody>

    @DELETE("customer/addresses/{id}")
    suspend fun deleteCustomerAddress(@Path("id") id: String): Response<ResponseBody>

    // 7. Cart & Coupons
    @GET("cart")
    suspend fun getCart(@Query("market") market: String? = null): Response<ResponseBody>

    @POST("cart/add")
    suspend fun addToCart(@Body body: RequestBody): Response<ResponseBody>

    @PUT("cart/update")
    suspend fun updateCartItem(@Body body: RequestBody): Response<ResponseBody>

    @HTTP(method = "DELETE", path = "cart/remove", hasBody = true)
    suspend fun removeCartItem(
        @Body body: RequestBody,
        @Query("item_key") itemKeyQuery: String? = null
    ): Response<ResponseBody>

    @DELETE("cart/clear")
    suspend fun clearCart(): Response<ResponseBody>

    @POST("coupons/validate")
    suspend fun validateCoupon(@Body body: RequestBody): Response<ResponseBody>

    // 8. Shipping, Payment & Checkout
    @GET("shipping/methods")
    suspend fun getShippingMethods(
        @Query("country") country: String = "IN",
        @Query("state") state: String? = null,
        @Query("postcode") postcode: String? = null,
        @Query("market") market: String? = null
    ): Response<ResponseBody>

    @GET("payment-methods")
    suspend fun getPaymentMethods(@Query("market") market: String? = null): Response<ResponseBody>

    @POST("checkout")
    suspend fun checkout(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    // 9. Customer Orders & Tracking
    @GET("customer/orders")
    suspend fun getCustomerOrders(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): Response<ResponseBody>

    @GET("customer/orders/{id}")
    suspend fun getOrderDetail(@Path("id") id: Int): Response<ResponseBody>

    @POST("customer/orders/{id}/cancel")
    suspend fun cancelOrder(
        @Path("id") id: Int,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("customer/orders/{id}/tracking")
    suspend fun getOrderTracking(@Path("id") id: Int): Response<ResponseBody>

    // 10. Wishlist
    @GET("wishlist")
    suspend fun getWishlist(): Response<ResponseBody>

    @POST("wishlist/add")
    suspend fun addToWishlist(@Body body: RequestBody): Response<ResponseBody>

    @HTTP(method = "DELETE", path = "wishlist/remove", hasBody = true)
    suspend fun removeFromWishlist(
        @Body body: RequestBody,
        @Query("product_id") productIdQuery: Int? = null
    ): Response<ResponseBody>
}
