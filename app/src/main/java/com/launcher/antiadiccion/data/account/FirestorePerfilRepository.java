package com.launcher.antiadiccion.data.account;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.launcher.antiadiccion.domain.account.AccountError;
import com.launcher.antiadiccion.domain.account.Availability;
import com.launcher.antiadiccion.domain.account.Genero;
import com.launcher.antiadiccion.domain.account.OperationResult;
import com.launcher.antiadiccion.domain.account.Perfil;
import com.launcher.antiadiccion.domain.account.PerfilRepository;
import com.launcher.antiadiccion.domain.account.RegistrationDraft;
import com.launcher.antiadiccion.domain.account.Subscription;
import com.launcher.antiadiccion.domain.account.Username;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

/** Perfil privado en perfiles/{uid} y reserva única en usernames/{username}. */
public final class FirestorePerfilRepository implements PerfilRepository {
    static final String PERFILES = "perfiles";
    static final String USERNAMES = "usernames";
    static final String ACTIVO = "activo";
    static final String ELIMINANDO = "eliminando";

    private final Supplier<FirebaseFirestore> databaseSupplier;

    public FirestorePerfilRepository(Supplier<FirebaseFirestore> databaseSupplier) {
        this.databaseSupplier = databaseSupplier;
    }

    @Override
    public Subscription observeOwnProfile(String uid, ProfileObserver observer) {
        FirebaseFirestore database;
        try {
            database = databaseSupplier.get();
        } catch (RuntimeException unconfigured) {
            observer.onProfile(null, AccountError.UNEXPECTED);
            return Subscription.NOOP;
        }
        ListenerRegistration registration = database.collection(PERFILES).document(uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        observer.onProfile(null, mapFirestore(error));
                    } else {
                        observer.onProfile(parse(snapshot), null);
                    }
                });
        return registration::remove;
    }

    @Override
    public CompletionStage<Availability> checkUsername(String username) {
        String canonical = Username.normalizar(username);
        FirebaseFirestore database;
        try {
            database = databaseSupplier.get();
        } catch (RuntimeException unconfigured) {
            return done(Availability.UNKNOWN);
        }
        return FirebaseAuthRepository.toFuture(database.collection(USERNAMES).document(canonical).get())
                .handle((snapshot, error) -> {
                    if (error != null || snapshot == null) {
                        // Sin sesión la lectura no está permitida: se confirma al registrar.
                        return Availability.UNKNOWN;
                    }
                    return snapshot.exists() ? Availability.UNAVAILABLE : Availability.AVAILABLE;
                });
    }

    @Override
    public CompletionStage<OperationResult> createProfileAndReserve(
            String uid, RegistrationDraft draft) {
        FirebaseFirestore database;
        try {
            database = databaseSupplier.get();
        } catch (RuntimeException unconfigured) {
            return done(OperationResult.failure(AccountError.UNEXPECTED));
        }
        String username = Username.normalizar(draft.username());
        DocumentReference reservation = database.collection(USERNAMES).document(username);
        DocumentReference profile = database.collection(PERFILES).document(uid);
        Map<String, Object> profileData = new HashMap<>();
        profileData.put("uid", uid);
        profileData.put("nombre", draft.nombre().trim());
        profileData.put("apellido", draft.apellido().trim());
        profileData.put("username", username);
        profileData.put("genero", draft.genero().name());
        profileData.put("pais", draft.pais().trim().toUpperCase(java.util.Locale.ROOT));
        profileData.put("fechaNacimiento", draft.fechaNacimiento().toString());
        profileData.put("estado", ACTIVO);
        Map<String, Object> reservationData = new HashMap<>();
        reservationData.put("uid", uid);
        return FirebaseAuthRepository.toFuture(database.runTransaction(transaction -> {
            if (transaction.get(reservation).exists()) {
                throw new FirebaseFirestoreException(
                        "username taken", FirebaseFirestoreException.Code.ALREADY_EXISTS);
            }
            transaction.set(reservation, reservationData);
            transaction.set(profile, profileData);
            return null;
        })).handle((ignored, error) -> error == null
                ? OperationResult.SUCCESS
                : OperationResult.failure(mapFirestore(error)));
    }

    @Override
    public CompletionStage<OperationResult> markDeleting(String uid) {
        FirebaseFirestore database;
        try {
            database = databaseSupplier.get();
        } catch (RuntimeException unconfigured) {
            return done(OperationResult.failure(AccountError.UNEXPECTED));
        }
        return FirebaseAuthRepository.toFuture(
                database.collection(PERFILES).document(uid).update("estado", ELIMINANDO))
                .handle((ignored, error) -> {
                    if (error == null || isNotFound(error)) {
                        return OperationResult.SUCCESS;
                    }
                    return OperationResult.failure(mapFirestore(error));
                });
    }

    @Override
    public CompletionStage<OperationResult> deleteOwnProfileAndReservation(String uid) {
        FirebaseFirestore database;
        try {
            database = databaseSupplier.get();
        } catch (RuntimeException unconfigured) {
            return done(OperationResult.failure(AccountError.UNEXPECTED));
        }
        DocumentReference profile = database.collection(PERFILES).document(uid);
        return FirebaseAuthRepository.toFuture(profile.get()).thenCompose(snapshot -> {
            if (!snapshot.exists()) {
                return done(OperationResult.SUCCESS);
            }
            String username = snapshot.getString("username");
            return FirebaseAuthRepository.toFuture(database.runTransaction(transaction -> {
                if (username != null) {
                    transaction.delete(database.collection(USERNAMES).document(username));
                }
                transaction.delete(profile);
                return null;
            })).handle((ignored, error) -> error == null
                    ? OperationResult.SUCCESS
                    : OperationResult.failure(mapFirestore(error)));
        }).exceptionally(error -> OperationResult.failure(mapFirestore(error)));
    }

    private static Perfil parse(DocumentSnapshot snapshot) {
        if (snapshot == null || !snapshot.exists()) {
            return null;
        }
        try {
            String generoName = snapshot.getString("genero");
            String fecha = snapshot.getString("fechaNacimiento");
            String estado = snapshot.getString("estado");
            return new Perfil(
                    snapshot.getId(),
                    snapshot.getString("nombre"),
                    snapshot.getString("apellido"),
                    snapshot.getString("username"),
                    generoName == null ? Genero.PREFIERO_NO_DECIR : Genero.valueOf(generoName),
                    snapshot.getString("pais"),
                    fecha == null ? null : LocalDate.parse(fecha),
                    ELIMINANDO.equals(estado) ? Perfil.Estado.ELIMINANDO : Perfil.Estado.ACTIVO);
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    private static boolean isNotFound(Throwable error) {
        Throwable cause = unwrap(error);
        return cause instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) cause).getCode()
                        == FirebaseFirestoreException.Code.NOT_FOUND;
    }

    private static AccountError mapFirestore(Throwable error) {
        Throwable cause = unwrap(error);
        if (cause instanceof FirebaseFirestoreException) {
            switch (((FirebaseFirestoreException) cause).getCode()) {
                case ALREADY_EXISTS:
                    return AccountError.USERNAME_UNAVAILABLE;
                case UNAVAILABLE:
                case DEADLINE_EXCEEDED:
                    return AccountError.OFFLINE;
                case PERMISSION_DENIED:
                    return AccountError.PROFILE_INCOMPLETE;
                default:
                    return AccountError.UNEXPECTED;
            }
        }
        return AccountError.UNEXPECTED;
    }

    private static Throwable unwrap(Throwable error) {
        return error instanceof java.util.concurrent.CompletionException && error.getCause() != null
                ? error.getCause()
                : error;
    }

    private static <T> CompletionStage<T> done(T value) {
        return CompletableFuture.completedFuture(value);
    }
}
