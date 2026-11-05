package com.launcher.antiadiccion.data.account;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.launcher.antiadiccion.domain.account.AccountError;
import com.launcher.antiadiccion.domain.account.AuthRepository;
import com.launcher.antiadiccion.domain.account.AuthSession;
import com.launcher.antiadiccion.domain.account.OperationResult;
import com.launcher.antiadiccion.domain.account.Secret;
import com.launcher.antiadiccion.domain.account.Subscription;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

/** Único punto que conoce Firebase Authentication; la UI y el dominio nunca lo importan. */
public final class FirebaseAuthRepository implements AuthRepository {
    private final Supplier<FirebaseAuth> authSupplier;

    public FirebaseAuthRepository(Supplier<FirebaseAuth> authSupplier) {
        this.authSupplier = authSupplier;
    }

    @Override
    public Subscription observeSession(SessionObserver observer) {
        FirebaseAuth auth;
        try {
            auth = authSupplier.get();
        } catch (RuntimeException unconfigured) {
            observer.onSession(AuthSession.NONE);
            return Subscription.NOOP;
        }
        FirebaseAuth.AuthStateListener listener =
                changed -> observer.onSession(toSession(changed.getCurrentUser()));
        auth.addAuthStateListener(listener);
        return () -> auth.removeAuthStateListener(listener);
    }

    @Override
    public AuthSession currentSession() {
        try {
            return toSession(authSupplier.get().getCurrentUser());
        } catch (RuntimeException unconfigured) {
            return AuthSession.NONE;
        }
    }

    @Override
    public CompletionStage<com.launcher.antiadiccion.domain.account.AuthResult> createAccount(
            String email, Secret password) {
        return authenticate(email, password, true);
    }

    @Override
    public CompletionStage<com.launcher.antiadiccion.domain.account.AuthResult> linkLegacyIdentity(
            String email, Secret password) {
        FirebaseUser user;
        try {
            user = authSupplier.get().getCurrentUser();
        } catch (RuntimeException unconfigured) {
            return failedAuth(AccountError.UNEXPECTED);
        }
        if (user == null || !user.isAnonymous()) {
            return failedAuth(AccountError.UNEXPECTED);
        }
        String secret = reveal(password);
        return toFuture(user.linkWithCredential(EmailAuthProvider.getCredential(email.trim(), secret)))
                // El token conserva sign_in_provider=anonymous hasta refrescarlo, y las reglas exigen password.
                .thenCompose(linked -> linked.getUser() == null
                        ? CompletableFuture.completedFuture(linked)
                        : toFuture(linked.getUser().getIdToken(true)).thenApply(token -> linked))
                .handle((result, error) -> toAuthResult(result, error));
    }

    @Override
    public CompletionStage<com.launcher.antiadiccion.domain.account.AuthResult> signIn(
            String email, Secret password) {
        return authenticate(email, password, false);
    }

    private CompletionStage<com.launcher.antiadiccion.domain.account.AuthResult> authenticate(
            String email, Secret password, boolean create) {
        FirebaseAuth auth;
        try {
            auth = authSupplier.get();
        } catch (RuntimeException unconfigured) {
            return failedAuth(AccountError.UNEXPECTED);
        }
        String secret = reveal(password);
        Task<AuthResult> task = create
                ? auth.createUserWithEmailAndPassword(email.trim(), secret)
                : auth.signInWithEmailAndPassword(email.trim(), secret);
        return toFuture(task).handle((result, error) -> toAuthResult(result, error));
    }

    @Override
    public CompletionStage<OperationResult> requestPasswordReset(String email) {
        FirebaseAuth auth;
        try {
            auth = authSupplier.get();
        } catch (RuntimeException unconfigured) {
            return done(OperationResult.failure(AccountError.UNEXPECTED));
        }
        auth.useAppLanguage();
        return toFuture(auth.sendPasswordResetEmail(email.trim())).handle((ignored, error) -> {
            if (error == null) {
                return OperationResult.SUCCESS;
            }
            AccountError mapped = map(error);
            // Cualquier otro fallo (por ejemplo cuenta inexistente) responde igual para no revelar cuentas.
            return mapped == AccountError.OFFLINE || mapped == AccountError.RATE_LIMITED
                    ? OperationResult.failure(mapped)
                    : OperationResult.SUCCESS;
        });
    }

