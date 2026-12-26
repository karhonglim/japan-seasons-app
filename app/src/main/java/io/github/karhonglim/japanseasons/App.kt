package io.github.karhonglim.japanseasons

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class App : Application() {
    val store by lazy { Store(this) }
}

class MainActivity : ComponentActivity() {
    /** Set when a reminder was tapped; the UI opens the trip list and clears it. */
    private var openTrip by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false   // screens keep clear of the buttons themselves
        if (savedInstanceState == null) openTrip = intent.getBooleanExtra(Reminders.OPEN_TRIP, false)
        val catalog = Catalog.get(this)
        val store = (application as App).store
        setContent { AppUi(catalog, store, openTrip) { openTrip = false } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(Reminders.OPEN_TRIP, false)) openTrip = true
    }
}
