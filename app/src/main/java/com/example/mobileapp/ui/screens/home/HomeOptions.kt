package com.example.mobileapp.ui.screens.home

import androidx.annotation.StringRes
import com.example.mobileapp.R

enum class GardenMood(
    @StringRes val labelRes: Int,
    @StringRes val starterPromptRes: Int,
    val apiValue: String,
) {
    Minimalist(R.string.mood_minimalist, R.string.mood_minimalist_prompt, "minimalist"),
    Tropical(R.string.mood_tropical, R.string.mood_tropical_prompt, "tropical"),
    Japanese(R.string.mood_japanese, R.string.mood_japanese_prompt, "japanese"),
    Cottage(R.string.mood_cottage, R.string.mood_cottage_prompt, "cottage"),
    Modern(R.string.mood_modern, R.string.mood_modern_prompt, "modern"),
}
