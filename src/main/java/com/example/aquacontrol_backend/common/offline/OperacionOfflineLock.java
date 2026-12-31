package com.example.aquacontrol_backend.common.offline;

import jakarta.persistence.EntityManager;
import org.hibernate.Session;

import java.util.Objects;
import java.util.UUID;

/**
 * Exclusión mutua PostgreSQL por UUID durante la transacción de creación.
 * La misma clave se utiliza para temperatura y flushing, sin distinguir usuario.
 */
public final class OperacionOfflineLock {
    private OperacionOfflineLock() {}

    static long clave(UUID id) {
        // PostgreSQL admite claves advisory de 64 bits. Una colisión solo
        // serializa dos UUID distintos; el recibo sigue usando el UUID completo.
        return id.getMostSignificantBits() ^ id.getLeastSignificantBits();
    }

    public static void bloquear(EntityManager entityManager, UUID id) {
        Objects.requireNonNull(id, "UUID de operación requerido");
        if (!entityManager.isJoinedToTransaction()) {
            throw new IllegalStateException("El bloqueo requiere una transacción activa");
        }
        // Usa la misma conexión JDBC administrada por Hibernate. El bloqueo
        // se libera automáticamente al commit o rollback, nunca antes.
        entityManager.unwrap(Session.class).doWork(connection -> {
            try (var statement = connection.prepareStatement(
                    "SELECT pg_advisory_xact_lock(?)")) {
                statement.setLong(1, clave(id));
                statement.execute();
            }
        });
    }
}
