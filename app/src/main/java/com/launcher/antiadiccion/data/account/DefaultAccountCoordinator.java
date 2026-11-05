package com.launcher.antiadiccion.data.account;

import com.launcher.antiadiccion.domain.account.AccountCoordinator;
import com.launcher.antiadiccion.domain.account.AccountError;
import com.launcher.antiadiccion.domain.account.AuthRepository;
import com.launcher.antiadiccion.domain.account.AuthResult;
import com.launcher.antiadiccion.domain.account.AuthSession;
import com.launcher.antiadiccion.domain.account.Availability;
import com.launcher.antiadiccion.domain.account.OperationProgressStore;
import com.launcher.antiadiccion.domain.account.OperationResult;
import com.launcher.antiadiccion.domain.account.Perfil;
import com.launcher.antiadiccion.domain.account.PerfilRepository;
import com.launcher.antiadiccion.domain.account.ProgresoOperacion;
import com.launcher.antiadiccion.domain.account.ProgresoOperacion.Etapa;
import com.launcher.antiadiccion.domain.account.ProgresoOperacion.Tipo;
import com.launcher.antiadiccion.domain.account.RankingAccountCleanup;
import com.launcher.antiadiccion.domain.account.RegistrationDraft;
import com.launcher.antiadiccion.domain.account.Secret;
import com.launcher.antiadiccion.domain.account.Sesion;
import com.launcher.antiadiccion.domain.account.Subscription;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Orquesta Auth, perfil y limpieza de ranking. No hay transacción entre Auth y Firestore, así que
 * el registro compensa la identidad nueva y la eliminación avanza por etapas idempotentes.
 */
public final class DefaultAccountCoordinator implements AccountCoordinator {
    private static final long PROFILE_WAIT_SECONDS = 10;

    private enum Operacion {
        NINGUNA,
        REGISTRANDO,
        INICIANDO_SESION
    }

    private final AuthRepository auth;
    private final PerfilRepository perfiles;
    private final RankingAccountCleanup cleanup;
    private final OperationProgressStore store;
    private final CopyOnWriteArrayList<AccountObserver> observers = new CopyOnWriteArrayList<>();
    private final Object lock = new Object();

    private Subscription authSubscription;
    private Subscription profileSubscription;
    private String profileUid;
    private Perfil perfil;
    private long generation;
    private ProgresoOperacion progress;
    private boolean needsReauthentication;
    private Operacion operacion = Operacion.NINGUNA;
    private boolean intentionalSignOut;
    private boolean revokedPending;
    private String lastRegisteredUid;
    private Sesion lastSesion = Sesion.SIN_SESION;

    public DefaultAccountCoordinator(
            AuthRepository auth,
            PerfilRepository perfiles,
            RankingAccountCleanup cleanup,
            OperationProgressStore store) {
        this.auth = Objects.requireNonNull(auth);
        this.perfiles = Objects.requireNonNull(perfiles);
        this.cleanup = Objects.requireNonNull(cleanup);
        this.store = Objects.requireNonNull(store);
        this.authSubscription = auth.observeSession(this::onAuthSession);
    }

    @Override
    public Subscription observeAccount(AccountObserver observer) {
        observers.add(observer);
        observer.onSesion(currentSesion());
        return () -> observers.remove(observer);
    }

    @Override
    public Sesion currentSesion() {
        synchronized (lock) {
            return lastSesion;
        }
    }

    @Override
    public CompletionStage<Availability> checkUsername(String username) {
        return perfiles.checkUsername(username);
    }

    @Override
    public CompletionStage<OperationResult> register(
            RegistrationDraft draft, String email, Secret password) {
        synchronized (lock) {
            if (operacion != Operacion.NINGUNA) {
                return done(OperationResult.failure(AccountError.UNEXPECTED));
            }
            if (progress != null) {
                return done(OperationResult.failure(AccountError.DELETION_IN_PROGRESS));
            }
            operacion = Operacion.REGISTRANDO;
            publish();
        }
        AuthSession current = auth.currentSession();
        CompletionStage<OperationResult> flow;
        if (current.hasRegisteredIdentity()) {
            // Identidad registrada sin perfil: se reinicia para no reutilizar un correo distinto.
            flow = auth.signOut().thenCompose(ignored -> createIdentity(email, password, false))
                    .thenCompose(identity -> completeRegistration(identity, draft));
        } else {
            flow = createIdentity(email, password, current.legacyAnonymous())
                    .thenCompose(identity -> completeRegistration(identity, draft));
        }
        return flow.handle((result, error) -> {
            password.clear();
            return result != null ? result : OperationResult.failure(AccountError.UNEXPECTED);
        }).thenApply(result -> {
            finishOperation();
            return result;
        });
    }

