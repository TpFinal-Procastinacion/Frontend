package com.launcher.antiadiccion.domain.account;

import java.util.concurrent.CompletionStage;

public interface PerfilRepository {
    interface ProfileObserver {
        /** {@code perfil} nulo si todavía no existe; {@code error} no nulo si falló la lectura. */
        void onProfile(Perfil perfil, AccountError error);
    }

    Subscription observeOwnProfile(String uid, ProfileObserver observer);

    CompletionStage<Availability> checkUsername(String username);

    /** Crea perfil, perfil público y reserva de username en una única transacción. */
    CompletionStage<OperationResult> createProfileAndReserve(String uid, RegistrationDraft draft);

    CompletionStage<OperationResult> markDeleting(String uid);

    CompletionStage<OperationResult> deleteOwnProfileAndReservation(String uid);
}
