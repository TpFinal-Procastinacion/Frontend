package com.launcher.antiadiccion.domain.account;

import java.util.concurrent.CompletionStage;

/** Elimina todas las membresías de ranking de un UID, también las de otros teléfonos. */
public interface RankingAccountCleanup {
    CompletionStage<OperationResult> deleteAllMemberships(String uid);
}
