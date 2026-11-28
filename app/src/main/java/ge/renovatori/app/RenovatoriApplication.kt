package ge.renovatori.app

import android.app.Application
import ge.renovatori.app.auth.AuthSession
import ge.renovatori.app.ui.theme.ThemeStore

class RenovatoriApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // The saved theme is needed for the first frame.
        ThemeStore.init(this)
        // Restore the signed-in session before any screen asks for it.
        AuthSession.init(this)
    }
}
