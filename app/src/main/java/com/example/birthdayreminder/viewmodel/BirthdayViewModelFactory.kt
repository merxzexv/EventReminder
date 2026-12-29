package com.example.birthdayreminder.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.birthdayreminder.data.BirthdayRepository

class BirthdayViewModelFactory(
    private val appContext: Context,
    private val repository: BirthdayRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BirthdayViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BirthdayViewModel(appContext, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
