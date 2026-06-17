package com.example.my5thhw.uii

import com.example.my5thhw.model.MangaDetails
sealed class MangaDetailsUiState {
    object Loading : MangaDetailsUiState()
    data class Success(
        val manga: MangaDetails,
        val isFavourite: Boolean,
    ) : MangaDetailsUiState()
    data class Error(
        val message: String
    ) : MangaDetailsUiState()
}