    @Override
    public CompletionStage<OperationResult> signOut() {
        try {
            authSupplier.get().signOut();
        } catch (RuntimeException unconfigured) {
            // Sin Firebase configurado no hay sesión que cerrar.
        }
        return done(OperationResult.SUCCESS);
    }

    @Override
    public CompletionStage<OperationResult> reauthenticate(Secret password) {
        FirebaseUser user = currentUser();
        if (user == null || user.getEmail() == null) {
            return done(OperationResult.failure(AccountError.UNEXPECTED));
        }
        String secret = reveal(password);
        return toFuture(user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), secret)))
                .handle((ignored, error) -> error == null
                        ? OperationResult.SUCCESS
                        : OperationResult.failure(map(error)));
    }

    @Override
    public CompletionStage<OperationResult> deleteCurrentIdentity() {
        FirebaseUser user = currentUser();
        if (user == null) {
            return done(OperationResult.SUCCESS);
        }
        return toFuture(user.delete()).handle((ignored, error) -> error == null
                ? OperationResult.SUCCESS
                : OperationResult.failure(map(error)));
    }

    private FirebaseUser currentUser() {
        try {
            return authSupplier.get().getCurrentUser();
        } catch (RuntimeException unconfigured) {
            return null;
        }
    }

    private static AuthSession toSession(FirebaseUser user) {
        if (user == null) {
            return AuthSession.NONE;
        }
        return new AuthSession(user.getUid(), user.isAnonymous(), false);
    }

    private static com.launcher.antiadiccion.domain.account.AuthResult toAuthResult(
            AuthResult result, Throwable error) {
        if (error != null || result == null || result.getUser() == null) {
            return com.launcher.antiadiccion.domain.account.AuthResult.failure(
                    error == null ? AccountError.UNEXPECTED : map(error));
        }
        return com.launcher.antiadiccion.domain.account.AuthResult.success(result.getUser().getUid());
    }

    static AccountError map(Throwable error) {
        Throwable cause = error instanceof java.util.concurrent.CompletionException && error.getCause() != null
                ? error.getCause()
                : error;
        if (cause instanceof FirebaseNetworkException) {
            return AccountError.OFFLINE;
        }
        if (cause instanceof FirebaseTooManyRequestsException) {
            return AccountError.RATE_LIMITED;
        }
        if (cause instanceof FirebaseAuthRecentLoginRequiredException) {
            return AccountError.REQUIRES_RECENT_LOGIN;
        }
        if (cause instanceof FirebaseAuthInvalidCredentialsException
                || cause instanceof FirebaseAuthInvalidUserException) {
            return AccountError.INVALID_CREDENTIALS;
        }
        if (cause instanceof FirebaseAuthUserCollisionException
                || cause instanceof FirebaseAuthWeakPasswordException) {
            return AccountError.FIELD_INVALID;
        }
        return AccountError.UNEXPECTED;
    }

    private static String reveal(Secret secret) {
        // Firebase solo acepta String: la copia es transitoria y no se registra ni persiste.
        return new String(secret.copy());
    }

    private static CompletionStage<com.launcher.antiadiccion.domain.account.AuthResult> failedAuth(
            AccountError error) {
        return done(com.launcher.antiadiccion.domain.account.AuthResult.failure(error));
    }

    private static <T> CompletionStage<T> done(T value) {
        return CompletableFuture.completedFuture(value);
    }

    static <T> CompletableFuture<T> toFuture(Task<T> task) {
        CompletableFuture<T> future = new CompletableFuture<>();
        task.addOnCompleteListener(completed -> {
            if (completed.isSuccessful()) {
                future.complete(completed.getResult());
            } else {
                future.completeExceptionally(completed.getException() != null
                        ? completed.getException()
                        : new IllegalStateException("Tarea de Firebase fallida"));
            }
        });
        return future;
    }
}
