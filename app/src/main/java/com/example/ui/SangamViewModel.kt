package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.InterestRequest
import com.example.data.MatrimonyProfile
import com.example.data.PartnerFilter
import com.example.data.SangamRepository
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.data.friendlyErrorMessage
import com.example.data.unwrapFirestoreError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class SangamViewModel(
    private val repository: SangamRepository,
    val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    private val _filter = MutableStateFlow(PartnerFilter())
    val filter: StateFlow<PartnerFilter> = _filter.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val accountState: StateFlow<UiState<UserAccount?>> = repository.observeMyAccount(currentUserId)
        .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(friendlyErrorMessage(root, "Could not load account data.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val myProfileState: StateFlow<UiState<MatrimonyProfile?>> = repository.observeMyProfile(currentUserId)
        .map<MatrimonyProfile?, UiState<MatrimonyProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(friendlyErrorMessage(root, "Could not load your profile.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val profilesState: StateFlow<UiState<List<MatrimonyProfile>>> = repository.observeActiveProfiles(currentUserId)
        .map<List<MatrimonyProfile>, UiState<List<MatrimonyProfile>>> { list ->
            UiState.Success(list.filter { it.userId != currentUserId })
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(friendlyErrorMessage(root, "Could not load partner profiles.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val filteredProfilesState: StateFlow<UiState<List<MatrimonyProfile>>> = combine(
        profilesState,
        filter,
        myProfileState
    ) { state, activeFilter, myState ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val myProfile = (myState as? UiState.Success)?.data
                val matched = state.data
                    .filter { activeFilter.matches(it) }
                    .sortedByDescending { it.compatibilityWith(myProfile) ?: 0 }
                UiState.Success(matched)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading
    )

    val interestsState: StateFlow<UiState<List<InterestRequest>>> = repository.observeInterests(currentUserId)
        .map<List<InterestRequest>, UiState<List<InterestRequest>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(friendlyErrorMessage(root, "Could not load interests.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val chatsState: StateFlow<UiState<List<ChatThread>>> = repository.observeChats(currentUserId)
        .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(friendlyErrorMessage(root, "Could not load chats.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(currentUserId, chatId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapFirestoreError(error)
                        emit(UiState.Error(friendlyErrorMessage(root, "Could not load messages.")))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    init {
        viewModelScope.launch {
            repository.ensureUserAccount(currentUserEmail)
        }
    }

    fun updateFilter(newFilter: PartnerFilter) {
        _filter.value = newFilter
    }

    fun updateSearchQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun resetFilters() {
        _filter.value = PartnerFilter()
    }

    fun openChat(chatId: String?) {
        _activeChatId.value = chatId
    }

    fun saveProfile(profile: MatrimonyProfile, isExisting: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProfile(profile.copy(userId = currentUserId), isExisting)
            _isSaving.value = false
            result.onSuccess {
                _events.tryEmit(if (isExisting) "Profile updated." else "Your profile is now live!")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(friendlyErrorMessage(error, error.message ?: "Could not save profile."))
            }
        }
    }

    fun toggleVisibility(active: Boolean) {
        viewModelScope.launch {
            val result = repository.setProfileVisibility(active)
            result.onSuccess {
                _events.tryEmit(if (active) "Profile is now visible in Discover." else "Profile hidden from Discover.")
            }.onFailure { error ->
                _events.tryEmit(friendlyErrorMessage(error, "Could not update visibility."))
            }
        }
    }

    fun deleteProfile(onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteMyProfile()
            _isSaving.value = false
            result.onSuccess {
                _events.tryEmit("Profile deleted.")
                onDeleted()
            }.onFailure { error ->
                _events.tryEmit(friendlyErrorMessage(error, "Could not delete profile."))
            }
        }
    }

    fun toggleShortlist(targetUid: String) {
        val current = (accountState.value as? UiState.Success)?.data?.shortlistedUids.orEmpty()
        viewModelScope.launch {
            val result = repository.toggleShortlist(targetUid, current)
            result.onSuccess {
                val added = !current.contains(targetUid)
                _events.tryEmit(if (added) "Added to shortlist." else "Removed from shortlist.")
            }.onFailure { error ->
                _events.tryEmit(friendlyErrorMessage(error, "Could not update shortlist."))
            }
        }
    }

    fun sendInterest(toProfile: MatrimonyProfile, note: String = "") {
        val myProfile = (myProfileState.value as? UiState.Success)?.data
        if (myProfile == null) {
            _events.tryEmit("Please create your profile before sending interests.")
            return
        }
        viewModelScope.launch {
            val result = repository.sendInterest(myProfile, toProfile, note)
            result.onSuccess {
                _events.tryEmit("Interest sent to ${toProfile.fullName}.")
            }.onFailure { error ->
                _events.tryEmit(friendlyErrorMessage(error, "Could not send interest."))
            }
        }
    }

    fun respondToInterest(
        interest: InterestRequest,
        accept: Boolean,
        onAcceptedChat: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.respondToInterest(interest, accept)
            result.onSuccess { chatId ->
                if (accept) {
                    _events.tryEmit("It's a match! You can now chat with ${interest.fromName}.")
                    if (chatId != null) onAcceptedChat(chatId)
                } else {
                    _events.tryEmit("Interest declined.")
                }
            }.onFailure { error ->
                _events.tryEmit(friendlyErrorMessage(error, "Could not update interest."))
            }
        }
    }

    fun withdrawInterest(interestId: String) {
        viewModelScope.launch {
            val result = repository.withdrawInterest(interestId)
            result.onSuccess {
                _events.tryEmit("Interest withdrawn.")
            }.onFailure { error ->
                _events.tryEmit(friendlyErrorMessage(error, "Could not withdraw interest."))
            }
        }
    }

    fun sendMessage(chat: ChatThread, text: String, onSent: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.sendMessage(chat, text)
            result.onSuccess {
                onSent()
            }.onFailure { error ->
                _events.tryEmit(friendlyErrorMessage(error, "Could not send message."))
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
