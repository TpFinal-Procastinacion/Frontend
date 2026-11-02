package com.launcher.antiadiccion.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import com.launcher.antiadiccion.data.account.DefaultAccountCoordinator
import com.launcher.antiadiccion.data.account.FakeAuthRepository
import com.launcher.antiadiccion.data.account.FakePerfilRepository
import com.launcher.antiadiccion.data.account.FakeRankingAccountCleanup
import com.launcher.antiadiccion.data.account.InMemoryProgressStore
import com.launcher.antiadiccion.data.apps.AppCatalogRepository
import com.launcher.antiadiccion.data.apps.AppShortcut
import com.launcher.antiadiccion.data.apps.DefaultLauncherManager
import com.launcher.antiadiccion.data.permissions.CapabilityGrantAction
import com.launcher.antiadiccion.data.permissions.CapabilityRepository
import com.launcher.antiadiccion.data.ranking.FakeRankingRepository
import com.launcher.antiadiccion.data.settings.EmptyLocalDataEraser
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesLocalDataEraser
import com.launcher.antiadiccion.data.settings.PreferencesRepository
import com.launcher.antiadiccion.domain.account.CampoRegistro
import com.launcher.antiadiccion.domain.account.Genero
import com.launcher.antiadiccion.domain.account.Perfil
import com.launcher.antiadiccion.domain.permissions.CapabilityId
import com.launcher.antiadiccion.domain.permissions.EstadoPermiso
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.settings.actualizada
import com.launcher.antiadiccion.presentation.account.AccountSessionObserver
import com.launcher.antiadiccion.presentation.account.AccountViewModels
import com.launcher.antiadiccion.presentation.account.CuentaViewModel
import com.launcher.antiadiccion.presentation.account.InicioSesionViewModel
import com.launcher.antiadiccion.presentation.account.RecuperarContrasenaViewModel
import com.launcher.antiadiccion.presentation.account.RegistroViewModel
import com.launcher.antiadiccion.presentation.focus.ModoFocusViewModel
import com.launcher.antiadiccion.presentation.home.HomeViewModel
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoViewModel
import com.launcher.antiadiccion.presentation.permissions.PermisosViewModel
import com.launcher.antiadiccion.presentation.ranking.AmigosViewModel
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.presentation.usage.UsoViewModel
import com.launcher.antiadiccion.ui.navigation.AppDestination
import com.launcher.antiadiccion.ui.navigation.AppNavigation
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow

