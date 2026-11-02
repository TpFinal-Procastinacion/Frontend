package com.launcher.antiadiccion.domain.account;

public interface AuthRepository {
    interface SessionObserver {
        void onSession(AuthSession session);
    }

    Subscription observeSession(SessionObserver observer);

    AuthSession currentSession();

    java.util.concurrent.CompletionStage<AuthResult> createAccount(String email, Secret password);

    /** Enlaza la identidad anónima de 005 conservando el UID; falla si el enlace no es posible. */
    java.util.concurrent.CompletionStage<AuthResult> linkLegacyIdentity(String email, Secret password);

    java.util.concurrent.CompletionStage<AuthResult> signIn(String email, Secret password);

    java.util.concurrent.CompletionStage<OperationResult> requestPasswordReset(String email);

    java.util.concurrent.CompletionStage<OperationResult> signOut();

    java.util.concurrent.CompletionStage<OperationResult> reauthenticate(Secret password);

    java.util.concurrent.CompletionStage<OperationResult> deleteCurrentIdentity();
}
