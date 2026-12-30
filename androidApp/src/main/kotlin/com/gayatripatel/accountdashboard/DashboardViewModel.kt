package com.gayatripatel.accountdashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gayatripatel.accountdashboard.shared.presentation.DashboardStore
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

// Q22. The Android half of the lifecycle answer. This class only lends viewModelScope to the shared store: the store
// survives rotation, and its work is cancelled automatically in onCleared().
class DashboardViewModel : ViewModel(), KoinComponent {
    val store: DashboardStore = get { parametersOf(viewModelScope) }

    init {
        store.load()
    }
}