    private CompletionStage<Identity> createIdentity(String email, Secret password, boolean legacy) {
        if (legacy) {
            return auth.linkLegacyIdentity(email, password).thenCompose(linked -> {
                if (linked.isSuccess()) {
                    return done(new Identity(linked, true));
                }
                return auth.createAccount(email, password).thenApply(created -> new Identity(created, false));
            });
        }
        return auth.createAccount(email, password).thenApply(created -> new Identity(created, false));
    }

    private CompletionStage<OperationResult> completeRegistration(
            Identity identity, RegistrationDraft draft) {
        if (!identity.result.isSuccess()) {
            return done(OperationResult.failure(identity.result.error()));
        }
        String uid = identity.result.uid();
        return perfiles.createProfileAndReserve(uid, draft).thenCompose(created -> {
            if (created.isSuccess()) {
                // Enlazar una identidad existente no dispara AuthStateListener: se reevalúa la sesión.
                onAuthSession(auth.currentSession());
                return done(created);
            }
            if (identity.linked) {
                return done(created);
            }
            return auth.deleteCurrentIdentity()
                    .thenCompose(deleted -> deleted.isSuccess() ? done(created) : auth.signOut().thenApply(x -> created));
        });
    }

    @Override
    public CompletionStage<OperationResult> signIn(String email, Secret password) {
        synchronized (lock) {
            if (operacion != Operacion.NINGUNA) {
                return done(OperationResult.failure(AccountError.UNEXPECTED));
            }
            operacion = Operacion.INICIANDO_SESION;
            publish();
        }
        AuthSession current = auth.currentSession();
        CompletionStage<OperationResult> flow;
        if (current.legacyAnonymous()) {
            // Se limpia la identidad anónima antes de cambiar de cuenta; si no se puede, no se cambia.
            flow = cleanup.deleteAllMemberships(current.uid()).thenCompose(cleaned ->
                    cleaned.isSuccess() ? authenticate(email, password) : done(cleaned));
        } else {
            flow = authenticate(email, password);
        }
        return flow.handle((result, error) -> {
            password.clear();
            return result != null ? result : OperationResult.failure(AccountError.UNEXPECTED);
        }).thenApply(result -> {
            finishOperation();
            return result;
        });
    }

    private CompletionStage<OperationResult> authenticate(String email, Secret password) {
        return auth.signIn(email, password).thenCompose(signed -> {
            if (!signed.isSuccess()) {
                return done(OperationResult.failure(signed.error()));
            }
            return awaitProfile(signed.uid()).thenCompose(outcome -> {
                if (outcome.error != null) {
                    // Hay sesión pero no se pudo leer el perfil: se mantiene y se informa el motivo.
                    return done(OperationResult.failure(outcome.error));
                }
                if (outcome.perfil == null) {
                    return auth.signOut().thenApply(x -> OperationResult.failure(AccountError.PROFILE_INCOMPLETE));
                }
                if (!outcome.perfil.isActivo()) {
                    return done(OperationResult.failure(AccountError.DELETION_IN_PROGRESS));
                }
                return done(OperationResult.SUCCESS);
            });
        });
    }

    private CompletionStage<ProfileOutcome> awaitProfile(String uid) {
        CompletableFuture<ProfileOutcome> future = new CompletableFuture<>();
        AtomicBoolean answered = new AtomicBoolean(false);
        Subscription[] holder = new Subscription[1];
        Subscription subscription = perfiles.observeOwnProfile(uid, (found, error) -> {
            if (answered.compareAndSet(false, true)) {
                future.complete(new ProfileOutcome(found, error));
            }
        });
        holder[0] = subscription;
        return future.orTimeout(PROFILE_WAIT_SECONDS, TimeUnit.SECONDS)
                .exceptionally(error -> new ProfileOutcome(null, AccountError.OFFLINE))
                .whenComplete((outcome, error) -> holder[0].cancel());
    }