/** Lanzador completo con fakes de cuenta y ranking, sin Firebase ni sistema real. */
class AccountAppHarness(
    private val rule: AndroidComposeTestRule<*, ComponentActivity>,
) {
    val auth = FakeAuthRepository()
    val perfiles = FakePerfilRepository()
    val ranking = FakeRankingRepository()
    val preferences = MutableStateFlow(PreferenciasUsuario())
    val coordinator = DefaultAccountCoordinator(auth, perfiles, FakeRankingAccountCleanup(), InMemoryProgressStore())

    lateinit var home: HomeViewModel
    lateinit var inicioSesion: InicioSesionViewModel
    lateinit var registro: RegistroViewModel
    lateinit var recuperar: RecuperarContrasenaViewModel
    lateinit var cuenta: CuentaViewModel

    fun seedAccount(uid: String, nombre: String, username: String) {
        perfiles.profiles[uid] = Perfil(
            uid, nombre, "Gómez", username, Genero.FEMENINO, "AR", LocalDate.of(2010, 5, 20), Perfil.Estado.ACTIVO,
        )
        perfiles.takenUsernames += username
    }

    fun show() {
        val preferencesRepository = object : PreferencesRepository {
            override val preferences = this@AccountAppHarness.preferences
            override suspend fun update(preference: Preferencia, value: PreferenciaValor) {
                this@AccountAppHarness.preferences.value =
                    this@AccountAppHarness.preferences.value.actualizada(preference, value)
            }
            override suspend fun clear() {
                this@AccountAppHarness.preferences.value = PreferenciasUsuario()
            }
        }
        lateinit var permissions: PermisosViewModel
        lateinit var settings: AjustesViewModel
        lateinit var usage: UsoViewModel
        lateinit var limit: LimiteAlcanzadoViewModel
        lateinit var friends: AmigosViewModel
        lateinit var sesion: AccountSessionObserver
        rule.runOnUiThread {
            sesion = AccountSessionObserver(coordinator)
            home = HomeViewModel(
                object : AppCatalogRepository {
                    override suspend fun getLaunchableApps(): List<AppShortcut> = emptyList()
                    override suspend fun launchApp(packageName: String) = error("Catálogo vacío")
                    override fun registerPackageChangeListener(onPackagesChanged: () -> Unit) = AutoCloseable {}
                },
                DefaultLauncherManager(rule.activity),
                sesion,
            )
            permissions = PermisosViewModel(object : CapabilityRepository {
                override fun getCapabilities(): List<EstadoPermiso> = emptyList()
                override fun getGrantAction(id: CapabilityId): CapabilityGrantAction? = null
            })
            settings = AjustesViewModel(
                preferencesRepository,
                LocalDataDeletionCoordinator(
                    listOf(
                        EmptyLocalDataEraser(LocalDataCategory.History),
                        EmptyLocalDataEraser(LocalDataCategory.Limits),
                        EmptyLocalDataEraser(LocalDataCategory.Schedules),
                        EmptyLocalDataEraser(LocalDataCategory.CalendarCompletions),
                        EmptyLocalDataEraser(LocalDataCategory.CloudRanking),
                        PreferencesLocalDataEraser(preferencesRepository),
                    ),
                ),
            )
            usage = UsoViewModel(usoRepository = null)
            limit = LimiteAlcanzadoViewModel(repository = null)
            friends = AmigosViewModel(ranking, todayProvider = { LocalDate.of(2026, 10, 14) })
            inicioSesion = InicioSesionViewModel(coordinator)
            registro = RegistroViewModel(coordinator)
            recuperar = RecuperarContrasenaViewModel(coordinator)
            cuenta = CuentaViewModel(coordinator)
        }
        rule.setContent {
            LauncherTheme {
                AppNavigation(
                    home,
                    permissions,
                    settings,
                    usage,
                    ModoFocusViewModel(repository = null),
                    limit,
                    com.launcher.antiadiccion.presentation.calendar.CalendarioViewModel(
                        object : com.launcher.antiadiccion.data.calendar.CalendarioRepository {
                            override suspend fun cargarSemana(referenceDate: LocalDate) =
                                com.launcher.antiadiccion.data.calendar.ResultadoCargaCalendario.Error

                            override suspend fun alternarHecha(
                                identidad: com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario,
                            ) = com.launcher.antiadiccion.data.calendar.ResultadoToggleCalendario.Error

                            override suspend fun contarCompletadas() = 0
                        },
                    ),
                    friends,
                    onRequestDefaultLauncher = {},
                    account = AccountViewModels(inicioSesion, registro, recuperar, cuenta, sesion),
                )
            }
        }
    }

    fun navigate(destination: AppDestination) {
        rule.runOnUiThread { home.navegar(destination) }
    }

    fun fillValidRegistration(username: String = "martina.g") {
        rule.runOnUiThread {
            registro.editarCampo(CampoRegistro.NOMBRE, "Martina")
            registro.editarCampo(CampoRegistro.APELLIDO, "Gómez")
            registro.editarCampo(CampoRegistro.USERNAME, username)
            registro.elegirGenero(Genero.FEMENINO)
            registro.elegirPais("AR")
            registro.elegirFecha(LocalDate.of(2010, 5, 20))
            registro.editarCampo(CampoRegistro.CORREO, "martina@correo.com")
            registro.editarCampo(CampoRegistro.CONTRASENA, "clave1234")
            registro.editarCampo(CampoRegistro.CONFIRMACION, "clave1234")
        }
    }
}
