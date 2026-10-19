package com.launcher.antiadiccion.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import com.launcher.antiadiccion.data.apps.AppCatalogRepository
import com.launcher.antiadiccion.data.apps.AppShortcut
import com.launcher.antiadiccion.data.apps.DefaultLauncherManager
import com.launcher.antiadiccion.data.permissions.CapabilityGrantAction
import com.launcher.antiadiccion.data.permissions.CapabilityRepository
import com.launcher.antiadiccion.data.settings.AjustesLimitesRepository
import com.launcher.antiadiccion.data.settings.EmptyLocalDataEraser
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesLocalDataEraser
import com.launcher.antiadiccion.data.settings.PreferencesRepository
import com.launcher.antiadiccion.data.ranking.FakeRankingRepository
import com.launcher.antiadiccion.domain.permissions.CapabilityId
import com.launcher.antiadiccion.domain.permissions.EstadoPermiso
import com.launcher.antiadiccion.domain.settings.AppConLimite
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.actualizada
import com.launcher.antiadiccion.domain.usage.LimiteDiario
import com.launcher.antiadiccion.presentation.home.HomeViewModel
import com.launcher.antiadiccion.presentation.focus.ModoFocusViewModel
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoViewModel
import com.launcher.antiadiccion.presentation.permissions.PermisosViewModel
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.presentation.usage.UsoViewModel
import com.launcher.antiadiccion.presentation.ranking.AmigosViewModel
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

class HomeLimitNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun homeToRemainingAppLimitTakesAtMostThreeInteractions() {
        val apps = (1..5).map { index ->
            AppConLimite(
                packageName = "com.example.app$index",
                displayName = "App $index",
                dailyLimit = LimiteDiario.Limitada(60),
                sliderPosition = if (index == 5) 0.2f else 0.5f,
                limitLabel = "30 min/día",
            )
        }
        val savedPosition = AtomicReference<Float?>()
        val limitsRepository = object : AjustesLimitesRepository {
            override suspend fun cargarApps(): List<AppConLimite> = apps

            override suspend fun actualizarPosicion(
                packageName: String,
                position: Float,
            ): AppConLimite {
                savedPosition.set(position)
                return apps.single { it.packageName == packageName }.copy(sliderPosition = position)
            }
        }
        lateinit var home: HomeViewModel
        lateinit var permissions: PermisosViewModel
        lateinit var settings: AjustesViewModel
        lateinit var usage: UsoViewModel
        lateinit var limit: LimiteAlcanzadoViewModel

        composeRule.runOnUiThread {
            home = HomeViewModel(
                object : AppCatalogRepository {
                    override suspend fun getLaunchableApps(): List<AppShortcut> = emptyList()
                    override suspend fun launchApp(packageName: String) = Unit
                    override fun registerPackageChangeListener(onPackagesChanged: () -> Unit) =
                        AutoCloseable {}
                },
                DefaultLauncherManager(composeRule.activity),
            )
            permissions = PermisosViewModel(object : CapabilityRepository {
                override fun getCapabilities(): List<EstadoPermiso> = emptyList()
                override fun getGrantAction(id: CapabilityId): CapabilityGrantAction? = null
            })
            val preferences = object : PreferencesRepository {
                override val preferences = MutableStateFlow(PreferenciasUsuario())
                override suspend fun update(preference: Preferencia, value: PreferenciaValor) {
                    preferences.value = preferences.value.actualizada(preference, value)
                }
                override suspend fun clear() {
                    preferences.value = PreferenciasUsuario()
                }
            }
            settings = AjustesViewModel(
                preferencesRepository = preferences,
                deletionCoordinator = LocalDataDeletionCoordinator(
                    listOf(
                        EmptyLocalDataEraser(LocalDataCategory.History),
                        EmptyLocalDataEraser(LocalDataCategory.Limits),
                        EmptyLocalDataEraser(LocalDataCategory.Schedules),
                        EmptyLocalDataEraser(LocalDataCategory.CalendarCompletions),
                        EmptyLocalDataEraser(LocalDataCategory.CloudRanking),
                        PreferencesLocalDataEraser(preferences),
                    ),
                ),
                limitsRepository = limitsRepository,
            )
            usage = UsoViewModel(usoRepository = null)
            limit = LimiteAlcanzadoViewModel(repository = null)
            composeRule.activity.viewModelStore.put("home-limit-home", home)
            composeRule.activity.viewModelStore.put("home-limit-permissions", permissions)
            composeRule.activity.viewModelStore.put("home-limit-settings", settings)
            composeRule.activity.viewModelStore.put("home-limit-usage", usage)
            composeRule.activity.viewModelStore.put("home-limit-limit", limit)
        }
        composeRule.setContent {
            LauncherTheme {
                AppNavigation(
                    homeViewModel = home,
                    permissionsViewModel = permissions,
                    settingsViewModel = settings,
                    usageViewModel = usage,
                    focusViewModel = ModoFocusViewModel(repository = null),
                    limitViewModel = limit,
                    calendarViewModel = com.launcher.antiadiccion.presentation.calendar.CalendarioViewModel(
                        object : com.launcher.antiadiccion.data.calendar.CalendarioRepository {
                            override suspend fun cargarSemana(referenceDate: java.time.LocalDate) =
                                com.launcher.antiadiccion.data.calendar.ResultadoCargaCalendario.Error

                            override suspend fun alternarHecha(
                                identidad: com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario,
                            ) = com.launcher.antiadiccion.data.calendar.ResultadoToggleCalendario.Error

                            override suspend fun contarCompletadas() = 0
                        },
                    ),
                    amigosViewModel = AmigosViewModel(
                        FakeRankingRepository(),
                    ),
                    onRequestDefaultLauncher = {},
                )
            }
        }

        var interactions = 0
        composeRule.onNodeWithText("Ajustes").performClick()
        interactions++
        composeRule.waitUntil(10_000) {
            val state = settings.uiState.value as? com.launcher.antiadiccion.presentation.settings.AjustesUiState.Data
            state?.appsRestantes?.any { it.packageName == apps.last().packageName } == true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("show-more-apps").assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick) { onClick -> assertTrue(onClick()) }
        interactions++
        composeRule.waitUntil(10_000) {
            (settings.uiState.value as? com.launcher.antiadiccion.presentation.settings.AjustesUiState.Data)
                ?.verMasAppsExpandido == true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("App 5").performScrollTo().assertIsDisplayed()
        val slider = composeRule.onNodeWithTag("app-limit-slider-com.example.app5").performScrollTo()
        val sliderSize = slider.fetchSemanticsNode().size
        slider.performTouchInput {
            click(Offset(x = sliderSize.width * 0.75f, y = sliderSize.height / 2f))
        }
        interactions++

        composeRule.waitUntil(10_000) { savedPosition.get() != null }
        assertTrue(interactions <= 3)
        val committedPosition = requireNotNull(savedPosition.get())
        assertTrue(committedPosition in 0.65f..0.85f)
    }
}