    @Override
    public CompletionStage<OperationResult> requestPasswordReset(String email) {
        return auth.requestPasswordReset(email);
    }

    @Override
    public CompletionStage<OperationResult> signOut() {
        synchronized (lock) {
            intentionalSignOut = true;
        }
        return auth.signOut().thenApply(result -> {
            synchronized (lock) {
                switchProfile(null);
                intentionalSignOut = false;
                publish();
            }
            return result;
        });
    }

    @Override
    public CompletionStage<OperationResult> deleteAccount(Secret password) {
        AuthSession current = auth.currentSession();
        if (!current.hasRegisteredIdentity()) {
            return done(OperationResult.failure(AccountError.UNEXPECTED));
        }
        String uid = current.uid();
        synchronized (lock) {
            if (progress == null || !uid.equals(progress.uid())) {
                progress = new ProgresoOperacion(uid, Tipo.ELIMINACION, Etapa.INICIADA);
            }
            needsReauthentication = false;
            intentionalSignOut = true;
            publish();
        }
        CompletionStage<OperationResult> reauth = password == null
                ? done(OperationResult.SUCCESS)
                : auth.reauthenticate(password);
        return reauth.thenCompose(reauthenticated -> {
            if (!reauthenticated.isSuccess()) {
                return failDeletion(uid, reauthenticated, false);
            }
            return runDeletion(uid);
        }).handle((result, error) -> {
            if (password != null) {
                password.clear();
            }
            return result != null ? result : OperationResult.failure(AccountError.UNEXPECTED);
        });
    }

    @Override
    public CompletionStage<OperationResult> resumeOperation() {
        return store.readAny().thenCompose(saved -> {
            if (saved == null || saved.tipo() != Tipo.ELIMINACION) {
                return done(OperationResult.SUCCESS);
            }
            synchronized (lock) {
                progress = saved;
                publish();
            }
            AuthSession current = auth.currentSession();
            if (!current.hasRegisteredIdentity()) {
                if (saved.etapa() == Etapa.PERFIL_ELIMINADO) {
                    return store.clear(saved.uid()).thenApply(x -> {
                        synchronized (lock) {
                            progress = null;
                            publish();
                        }
                        return OperationResult.SUCCESS;
                    });
                }
                return done(OperationResult.failure(AccountError.DELETION_IN_PROGRESS));
            }
            return runDeletion(saved.uid());
        });
    }

    private CompletionStage<OperationResult> runDeletion(String uid) {
        return stage(uid, Etapa.INICIADA, Etapa.PERFIL_MARCADO, () -> perfiles.markDeleting(uid))
                .thenCompose(r -> r.isSuccess()
                        ? stage(uid, Etapa.PERFIL_MARCADO, Etapa.MEMBRESIAS_ELIMINADAS,
                                () -> cleanup.deleteAllMemberships(uid))
                        : done(r))
                .thenCompose(r -> r.isSuccess()
                        ? stage(uid, Etapa.MEMBRESIAS_ELIMINADAS, Etapa.PERFIL_ELIMINADO,
                                () -> perfiles.deleteOwnProfileAndReservation(uid))
                        : done(r))
                .thenCompose(r -> r.isSuccess()
                        ? auth.deleteCurrentIdentity()
                        : done(r))
                .thenCompose(result -> {
                    if (result.isSuccess()) {
                        return store.clear(uid).thenApply(x -> {
                            synchronized (lock) {
                                progress = null;
                                needsReauthentication = false;
                                intentionalSignOut = false;
                                switchProfile(null);
                                publish();
                            }
                            return result;
                        });
                    }
                    return failDeletion(uid, result, result.error() == AccountError.REQUIRES_RECENT_LOGIN);
                });
    }

