package cl.duoc.tecmundo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tecmundo.model.AppDatabase
import cl.duoc.tecmundo.model.UserAccount
import cl.duoc.tecmundo.repository.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data class Ready(val user: UserAccount?) : SessionState
}

class SessionViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = UserRepository(AppDatabase.get(app).userDao())

    // la cuenta con sesion abierta (null = nadie); Room la recuerda aunque se cierre la app
    val state: StateFlow<SessionState> = repo.activeUser
        .map { SessionState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionState.Loading)

    // cierra la sesion; la cuenta y sus datos se mantienen guardados
    fun logOut() {
        viewModelScope.launch { repo.logOut() }
    }
}
