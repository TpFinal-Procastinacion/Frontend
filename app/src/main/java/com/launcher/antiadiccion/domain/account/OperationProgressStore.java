package com.launcher.antiadiccion.domain.account;

import java.util.concurrent.CompletionStage;

/** Persistencia local mínima de progreso; la implementación es privada a infraestructura. */
public interface OperationProgressStore {
    CompletionStage<ProgresoOperacion> read(String uid);

    /** UID con una operación pendiente, si existe; permite reanudar sin sesión activa. */
    CompletionStage<ProgresoOperacion> readAny();

    CompletionStage<Void> save(ProgresoOperacion progreso);

    CompletionStage<Void> clear(String uid);
}
