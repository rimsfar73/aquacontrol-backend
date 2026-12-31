package com.example.aquacontrol_backend.common.offline;

import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.hibernate.jdbc.Work;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OperacionOfflineLockTest {
    @Test
    void usaBloqueoTransaccionalEnLaConexionDeHibernate() throws Exception {
        EntityManager em = mock(EntityManager.class);
        Session session = mock(Session.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        UUID uuid = UUID.fromString("cac9e716-1138-439a-8db3-aca270039128");

        when(em.isJoinedToTransaction()).thenReturn(true);
        when(em.unwrap(Session.class)).thenReturn(session);
        when(connection.prepareStatement("SELECT pg_advisory_xact_lock(?)"))
                .thenReturn(statement);
        doAnswer(invocation -> {
            invocation.<Work>getArgument(0).execute(connection);
            return null;
        }).when(session).doWork(any(Work.class));

        OperacionOfflineLock.bloquear(em, uuid);

        var orden = inOrder(connection, statement);
        orden.verify(connection).prepareStatement("SELECT pg_advisory_xact_lock(?)");
        orden.verify(statement).setLong(1, OperacionOfflineLock.clave(uuid));
        orden.verify(statement).execute();
        orden.verify(statement).close();
        verify(connection, never()).close();
        verify(connection, never()).commit();
    }

    @Test
    void rechazaBloqueoSinTransaccion() {
        EntityManager em = mock(EntityManager.class);
        when(em.isJoinedToTransaction()).thenReturn(false);
        assertThrows(IllegalStateException.class,
                () -> OperacionOfflineLock.bloquear(em, UUID.randomUUID()));
        verify(em, never()).unwrap(Session.class);
    }

    @Test
    void claveEstableParaElMismoUuid() {
        UUID original = UUID.fromString("cac9e716-1138-439a-8db3-aca270039128");
        assertEquals(OperacionOfflineLock.clave(original),
                OperacionOfflineLock.clave(UUID.fromString(original.toString())));
        assertNotEquals(OperacionOfflineLock.clave(original),
                OperacionOfflineLock.clave(new UUID(
                        original.getMostSignificantBits(),
                        original.getLeastSignificantBits() ^ 1L)));
    }
}
