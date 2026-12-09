package edu.ap.dakaniktochniwegsmijten.ui.favorites

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import edu.ap.dakaniktochniwegsmijten.data.local.AppDatabase
import edu.ap.dakaniktochniwegsmijten.data.store.FavoriteStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class FavoritesViewModel(application: Application) : AndroidViewModel(application) {

    private val favoriteStoreDao = AppDatabase.getInstance(application).favoriteStoreDao()

    val favorites: StateFlow<List<FavoriteStore>> = favoriteStoreDao.observeFavorites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )
}