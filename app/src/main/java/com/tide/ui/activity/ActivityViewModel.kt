package com.tide.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.Txn
import com.tide.domain.model.UnreadableMessage
import com.tide.domain.repo.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ActivityUiState(
    val loading: Boolean = true,
    val txns: List<Txn> = emptyList(),
    val unreadable: List<UnreadableMessage> = emptyList(),
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val transactions: TransactionRepository,
) : ViewModel() {

    val state: StateFlow<ActivityUiState> = combine(
        transactions.observeAll(),
        transactions.observeUnreadable(),
    ) { t, u -> ActivityUiState(loading = false, txns = t, unreadable = u) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActivityUiState())

    fun confirm(id: Long) {
        viewModelScope.launch { transactions.confirmGuess(id) }
    }

    fun setCategory(id: Long, category: String) {
        viewModelScope.launch { transactions.setCategory(id, category) }
    }

    fun dismissUnreadable(id: Long) {
        viewModelScope.launch { transactions.dismissUnreadable(id) }
    }
}