    /** Ejecuta una etapa solo si el progreso guardado todavía no la superó. */
    private CompletionStage<OperationResult> stage(
            String uid, Etapa requiredStage, Etapa nextStage,
            java.util.function.Supplier<CompletionStage<OperationResult>> action) {
        ProgresoOperacion current;
        synchronized (lock) {
            current = progress;
        }
        if (current != null && current.etapa().ordinal() >= nextStage.ordinal()) {
            return done(OperationResult.SUCCESS);
        }
        return action.get().thenCompose(result -> {
            if (!result.isSuccess()) {
                return done(result);
            }
            ProgresoOperacion advanced = new ProgresoOperacion(uid, Tipo.ELIMINACION, nextStage);
            return store.save(advanced).thenApply(x -> {
                synchronized (lock) {
                    progress = advanced;
                }
                return result;
            });
        });
    }

    private CompletionStage<OperationResult> failDeletion(
            String uid, OperationResult result, boolean needsReauth) {
        synchronized (lock) {
            ProgresoOperacion current = progress;
            boolean mutated = current != null && current.etapa() != Etapa.INICIADA;
            needsReauthentication = needsReauth;
            if (!mutated) {
                progress = null;
                intentionalSignOut = false;
            }
            publish();
            if (!mutated) {
                return store.clear(uid).thenApply(x -> result);
            }
        }
        return done(result);
    }

    private void finishOperation() {
        synchronized (lock) {
            operacion = Operacion.NINGUNA;
            publish();
        }
    }

    private void onAuthSession(AuthSession session) {
        synchronized (lock) {
            String registeredUid = session.hasRegisteredIdentity() ? session.uid() : null;
            if (registeredUid == null && lastRegisteredUid != null && !intentionalSignOut
                    && operacion == Operacion.NINGUNA && progress == null) {
                revokedPending = true;
            }
            if (session.revoked()) {
                revokedPending = true;
            }
            lastRegisteredUid = registeredUid;
            if (!Objects.equals(registeredUid, profileUid)) {
                switchProfile(registeredUid);
            }
            publish();
        }
    }

    private void switchProfile(String uid) {
        if (profileSubscription != null) {
            profileSubscription.cancel();
            profileSubscription = null;
        }
        generation++;
        perfil = null;
        profileUid = uid;
        if (uid != null) {
            long gen = generation;
            profileSubscription = perfiles.observeOwnProfile(uid, (found, error) -> {
                synchronized (lock) {
                    if (gen != generation) {
                        return;
                    }
                    perfil = found;
                    publish();
                }
            });
        }
    }

    private void publish() {
        Sesion next = derive();
        if (!next.equals(lastSesion)) {
            lastSesion = next;
            for (AccountObserver observer : observers) {
                observer.onSesion(next);
            }
        }
    }

    private Sesion derive() {
        if (operacion != Operacion.NINGUNA) {
            return Sesion.of(Sesion.Estado.AUTENTICANDO);
        }
        AuthSession session = auth.currentSession();
        if (!session.hasRegisteredIdentity()) {
            if (revokedPending) {
                revokedPending = false;
                return Sesion.sinSesionConAviso();
            }
            return Sesion.SIN_SESION;
        }
        if (progress != null && session.uid().equals(progress.uid())
                && progress.tipo() == Tipo.ELIMINACION) {
            return Sesion.of(needsReauthentication
                    ? Sesion.Estado.REQUIERE_REAUTENTICACION
                    : Sesion.Estado.ELIMINANDO);
        }
        if (perfil == null) {
            return Sesion.of(Sesion.Estado.PREPARANDO_PERFIL);
        }
        if (!perfil.isActivo()) {
            return Sesion.of(Sesion.Estado.ELIMINANDO);
        }
        return Sesion.activa(perfil.uid(), perfil.nombre(), perfil.username());
    }

    private static <T> CompletionStage<T> done(T value) {
        return CompletableFuture.completedFuture(value);
    }

    private record Identity(AuthResult result, boolean linked) {
    }

    private static final class ProfileOutcome {
        final Perfil perfil;
        final AccountError error;

        ProfileOutcome(Perfil perfil, AccountError error) {
            this.perfil = perfil;
            this.error = error;
        }
    }
}
