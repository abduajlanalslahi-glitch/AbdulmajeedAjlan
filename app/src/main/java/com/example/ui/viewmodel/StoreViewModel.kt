package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.AppPreferences
import com.example.data.model.Category
import com.example.data.model.ChatMessage
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.ServiceRequest
import com.example.data.model.ServiceStatus
import com.example.data.model.ServiceType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.StoreRepository
import com.example.data.seed.StoreSeedData
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PriceFilter { ALL, UNDER_500, MID_500_2000, ABOVE_2000 }

sealed interface StoreEvent {
    data class Snackbar(val message: String, val isError: Boolean = false) : StoreEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
    private val authRepository: AuthRepository,
    private val storeRepository: StoreRepository,
    private val chatRepository: ChatRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val _events = MutableSharedFlow<StoreEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    // ─── التفضيلات المحلية ───
    val darkMode: StateFlow<Boolean> = preferences.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val language: StateFlow<String> = preferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "ar")

    val notificationsEnabled: StateFlow<Boolean> = preferences.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val onboardingDone: StateFlow<Boolean> = preferences.onboardingDoneFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    // ─── حالة المصادقة والصلاحيات ───
    private val _firebaseUser = MutableStateFlow<FirebaseUser?>(authRepository.currentUser)
    val firebaseUser: StateFlow<FirebaseUser?> = _firebaseUser.asStateFlow()

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    val userRole: StateFlow<UserRole> = _userProfile
        .map { it?.parsedRole ?: UserRole.CUSTOMER }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserRole.CUSTOMER)

    // ─── بيانات المتجر العامة (متاحة للضيوف) ───
    val categoriesState: StateFlow<List<Category>> = storeRepository.observeCategories()
        .map { remote -> if (remote.isEmpty()) StoreSeedData.defaultCategories else remote }
        .catch { error ->
            unwrapFirestoreErrorOrRethrow(error)
            emit(StoreSeedData.defaultCategories)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StoreSeedData.defaultCategories)

    private val _rawProductsState: StateFlow<UiState<List<Product>>> = storeRepository.observeProducts()
        .map<List<Product>, UiState<List<Product>>> { remote ->
            UiState.Success(if (remote.isEmpty()) StoreSeedData.defaultProducts else remote)
        }
        .catch { error ->
            val msg = unwrapFirestoreErrorOrRethrow(error)
            emit(UiState.Success(StoreSeedData.defaultProducts))
            _events.tryEmit(StoreEvent.Snackbar(msg, isError = true))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(StoreSeedData.defaultProducts))

    val productsState: StateFlow<UiState<List<Product>>> = _rawProductsState

    // ─── حالة البحث والتصفية ───
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("all")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _priceFilter = MutableStateFlow(PriceFilter.ALL)
    val priceFilter: StateFlow<PriceFilter> = _priceFilter.asStateFlow()

    val filteredProducts: StateFlow<List<Product>> = combine(
        _rawProductsState,
        _searchQuery,
        _selectedCategory,
        _priceFilter
    ) { state, query, category, price ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val normalizedQuery = query.trim().lowercase()
        list.filter { p ->
            val matchesQuery = normalizedQuery.isBlank() ||
                p.name.lowercase().contains(normalizedQuery) ||
                p.description.lowercase().contains(normalizedQuery)
            val matchesCat = category == "all" || p.category == category
            val matchesPrice = when (price) {
                PriceFilter.ALL -> true
                PriceFilter.UNDER_500 -> p.price < 500.0
                PriceFilter.MID_500_2000 -> p.price in 500.0..2000.0
                PriceFilter.ABOVE_2000 -> p.price > 2000.0
            }
            matchesQuery && matchesCat && matchesPrice
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StoreSeedData.defaultProducts)

    // ─── بيانات خاصة بالمستخدم المسجل ───
    val favorites: StateFlow<List<String>> = _firebaseUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else storeRepository.observeFavorites(user.uid)
                .catch { error ->
                    unwrapFirestoreErrorOrRethrow(error)
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ordersState: StateFlow<UiState<List<Order>>> = combine(_firebaseUser, userRole) { user, role ->
        user to (role == UserRole.ADMIN || role == UserRole.EMPLOYEE)
    }.flatMapLatest { (user, isStaff) ->
        if (user == null) flowOf(UiState.Success(emptyList()))
        else storeRepository.observeOrders(user.uid, isStaff)
            .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
            .catch { error ->
                val msg = unwrapFirestoreErrorOrRethrow(error)
                emit(UiState.Error(msg))
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val serviceRequestsState: StateFlow<UiState<List<ServiceRequest>>> = combine(_firebaseUser, userRole) { user, role ->
        user to (role == UserRole.ADMIN || role == UserRole.EMPLOYEE)
    }.flatMapLatest { (user, isStaff) ->
        if (user == null) flowOf(UiState.Success(emptyList()))
        else storeRepository.observeServiceRequests(user.uid, isStaff)
            .map<List<ServiceRequest>, UiState<List<ServiceRequest>>> { UiState.Success(it) }
            .catch { error ->
                val msg = unwrapFirestoreErrorOrRethrow(error)
                emit(UiState.Error(msg))
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = combine(_firebaseUser, userRole) { user, role ->
        user to (role == UserRole.ADMIN || role == UserRole.EMPLOYEE)
    }.flatMapLatest { (user, isStaff) ->
        if (user == null) flowOf(UiState.Success(emptyList()))
        else chatRepository.observeMessages(user.uid, isStaff)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val msg = unwrapFirestoreErrorOrRethrow(error)
                emit(UiState.Error(msg))
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val usersState: StateFlow<UiState<List<UserProfile>>> = userRole
        .flatMapLatest { role ->
            if (role != UserRole.ADMIN) flowOf(UiState.Success(emptyList()))
            else storeRepository.observeAllUsers(isAdmin = true)
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error ->
                    val msg = unwrapFirestoreErrorOrRethrow(error)
                    emit(UiState.Error(msg))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    // ─── التحديثات والأفعال ───
    fun onAuthStateChanged(user: FirebaseUser?) {
        _firebaseUser.value = user
        if (user == null) {
            _userProfile.value = null
            return
        }
        viewModelScope.launch {
            authRepository.syncUserProfile(user)
                .onSuccess { _userProfile.value = it }
                .onFailure {
                    _userProfile.value = UserProfile(
                        id = user.uid,
                        userId = user.uid,
                        name = user.displayName ?: "عميل أبو درغام",
                        email = user.email ?: "",
                        role = authRepository.resolveUserRole(user).key
                    )
                }
        }
    }

    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSelectedCategory(catId: String) { _selectedCategory.value = catId }
    fun setPriceFilter(filter: PriceFilter) { _priceFilter.value = filter }

    fun setDarkMode(enabled: Boolean) { viewModelScope.launch { preferences.setDarkMode(enabled) } }
    fun setLanguage(code: String) { viewModelScope.launch { preferences.setLanguage(code) } }
    fun setNotificationsEnabled(enabled: Boolean) { viewModelScope.launch { preferences.setNotificationsEnabled(enabled) } }
    fun completeOnboarding() { viewModelScope.launch { preferences.setOnboardingDone(true) } }

    fun toggleFavorite(productId: String) {
        viewModelScope.launch {
            storeRepository.toggleFavorite(productId, favorites.value)
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "سجّل دخولك لحفظ المفضلة", true)) }
        }
    }

    fun placeOrder(product: Product, quantity: Int, customerName: String, customerPhone: String, note: String) {
        viewModelScope.launch {
            val item = OrderItem(
                productId = product.id,
                name = product.name,
                price = product.price,
                quantity = quantity.coerceIn(1, 20).toLong()
            )
            storeRepository.createOrder(customerName, customerPhone, listOf(item), note)
                .onSuccess { _events.emit(StoreEvent.Snackbar("تم تسجيل طلبك بنجاح!")) }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر إرسال الطلب", true)) }
        }
    }

    fun submitServiceRequest(name: String, phone: String, deviceModel: String, type: ServiceType, description: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            storeRepository.createServiceRequest(name, phone, deviceModel, type, description)
                .onSuccess {
                    _events.emit(StoreEvent.Snackbar("تم إرسال طلب الخدمة بنجاح!"))
                    onSuccess()
                }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر إرسال طلب الخدمة", true)) }
        }
    }

    fun sendChatMessage(threadOwnerUid: String, content: String) {
        val user = _firebaseUser.value ?: run {
            _events.tryEmit(StoreEvent.Snackbar("يرجى تسجيل الدخول لإرسال رسالة", true))
            return
        }
        val senderName = _userProfile.value?.name ?: user.displayName ?: "عميل"
        viewModelScope.launch {
            chatRepository.sendMessage(threadOwnerUid, senderName, content)
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر إرسال الرسالة", true)) }
        }
    }

    fun markMessageRead(messageId: String) {
        viewModelScope.launch { chatRepository.markRead(messageId) }
    }

    fun saveProduct(product: Product, isNew: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = if (isNew) storeRepository.createProduct(product) else storeRepository.updateProduct(product)
            result
                .onSuccess {
                    _events.emit(StoreEvent.Snackbar(if (isNew) "تمت إضافة المنتج بنجاح" else "تم تحديث المنتج بنجاح"))
                    onDone()
                }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر حفظ المنتج", true)) }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            storeRepository.deleteProduct(productId)
                .onSuccess { _events.emit(StoreEvent.Snackbar("تم حذف المنتج")) }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "صلاحية الحذف للإدارة فقط", true)) }
        }
    }

    fun saveCategory(category: Category, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            storeRepository.saveCategory(category)
                .onSuccess {
                    _events.emit(StoreEvent.Snackbar("تم حفظ التصنيف بنجاح"))
                    onDone()
                }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر حفظ التصنيف", true)) }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            storeRepository.deleteCategory(categoryId)
                .onSuccess { _events.emit(StoreEvent.Snackbar("تم حذف التصنيف")) }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر حذف التصنيف", true)) }
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            storeRepository.updateOrderStatus(orderId, status)
                .onSuccess { _events.emit(StoreEvent.Snackbar("تم تحديث حالة الطلب")) }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر تحديث الحالة", true)) }
        }
    }

    fun updateServiceStatus(requestId: String, status: ServiceStatus) {
        viewModelScope.launch {
            storeRepository.updateServiceRequestStatus(requestId, status)
                .onSuccess { _events.emit(StoreEvent.Snackbar("تم تحديث حالة طلب الصيانة")) }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر تحديث الحالة", true)) }
        }
    }

    fun updateUserRole(targetUid: String, newRole: UserRole) {
        viewModelScope.launch {
            storeRepository.updateUserRole(targetUid, newRole)
                .onSuccess { _events.emit(StoreEvent.Snackbar("تم تحديث صلاحية المستخدم")) }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر تحديث الصلاحية", true)) }
        }
    }

    fun seedCatalog() {
        viewModelScope.launch {
            storeRepository.seedInitialCatalog()
                .onSuccess { _events.emit(StoreEvent.Snackbar("تمت تهيئة بيانات المتجر بنجاح في Firestore!")) }
                .onFailure { _events.emit(StoreEvent.Snackbar(it.localizedMessage ?: "تعذر تهيئة البيانات", true)) }
        }
    }

    private fun unwrapFirestoreErrorOrRethrow(error: Throwable): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return (firestoreError ?: error).localizedMessage ?: "حدث خطأ أثناء الاتصال بالخادم"
    }
}
