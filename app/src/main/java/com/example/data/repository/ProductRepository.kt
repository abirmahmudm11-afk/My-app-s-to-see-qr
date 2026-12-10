package com.example.data.repository

import com.example.data.local.CachedProductDao
import com.example.data.local.CachedProductEntity
import com.example.data.model.CatalogProduct
import com.example.data.model.OfferAvailability
import com.example.data.model.PriceHistoryEntry
import com.example.data.model.ProductOffer
import com.example.data.model.VerificationStatus
import com.example.data.remote.OpenFoodFactsApi
import com.example.data.remote.OpenFoodFactsProductDto
import com.example.data.remote.OpenPricesApi
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class ProductApiMetadata(
  val quantity: String = "",
  val nutriscoreGrade: String = "",
  val ecoscoreGrade: String = "",
  val stores: List<String> = emptyList(),
  val packaging: String = "",
)

data class ComparedOffer(
  val id: String,
  val storeName: String,
  val price: Double,
  val currencyCode: String,
  val locationLabel: String = "",
  val observedDate: String = "",
  val isDiscounted: Boolean = false,
  val originalPrice: Double? = null,
  val isVerifiedMerchant: Boolean = false,
  val sourceLabel: String = "Open Prices (ODbL)",
  val offerUrl: String = "",
  val firestoreOfferId: String? = null,
  val deliveryNote: String = "",
)

data class OfferComparisonResult(
  val offers: List<ComparedOffer>,
  val apiNotice: String? = null,
)

sealed interface ProductLookupOutcome {
  data class Found(
    val product: CatalogProduct,
    val fromOfflineCache: Boolean,
    val apiMetadata: ProductApiMetadata = ProductApiMetadata(),
  ) : ProductLookupOutcome
  data class NotFound(val barcode: String) : ProductLookupOutcome
  data class NetworkError(val barcode: String, val message: String) : ProductLookupOutcome
}

data class CatalogSearchResult(
  val products: List<CatalogProduct>,
  val fromOfflineCache: Boolean = false,
  val errorMessage: String? = null,
)

class ProductRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
  private val api: OpenFoodFactsApi,
  private val openPricesApi: OpenPricesApi,
  private val cachedProductDao: CachedProductDao,
) {
  private val safeIdRegex = Regex("^[a-zA-Z0-9_-]+$")

  private fun isSafeId(id: String): Boolean =
    id.isNotEmpty() && id.length <= 128 && safeIdRegex.matches(id)

  fun observeCachedCatalog(): Flow<List<CatalogProduct>> =
    cachedProductDao.observeAll().map { list -> list.map { it.toCatalogProduct() } }

  suspend fun lookupByBarcode(barcode: String): ProductLookupOutcome = withContext(Dispatchers.IO) {
    val clean = barcode.trim()
    val localCached = cachedProductDao.findByBarcode(clean)

    val (firestoreDoc, remoteResult) = coroutineScope {
      val fsDeferred = async {
        withTimeoutOrNull(6_000L) { fetchCatalogFromFirestore(clean) }
      }
      val offDeferred = async {
        var failureMessage: String? = null
        var metadata = ProductApiMetadata()
        val product = try {
          val response = withTimeoutOrNull(9_000L) { api.getProductByBarcode(clean) }
          if (response == null) {
            failureMessage = "Open Food Facts lookup timed out."
            null
          } else if (response.status == 1 && response.product != null) {
            metadata = mapApiMetadata(response.product)
            mapOffDto(clean, response.product)
          } else {
            null
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          failureMessage = e.message ?: "Unable to reach Open Food Facts catalog."
          null
        }
        Triple(product, metadata, failureMessage)
      }
      fsDeferred.await() to offDeferred.await()
    }

    if (firestoreDoc != null) {
      val status = VerificationStatus.fromString(firestoreDoc.verificationStatus)
      if (status == VerificationStatus.VERIFIED_MERCHANT || status == VerificationStatus.LICENSED_PROVIDER) {
        cachedProductDao.upsertAll(listOf(CachedProductEntity.fromCatalogProduct(firestoreDoc)))
        return@withContext ProductLookupOutcome.Found(firestoreDoc, fromOfflineCache = false)
      }
    }

    val (remoteProduct, remoteMetadata, remoteFailureMessage) = remoteResult
    if (remoteProduct != null) {
      cachedProductDao.upsertAll(listOf(CachedProductEntity.fromCatalogProduct(remoteProduct)))
      return@withContext ProductLookupOutcome.Found(remoteProduct, fromOfflineCache = false, apiMetadata = remoteMetadata)
    }

    if (localCached != null) {
      return@withContext ProductLookupOutcome.Found(localCached.toCatalogProduct(), fromOfflineCache = true)
    }

    if (firestoreDoc != null) {
      cachedProductDao.upsertAll(listOf(CachedProductEntity.fromCatalogProduct(firestoreDoc)))
      return@withContext ProductLookupOutcome.Found(firestoreDoc, fromOfflineCache = false)
    }

    if (remoteFailureMessage != null) {
      return@withContext ProductLookupOutcome.NetworkError(clean, remoteFailureMessage)
    }

    ProductLookupOutcome.NotFound(clean)
  }

  suspend fun preloadLiveCatalog(forceRefresh: Boolean = false) = withContext(Dispatchers.IO) {
    val existingCount = runCatching { cachedProductDao.count() }.getOrDefault(0)
    if (existingCount >= 12 && !forceRefresh) return@withContext

    runCatching {
      val response = withTimeoutOrNull(10_000L) {
        api.searchProductsV2(searchTerms = null, sortBy = "unique_scans_n", pageSize = 24)
      }
      val liveProducts = response?.products
        ?.mapNotNull { dto ->
          val code = dto.code?.trim().orEmpty()
          if (code.isEmpty()) null else mapOffDto(code, dto)
        }
        ?.filter { it.name.isNotBlank() }
        .orEmpty()
      if (liveProducts.isNotEmpty()) {
        cachedProductDao.upsertAll(liveProducts.map { CachedProductEntity.fromCatalogProduct(it) })
      }
    }

    if (auth.currentUser != null) {
      runCatching {
        val snap = withTimeoutOrNull(6_500L) {
          db.collection("products_catalog")
            .whereIn("verificationStatus", listOf("VERIFIED_MERCHANT", "LICENSED_PROVIDER", "OPEN_FOOD_FACTS"))
            .limit(20)
            .get()
            .await()
        }
        val firestoreProducts = snap?.documents?.mapNotNull { doc ->
          doc.toObject(CatalogProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(id = doc.id)
        }?.filter { it.barcode.isNotBlank() && it.name.isNotBlank() }.orEmpty()
        if (firestoreProducts.isNotEmpty()) {
          cachedProductDao.upsertAll(firestoreProducts.map { CachedProductEntity.fromCatalogProduct(it) })
        }
      }
    }
  }

  suspend fun searchByCategory(categoryTag: String, fallbackKeyword: String): CatalogSearchResult = withContext(Dispatchers.IO) {
    var remoteError: String? = null
    val remoteList = try {
      val v2 = withTimeoutOrNull(9_000L) {
        api.searchProductsV2(
          searchTerms = null,
          categoriesTagsEn = categoryTag,
          sortBy = "unique_scans_n",
          pageSize = 24,
        ).products.mapNotNull { dto ->
          val code = dto.code?.trim().orEmpty()
          if (code.isEmpty()) null else mapOffDto(code, dto)
        }
      }
      v2.orEmpty()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      remoteError = e.message ?: "Unable to reach live category catalog."
      emptyList()
    }

    if (remoteList.isNotEmpty()) {
      cachedProductDao.upsertAll(remoteList.map { CachedProductEntity.fromCatalogProduct(it) })
      return@withContext CatalogSearchResult(products = remoteList)
    }

    val cachedMatches = cachedProductDao.search(fallbackKeyword).map { it.toCatalogProduct() }
    if (cachedMatches.isNotEmpty()) {
      return@withContext CatalogSearchResult(products = cachedMatches, fromOfflineCache = true)
    }

    CatalogSearchResult(products = emptyList(), errorMessage = remoteError)
  }

  suspend fun searchCatalog(query: String): CatalogSearchResult = withContext(Dispatchers.IO) {
    val clean = query.trim()
    if (clean.isEmpty()) return@withContext CatalogSearchResult(emptyList())

    if (clean.matches(Regex("^\\d{8,14}$"))) {
      when (val direct = lookupByBarcode(clean)) {
        is ProductLookupOutcome.Found -> return@withContext CatalogSearchResult(
          products = listOf(direct.product),
          fromOfflineCache = direct.fromOfflineCache,
        )
        is ProductLookupOutcome.NetworkError -> return@withContext CatalogSearchResult(
          products = emptyList(),
          errorMessage = direct.message,
        )
        is ProductLookupOutcome.NotFound -> Unit
      }
    }

    var remoteError: String? = null
    val remoteList = try {
      val v2 = withTimeoutOrNull(9_000L) {
        api.searchProductsV2(searchTerms = clean).products.mapNotNull { dto ->
          val code = dto.code?.trim().orEmpty()
          if (code.isEmpty()) null else mapOffDto(code, dto)
        }
      }
      when {
        v2 != null && v2.isNotEmpty() -> v2
        v2 == null -> {
          remoteError = "Catalog search timed out; showing local fallback matches."
          emptyList()
        }
        else -> {
          withTimeoutOrNull(7_500L) {
            api.searchProducts(clean).products.mapNotNull { dto ->
              val code = dto.code?.trim().orEmpty()
              if (code.isEmpty()) null else mapOffDto(code, dto)
            }
          }.orEmpty()
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      remoteError = e.message ?: "Catalog search request failed."
      emptyList()
    }

    if (remoteList.isNotEmpty()) {
      cachedProductDao.upsertAll(remoteList.map { CachedProductEntity.fromCatalogProduct(it) })
      return@withContext CatalogSearchResult(products = remoteList)
    }

    val cachedMatches = cachedProductDao.search(clean).map { it.toCatalogProduct() }
    if (cachedMatches.isNotEmpty()) {
      return@withContext CatalogSearchResult(products = cachedMatches, fromOfflineCache = true)
    }

    CatalogSearchResult(
      products = emptyList(),
      errorMessage = remoteError,
    )
  }

  fun observePriceHistory(barcode: String): Flow<List<PriceHistoryEntry>> = callbackFlow {
    if (auth.currentUser == null || !isSafeId(barcode)) {
      trySend(emptyList())
      close()
      return@callbackFlow
    }
    val path = "products_catalog/$barcode/price_history"
    val reg = db.collection("products_catalog").document(barcode)
      .collection("price_history")
      .addSnapshotListener { snap, error ->
        if (error != null) {
          if (auth.currentUser != null) {
            close(
              RuntimeException(
                runCatching {
                  FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                }.exceptionOrNull()?.message ?: error.message,
                error,
              ),
            )
          }
          return@addSnapshotListener
        }
        val items = snap?.documents?.mapNotNull { doc ->
          doc.toObject(PriceHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(id = doc.id)
        }?.sortedByDescending { it.recordedAt?.seconds ?: 0L } ?: emptyList()
        trySend(items)
      }
    awaitClose { reg.remove() }
  }

  suspend fun syncScannedProductToFirestore(product: CatalogProduct) = withContext(Dispatchers.IO) {
    val uid = auth.currentUser?.uid ?: return@withContext
    val cleanBarcode = product.barcode.trim()
    if (!isSafeId(cleanBarcode) || product.name.isBlank()) return@withContext
    val docRef = db.collection("products_catalog").document(cleanBarcode)
    try {
      if (!docRef.get().await().exists()) {
        val status = if (product.verificationStatus == VerificationStatus.USER_SUBMITTED_UNVERIFIED.name) {
          VerificationStatus.USER_SUBMITTED_UNVERIFIED.name
        } else {
          VerificationStatus.OPEN_FOOD_FACTS.name
        }
        docRef.set(
          hashMapOf(
            "barcode" to cleanBarcode.take(64),
            "name" to product.name.trim().take(160),
            "brand" to product.brand.trim().take(100),
            "category" to product.category.trim().take(80),
            "description" to product.description.trim().take(600),
            "imageUrl" to product.imageUrl.trim().take(500),
            "manufacturer" to product.manufacturer.trim().take(120),
            "countryOfOrigin" to product.countryOfOrigin.trim().take(80),
            "dataProvider" to product.dataProvider.trim().ifEmpty { "Open Food Facts" }.take(100),
            "attributionText" to product.attributionText.trim().ifEmpty { "Data © Open Food Facts contributors (ODbL)" }.take(240),
            "verificationStatus" to status,
            "submittedBy" to uid.take(128),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "products_catalog/$cleanBarcode", auth)
      }
    }
  }

  suspend fun recordObservedPriceHistory(
    barcode: String,
    countryCode: String,
    offers: List<ComparedOffer>,
  ) = withContext(Dispatchers.IO) {
    val uid = auth.currentUser?.uid ?: return@withContext
    val cleanBarcode = barcode.trim()
    if (!isSafeId(cleanBarcode)) return@withContext

    // Record genuine external / store observations in Firestore price history
    val candidates = offers
      .filter { it.price > 0.0 && it.storeName.isNotBlank() }
      .take(4)
    if (candidates.isEmpty()) return@withContext

    val dayStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    val historyCollection = db.collection("products_catalog").document(cleanBarcode).collection("price_history")
    try {
      val existingIds = historyCollection.get().await().documents.map { it.id }.toSet()
      val batch = db.batch()
      var pendingWrites = 0
      candidates.forEach { offer ->
        val storeSlug = offer.storeName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24).ifEmpty { "store" }
        val priceCents = (offer.price * 100.0).roundToLong().coerceAtLeast(1L)
        val entryId = "ph_${dayStamp}_${storeSlug}_$priceCents".take(120)
        if (entryId !in existingIds && isSafeId(entryId)) {
          val cleanCurrency = offer.currencyCode.trim().uppercase().take(3).let { if (it.length == 3) it else "USD" }
          val cleanCountry = countryCode.trim().uppercase().take(6).let { if (it.length < 2) "US" else it }
          batch.set(
            historyCollection.document(entryId),
            hashMapOf(
              "barcode" to cleanBarcode.take(64),
              "storeName" to offer.storeName.trim().take(100),
              "price" to offer.price,
              "currencyCode" to cleanCurrency,
              "countryCode" to cleanCountry,
              "sourceProvider" to offer.sourceLabel.trim().ifEmpty { "Price Observation" }.take(80),
              "verified" to false,
              "recordedBy" to uid.take(128),
              "recordedAt" to FieldValue.serverTimestamp(),
            ),
          )
          pendingWrites++
        }
      }
      if (pendingWrites > 0) {
        batch.commit().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "products_catalog/$cleanBarcode/price_history", auth)
      }
    }
  }

  fun observeOffersForProduct(barcode: String, countryCode: String): Flow<List<ProductOffer>> = callbackFlow {
    if (auth.currentUser == null || !isSafeId(barcode)) {
      trySend(emptyList())
      close()
      return@callbackFlow
    }
    val path = "products_catalog/$barcode/offers"
    val reg = db.collection("products_catalog").document(barcode)
      .collection("offers")
      .whereEqualTo("countryCode", countryCode.uppercase().take(2))
      .addSnapshotListener { snap, error ->
        if (error != null) {
          if (auth.currentUser != null) {
            close(
              RuntimeException(
                runCatching {
                  FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                }.exceptionOrNull()?.message ?: error.message,
              ),
            )
          }
          return@addSnapshotListener
        }
        val items = snap?.documents?.mapNotNull { doc ->
          doc.toObject(ProductOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(id = doc.id)
        }?.sortedBy { it.price } ?: emptyList()
        trySend(items)
      }
    awaitClose { reg.remove() }
  }

  suspend fun compareOffersForBarcode(
    barcode: String,
    countryCode: String,
    productName: String = "",
    brand: String = "",
  ): OfferComparisonResult = withContext(Dispatchers.IO) {
    val clean = barcode.trim()
    val merged = mutableListOf<ComparedOffer>()
    var apiNotice: String? = null

    coroutineScope {
      val firestoreDeferred = async {
        if (auth.currentUser == null || !isSafeId(clean)) return@async emptyList<ComparedOffer>()
        val regionDeferred = async {
          runCatching {
            withTimeoutOrNull(6_000L) {
              db.collection("products_catalog").document(clean)
                .collection("offers")
                .whereEqualTo("countryCode", countryCode.uppercase().take(2))
                .get()
                .await()
                .documents
                .mapNotNull { doc ->
                  doc.toObject(ProductOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(id = doc.id)
                }
            }.orEmpty()
          }.getOrElse { e ->
            if (e is CancellationException) throw e
            emptyList()
          }
        }
        val globalDeferred = async {
          runCatching {
            withTimeoutOrNull(6_000L) {
              db.collection("products_catalog").document(clean)
                .collection("offers")
                .whereEqualTo("countryCode", "GLOBAL")
                .get()
                .await()
                .documents
                .mapNotNull { doc ->
                  doc.toObject(ProductOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(id = doc.id)
                }
            }.orEmpty()
          }.getOrElse { e ->
            if (e is CancellationException) throw e
            emptyList()
          }
        }
        (regionDeferred.await() + globalDeferred.await())
          .distinctBy { it.id }
          .map { offer ->
            ComparedOffer(
              id = "fs_${offer.id}",
              storeName = offer.storeName,
              price = offer.price,
              currencyCode = offer.currencyCode,
              locationLabel = offer.countryCode,
              observedDate = OfferAvailability.fromString(offer.availabilityStatus).label,
              isVerifiedMerchant = offer.verified,
              sourceLabel = if (offer.verified) "Verified Store" else "Community Report",
              offerUrl = offer.offerUrl,
              firestoreOfferId = offer.id,
            )
          }
      }

      val openPricesDeferred = async {
        try {
          val response = withTimeoutOrNull(8_500L) { openPricesApi.getPricesByBarcode(productCode = clean) }
          if (response == null) {
            apiNotice = "Open Prices live lookup timed out; displaying retailer quotes."
            emptyList()
          } else {
            response.items.mapNotNull { item ->
              val price = item.price
              if (price != null && price > 0.0) {
                val store = item.location?.osmName?.trim()?.takeIf { it.isNotEmpty() } ?: "Local Merchant (Open Prices)"
                val locationParts = listOfNotNull(
                  item.location?.osmAddressCity?.trim()?.takeIf { it.isNotEmpty() },
                  item.location?.osmAddressCountry?.trim()?.takeIf { it.isNotEmpty() },
                ).joinToString(", ")
                ComparedOffer(
                  id = "op_${item.id}",
                  storeName = store,
                  price = price,
                  currencyCode = item.currency?.uppercase()?.take(3) ?: "EUR",
                  locationLabel = locationParts,
                  observedDate = item.date.orEmpty(),
                  isDiscounted = item.priceIsDiscounted,
                  originalPrice = item.priceWithoutDiscount,
                  isVerifiedMerchant = false,
                  sourceLabel = "Open Prices (ODbL)",
                  offerUrl = "https://prices.openfoodfacts.org/products/$clean",
                )
              } else {
                null
              }
            }
          }
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          apiNotice = "Open Prices live feed unavailable right now. Check connection or report an in-store price."
          emptyList()
        }
      }

      merged.addAll(firestoreDeferred.await())
      merged.addAll(openPricesDeferred.await())

      val sorted = merged.sortedBy { it.price }
      OfferComparisonResult(
        offers = sorted,
        apiNotice = apiNotice,
      )
    }
  }

  suspend fun submitUnverifiedProduct(
    barcode: String,
    name: String,
    brand: String,
    category: String,
    description: String,
  ): CatalogProduct {
    val uid = auth.currentUser?.uid ?: throw IllegalStateException("Sign in with Google to submit product details.")
    val cleanBarcode = barcode.trim()
    require(isSafeId(cleanBarcode)) { "Barcode must use alphanumeric, hyphen, or underscore characters." }
    require(name.trim().isNotEmpty() && name.trim().length <= 160) { "Product name is required (max 160 chars)." }

    val path = "products_catalog/$cleanBarcode"
    val payload = hashMapOf<String, Any>(
      "barcode" to cleanBarcode.take(64),
      "name" to name.trim().take(160),
      "brand" to brand.trim().take(100),
      "category" to category.trim().take(80),
      "description" to description.trim().take(600),
      "imageUrl" to "",
      "manufacturer" to "",
      "countryOfOrigin" to "",
      "dataProvider" to "Community Submission",
      "attributionText" to "User-submitted product entry (Unverified)",
      "verificationStatus" to VerificationStatus.USER_SUBMITTED_UNVERIFIED.name,
      "submittedBy" to uid.take(128),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )

    try {
      val docRef = db.collection("products_catalog").document(cleanBarcode)
      if (docRef.get().await().exists()) {
        throw IllegalStateException("This barcode already exists in the catalog.")
      }
      docRef.set(payload).await()
      val created = CatalogProduct(
        id = cleanBarcode,
        barcode = cleanBarcode.take(64),
        name = name.trim().take(160),
        brand = brand.trim().take(100),
        category = category.trim().take(80),
        description = description.trim().take(600),
        dataProvider = "Community Submission",
        attributionText = "User-submitted product entry (Unverified)",
        verificationStatus = VerificationStatus.USER_SUBMITTED_UNVERIFIED.name,
        submittedBy = uid.take(128),
      )
      cachedProductDao.upsertAll(listOf(CachedProductEntity.fromCatalogProduct(created)))
      return created
    } catch (e: CancellationException) {
      throw e
    } catch (e: IllegalStateException) {
      throw e
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
    }
  }

  suspend fun submitUnverifiedOffer(
    barcode: String,
    storeName: String,
    price: Double,
    currencyCode: String,
    countryCode: String,
    offerUrl: String,
  ) {
    val uid = auth.currentUser?.uid ?: throw IllegalStateException("Sign in with Google to report a price.")
    val cleanBarcode = barcode.trim()
    require(isSafeId(cleanBarcode)) { "Invalid catalog barcode ID." }
    require(storeName.trim().isNotEmpty() && storeName.trim().length <= 100) { "Store name is required." }
    require(price > 0.0 && price <= 1_000_000.0) { "Price must be greater than zero." }

    val path = "products_catalog/$cleanBarcode/offers"
    val cleanStore = storeName.trim().take(100)
    val cleanCurrency = currencyCode.trim().uppercase().take(3).let { if (it.length == 3) it else "USD" }
    val cleanCountry = countryCode.trim().uppercase().take(2).let { if (it.length == 2) it else "US" }
    val payload = hashMapOf<String, Any>(
      "barcode" to cleanBarcode.take(64),
      "storeName" to cleanStore,
      "price" to price,
      "currencyCode" to cleanCurrency,
      "countryCode" to cleanCountry,
      "availabilityStatus" to OfferAvailability.UNVERIFIED.name,
      "verified" to false,
      "offerUrl" to offerUrl.trim().take(500),
      "submittedBy" to uid.take(128),
      "lastVerifiedAt" to FieldValue.serverTimestamp(),
    )
    val historyPayload = hashMapOf<String, Any>(
      "barcode" to cleanBarcode.take(64),
      "storeName" to cleanStore,
      "price" to price,
      "currencyCode" to cleanCurrency,
      "countryCode" to cleanCountry,
      "sourceProvider" to "Community Price Report",
      "verified" to false,
      "recordedBy" to uid.take(128),
      "recordedAt" to FieldValue.serverTimestamp(),
    )

    try {
      val productDoc = db.collection("products_catalog").document(cleanBarcode)
      val batch = db.batch()
      batch.set(productDoc.collection("offers").document(), payload)
      batch.set(productDoc.collection("price_history").document(), historyPayload)
      batch.commit().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
    }
  }

  private suspend fun fetchCatalogFromFirestore(barcode: String): CatalogProduct? {
    if (!isSafeId(barcode) || auth.currentUser == null) return null
    val path = "products_catalog/$barcode"
    return try {
      val snap = db.collection("products_catalog").document(barcode).get().await()
      if (!snap.exists()) null else snap.toObject(CatalogProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(id = snap.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path, auth) }
      null
    }
  }

  private fun mapApiMetadata(dto: OpenFoodFactsProductDto): ProductApiMetadata {
    val storesList = dto.stores
      ?.split(",")
      ?.map { it.trim() }
      ?.filter { it.isNotEmpty() }
      ?.distinct()
      .orEmpty()
    return ProductApiMetadata(
      quantity = dto.quantity?.trim().orEmpty(),
      nutriscoreGrade = sanitizeScoreGrade(dto.nutriscoreGrade),
      ecoscoreGrade = sanitizeScoreGrade(dto.ecoscoreGrade),
      stores = storesList,
      packaging = dto.packaging?.trim().orEmpty(),
    )
  }

  internal fun sanitizeScoreGrade(raw: String?): String {
    val normalized = raw?.trim()?.uppercase().orEmpty()
    return if (normalized in VALID_SCORE_GRADES) normalized else ""
  }

  private companion object {
    val VALID_SCORE_GRADES = setOf("A", "B", "C", "D", "E", "A-PLUS", "A+")
  }

  private fun mapOffDto(barcode: String, dto: OpenFoodFactsProductDto): CatalogProduct? {
    val name = dto.productName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val desc = listOfNotNull(
      dto.genericName?.trim()?.takeIf { it.isNotEmpty() },
      dto.quantity?.trim()?.takeIf { it.isNotEmpty() }?.let { "Size: $it" },
      dto.ingredientsText?.trim()?.takeIf { it.isNotEmpty() }?.let { "Ingredients: $it" },
    ).joinToString("\n")
    return CatalogProduct(
      id = barcode,
      barcode = barcode.take(64),
      name = name.take(160),
      brand = dto.brands?.trim().orEmpty().take(100),
      category = dto.categories?.split(",")?.firstOrNull()?.trim().orEmpty().take(80),
      description = desc.take(600),
      imageUrl = (dto.imageFrontUrl ?: dto.imageUrl).orEmpty().take(500),
      manufacturer = dto.manufacturingPlaces?.trim().orEmpty().take(120),
      countryOfOrigin = dto.countries?.split(",")?.firstOrNull()?.trim().orEmpty().take(80),
      dataProvider = "Open Food Facts",
      attributionText = "Data © Open Food Facts contributors (ODbL)",
      verificationStatus = VerificationStatus.OPEN_FOOD_FACTS.name,
      submittedBy = "openfoodfacts",
    )
  }
}
