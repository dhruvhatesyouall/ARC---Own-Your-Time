package com.arc.app

import android.app.Application
import com.arc.app.ui.focus.FocusPlans
import com.arc.app.ui.focus.FocusViewModel
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ArcApplication : Application() {
    internal val focusPlans by lazy { FocusPlans(this) }
    val focusTimer by lazy { FocusViewModel(this) }
}
