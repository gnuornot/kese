package app.kese

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.kese.capture.CaptureNotifier
import app.kese.capture.CaptureProcessor
import app.kese.core.data.KeseDatabase
import app.kese.core.data.KeseRepository
import app.kese.parser.Bank
import app.kese.parser.BankRegistry
import app.kese.parser.NotificationParser

class KeseApplication : Application() {
    /** Basit elle bağımlılık kabı. Modül sayısı artınca Hilt'e geçilebilir. */
    val repository: KeseRepository by lazy { KeseRepository(KeseDatabase.build(this)) }

    val parser: NotificationParser by lazy {
        val registry = if (BuildConfig.DEBUG) {
            // Yalnızca test sürümünde: `adb shell cmd notification post ...` ile atılan
            // bildirimler (com.android.shell) banka bildirimi gibi işlenir.
            BankRegistry(
                BankRegistry.DEFAULT.banks + Bank("adb", "Test (adb)", setOf("com.android.shell")),
                BankRegistry.DEFAULT.smsApps,
            )
        } else {
            BankRegistry.DEFAULT
        }
        NotificationParser(registry)
    }

    val capture: CaptureProcessor by lazy { CaptureProcessor(this, repository, parser) }

    override fun onCreate() {
        super.onCreate()
        CaptureNotifier.createChannel(this)
    }
}

inline fun <reified VM : ViewModel> keseViewModelFactory(crossinline create: (KeseRepository) -> VM) =
    viewModelFactory {
        initializer {
            val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KeseApplication
            create(app.repository)
        }
    }
