package com.launcher.antiadiccion.presentation.account

/** ViewModels de cuenta que consume la navegación; opcional para pantallas y pruebas sin cuenta. */
class AccountViewModels(
    val inicioSesion: InicioSesionViewModel,
    val registro: RegistroViewModel,
    val recuperar: RecuperarContrasenaViewModel,
    val cuenta: CuentaViewModel,
    val sesion: AccountSessionObserver,
)
