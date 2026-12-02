package app.kese

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.kese.core.data.KeseDatabase
import app.kese.core.data.KeseRepository

class KeseApplication : Application() {
    /** Basit elle bağımlılık kabı. Modül sayısı artınca Hilt'e geçilebilir. */
    val repository: KeseRepository by lazy { KeseRepository(KeseDatabase.build(this)) }
}

inline fun <reified VM : ViewModel> keseViewModelFactory(crossinline create: (KeseRepository) -> VM) =
    viewModelFactory {
        initializer {
            val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KeseApplication
            create(app.repository)
        }
    }
