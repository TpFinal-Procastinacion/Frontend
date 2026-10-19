# Contrato: esquema y reglas de Firestore

**Aprobación de contrato**: frontend y backend aprobaron conjuntamente este contrato y el de pantalla el 2026-10-14, según confirmación del usuario. Los nombres personales no se registraron.

## Esquema

```text
grupos/{codigo}                       creadoEn: timestamp, cantidadMiembros: int
grupos/{codigo}/miembros/{uid}        alias: string(2..20)
                                      tiempoUsoMs: int|null (>=0)
                                      tareasCompletadas: int|null (>=0)
                                      rachaDias: int|null (>=0)
                                      fecha: string yyyy-MM-dd
                                      actualizadoEn: timestamp
                                      expiraEn: timestamp   (TTL)
```

Ningún otro campo está permitido (SC-AMI-01). Configurar política TTL de Firestore sobre `expiraEn` en `miembros`.

## Reglas (descriptivas; el archivo se versiona en `firebase/firestore.rules`)

```text
match /grupos/{codigo} {
  allow get: if request.auth != null;                 // unirse por código
  allow list: if false;                               // sin directorio
  allow create: if request.auth != null && codigo.matches('[A-HJ-KM-NP-Z2-9]{10}');
  allow update: if esMiembro(codigo) && cambioSoloContador();

  match /miembros/{uid} {
    allow read: if request.auth != null && esMiembro(codigo);
    allow create, update: if request.auth.uid == uid
        && request.resource.data.keys().hasOnly(
             ['alias','tiempoUsoMs','tareasCompletadas','rachaDias','fecha','actualizadoEn','expiraEn'])
        && alias_valido && valores_enteros_nulables_no_negativos && existeGrupo(codigo);
    allow delete: if request.auth.uid == uid;
  }
}
function esMiembro(codigo) { return exists(/databases/$(database)/documents/grupos/$(codigo)/miembros/$(request.auth.uid)); }
```

Notas: `cantidadMiembros` se mantiene con transacción cliente (tope de 20 de mejor esfuerzo). No se habilita `collectionGroup('miembros')`: el cliente borra usando `gruposUnidos` local.

## Casos que las pruebas con emulador deben cubrir

1. Un usuario no puede escribir el documento de otro miembro.
2. Un no miembro no puede leer `miembros` ni listar `grupos`.
3. Escribir un campo extra (p. ej. `usoPorApp`) es rechazado.
4. Valores negativos o alias fuera de rango son rechazados.
5. Tras `delete` del propio miembro, un amigo ya no lo lee (SC-AMI-02).
6. Un usuario sin sesión es rechazado en todo.
