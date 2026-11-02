package com.launcher.antiadiccion.ui.navigation

import com.launcher.antiadiccion.R

enum class AppDestination(val labelResId: Int, val isBottomNavigationItem: Boolean) {
    Home(R.string.destination_home, isBottomNavigationItem = true),
    Uso(R.string.destination_usage, isBottomNavigationItem = true),
    Amigos(R.string.destination_friends, isBottomNavigationItem = true),
    Ajustes(R.string.destination_settings, isBottomNavigationItem = true),
    ModoFocus(R.string.destination_focus, isBottomNavigationItem = false),
    Calendario(R.string.destination_calendar, isBottomNavigationItem = false),
    Permisos(R.string.permissions_title, isBottomNavigationItem = false),
    LimiteAlcanzado(R.string.limit_title, isBottomNavigationItem = false),
    InicioSesion(R.string.signin_title, isBottomNavigationItem = false),
    Registro(R.string.register_title, isBottomNavigationItem = false),
    RecuperarContrasena(R.string.recover_title, isBottomNavigationItem = false),
}
