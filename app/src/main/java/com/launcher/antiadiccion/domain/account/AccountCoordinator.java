package com.launcher.antiadiccion.domain.account;

import java.util.concurrent.CompletionStage;

/** Orquesta Auth, perfil y ranking sin exponer ningún SDK. */
public interface AccountCoordinator {
    interface AccountObserver {
        void onSesion(Sesion sesion);
    }

    Subscription observeAccount(AccountObserver observer);

    Sesion currentSesion();

    /** La confirmación de contraseña se valida antes y nunca llega aquí. */
    CompletionStage<OperationResult> register(
            RegistrationDraft draft, String email, Secret password);

    CompletionStage<Availability> checkUsername(String username);

    CompletionStage<OperationResult> signIn(String email, Secret password);

    CompletionStage<OperationResult> requestPasswordReset(String email);

    CompletionStage<OperationResult> signOut();

    /** {@code password} puede ser nula; si Auth exige acceso reciente se devuelve REQUIRES_RECENT_LOGIN. */
    CompletionStage<OperationResult> deleteAccount(Secret password);

    /** Reanuda una eliminación interrumpida cuando hay red. */
    CompletionStage<OperationResult> resumeOperation();
}
