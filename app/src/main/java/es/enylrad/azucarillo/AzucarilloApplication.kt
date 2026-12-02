package es.enylrad.azucarillo

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import es.enylrad.azucarillo.core.backup.data.AutoBackup
import es.enylrad.azucarillo.core.reminders.MealReminders
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import javax.inject.Inject

@HiltAndroidApp
class AzucarilloApplication : Application() {

    @Inject lateinit var reminders: MealReminders

    @Inject lateinit var autoBackup: AutoBackup

    @Inject lateinit var sync: SyncRepository

    override fun onCreate() {
        super.onCreate()
        // Alarms don't survive an app update or a force stop; scheduling again is idempotent.
        reminders.start()
        // Copies the data to the folder the family chose, if any, after each change.
        autoBackup.start()
        // Shares the data with the parents' phones, or follows the child's, once paired.
        sync.start()
    }
}
