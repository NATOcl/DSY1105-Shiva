package cl.duoc.tecmundo.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import cl.duoc.tecmundo.R
import cl.duoc.tecmundo.viewmodel.SessionState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import cl.duoc.tecmundo.ui.theme.ParcelDetailScreen
import cl.duoc.tecmundo.ui.theme.NewRequestSheet
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import cl.duoc.tecmundo.model.ProfileType
import cl.duoc.tecmundo.model.Validators
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tecmundo.ui.theme.AdminHomeScreen
import cl.duoc.tecmundo.ui.theme.ApplicatorHomeScreen
import cl.duoc.tecmundo.ui.theme.ProducerHomeScreen
import cl.duoc.tecmundo.viewmodel.SessionViewModel
import cl.duoc.tecmundo.ui.theme.NewParcelScreen
import cl.duoc.tecmundo.viewmodel.ParcelListViewModel
import cl.duoc.tecmundo.viewmodel.ProviderProfileViewModel
import cl.duoc.tecmundo.viewmodel.RequestListViewModel
import cl.duoc.tecmundo.viewmodel.RegisterViewModel
import cl.duoc.tecmundo.viewmodel.PublicationStatus
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import cl.duoc.tecmundo.ui.theme.ProviderProfileScreen

private enum class AppScreen { WELCOME, REGISTER, LOGIN }

@Composable
fun ShivaApp(
    session: SessionViewModel = viewModel(),
    parcelList: ParcelListViewModel = viewModel(),
    providerProfile: ProviderProfileViewModel = viewModel(),
    requestList: RequestListViewModel = viewModel()
) {
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.WELCOME) }
    var loginProfile by rememberSaveable { mutableStateOf(ProfileType.PRODUCTOR) }

    val sessionState by session.state.collectAsStateWithLifecycle()
    val ready = sessionState as? SessionState.Ready
    if (ready == null) {
        StartupLoading()
        return
    }
    val user = ready.user
    var addingParcel by rememberSaveable { mutableStateOf(false) }
    var selectedParcelId by rememberSaveable { mutableStateOf<Long?>(null) }
    var requestParcelId by rememberSaveable { mutableStateOf<Long?>(null) }
    var requestedIds by remember { mutableStateOf(setOf<Long>()) }
    var editingProfile by rememberSaveable { mutableStateOf(false) }

    val savedProfile by providerProfile.savedProfile.collectAsStateWithLifecycle()
    val parcels by parcelList.parcels.collectAsStateWithLifecycle()
    val requests by requestList.requests.collectAsStateWithLifecycle()

    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
            user != null || currentScreen != AppScreen.WELCOME
    }
    fun logOut() {
        currentScreen = AppScreen.WELCOME
        session.logOut()
    }
    if (user != null) {
        val registration: RegisterViewModel = viewModel()
        val registrationState by registration.state.collectAsStateWithLifecycle()
        if (registrationState.registrationDone) {
            AlertDialog(
                onDismissRequest = registration::onRegistrationHandled,
                title = { Text("Cuenta creada") },
                text = { Text("Tu cuenta quedó registrada en este dispositivo.") },
                confirmButton = {
                    TextButton(onClick = registration::onRegistrationHandled) { Text("Continuar") }
                }
            )
        }
    }
    if (user != null && Validators.isAdminEmail(user.email)) {
        // sesion con correo @adminshiva.com: se abre el panel de administracion
        AdminHomeScreen(onLogOut = ::logOut)
    } else if (user != null) {
        when (user.profile) {
            ProfileType.PRODUCTOR -> {
                val selectedParcel = parcels.firstOrNull { it.id == selectedParcelId }
                val requestParcel = parcels.firstOrNull { it.id == requestParcelId }

                if (addingParcel) {
                    BackHandler { addingParcel = false }
                    NewParcelScreen(
                        ownerRut = user.rut,
                        onBack = { addingParcel = false },
                        onSaved = {
                            addingParcel = false
                            parcelList.refresh()
                        }
                    )
                } else if (selectedParcel != null) {
                    BackHandler { selectedParcelId = null }
                    ParcelDetailScreen(
                        parcel = selectedParcel,
                        hasRequest = selectedParcel.id in requestedIds,
                        onBack = { selectedParcelId = null },
                        onDelete = {
                            parcelList.deleteParcel(selectedParcel.id)
                            selectedParcelId = null
                        }
                    )
                } else {
                    ProducerHomeScreen(
                        userName = user.fullName,
                        parcels = parcels,
                        onAddParcel = { addingParcel = true },
                        onParcelClick = { selectedParcelId = it.id },
                        onRequestClick = { requestParcelId = it.id },
                        onLogOut = ::logOut
                    )
                }

                if (requestParcel != null) {
                    val publication by requestList.publication.collectAsStateWithLifecycle()
                    fun closePublication() {
                        if (publication == PublicationStatus.PUBLISHED) {
                            requestedIds = requestedIds + requestParcel.id
                        }
                        requestParcelId = null
                        requestList.clearPublication()
                    }
                    if (publication == PublicationStatus.PUBLISHED) {
                        AlertDialog(
                            onDismissRequest = ::closePublication,
                            title = { Text("¡Solicitud publicada!") },
                            text = { Text("Tu solicitud para ${requestParcel.name} ya está disponible para los aplicadores. Ahora está a la espera de una oferta.") },
                            confirmButton = {
                                TextButton(onClick = ::closePublication) { Text("Entendido") }
                            }
                        )
                    } else NewRequestSheet(
                        parcel = requestParcel,
                        sending = publication == PublicationStatus.SENDING,
                        publishFailed = publication == PublicationStatus.FAILED,
                        onDismiss = ::closePublication,
                        onPublish = requestList::crearSolicitud
                    )
                }
            }
            ProfileType.APLICADOR -> {
                if (editingProfile) {
                    BackHandler { editingProfile = false }
                    ProviderProfileScreen(
                        ownerRut = user.rut,
                        onBack = { editingProfile = false },
                        onSaved = { editingProfile = false }
                    )
                } else {
                    ApplicatorHomeScreen(
                        userName = user.fullName,
                        requests = requests,
                        hasProfile = savedProfile != null,
                        onEditProfile = { editingProfile = true },
                        onLogOut = ::logOut
                    )
                }
            }
        }
    } else {
        when (currentScreen) {
            AppScreen.WELCOME -> WelcomeScreen(
                onCreateAccount = { currentScreen = AppScreen.REGISTER },

                onLogin = { profile ->
                    loginProfile = profile
                    currentScreen = AppScreen.LOGIN
                }
            )

            AppScreen.REGISTER -> {
                BackHandler { currentScreen = AppScreen.WELCOME }
                RegisterScreen(
                    onBack = { currentScreen = AppScreen.WELCOME }
                )
            }

            AppScreen.LOGIN -> {
                BackHandler { currentScreen = AppScreen.WELCOME }
                LoginScreen(
                    profile = loginProfile,
                    onBack = { currentScreen = AppScreen.WELCOME },
                    onLoggedIn = { currentScreen = AppScreen.WELCOME }
                )
            }
        }
    }
}

@Composable
private fun StartupLoading() {
    val opacity by rememberInfiniteTransition(label = "Carga").animateFloat(
        initialValue = 1f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "Pulso del brote"
    )
    Box(Modifier.fillMaxSize().background(colorResource(R.color.startup_background)),
        contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.startup_plant), "Cargando Shiva",
            Modifier.size(288.dp).graphicsLayer { alpha = opacity })
    }
}
