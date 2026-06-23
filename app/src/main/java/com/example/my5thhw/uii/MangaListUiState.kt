package com.example.my5thhw.uii

import com.example.my5thhw.model.Manga

data class MangaListUiState(
    val isLoading: Boolean = false,
    val items: List<Manga> = emptyList(),
    val favouriteList: List<Manga> = emptyList(),
    val query: String = "",
    val isError: Boolean = false,
    val showFavourites: Boolean = false,
    val isFavouritesLoading: Boolean = false,
    val isFavouritesError: Boolean = false,
)
