package cl.duoc.tecmundo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tecmundo.model.ApplicationRequest
import cl.duoc.tecmundo.remote.RetrofitInstance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

enum class PublicationStatus { IDLE, SENDING, PUBLISHED, FAILED }

class RequestListViewModel : ViewModel() {

    private val _requests = MutableStateFlow<List<ApplicationRequest>>(emptyList())
    val requests: StateFlow<List<ApplicationRequest>> = _requests.asStateFlow()
    private val _publication = MutableStateFlow(PublicationStatus.IDLE)
    val publication = _publication.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                _requests.value = RetrofitInstance.api.obtenerSolicitudes()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearPublication() {
        if (_publication.value != PublicationStatus.SENDING) _publication.value = PublicationStatus.IDLE
    }

    fun crearSolicitud(request: ApplicationRequest) {
        if (_publication.value == PublicationStatus.SENDING || _publication.value == PublicationStatus.PUBLISHED) return
        _publication.value = PublicationStatus.SENDING
        viewModelScope.launch {
            try {
                RetrofitInstance.api.crearSolicitud(request)
                _publication.value = PublicationStatus.PUBLISHED
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publication.value = PublicationStatus.FAILED
            }
        }
    }
}
