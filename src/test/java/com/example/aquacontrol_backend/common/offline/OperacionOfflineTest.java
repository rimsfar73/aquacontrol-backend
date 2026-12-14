package com.example.aquacontrol_backend.common.offline;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class OperacionOfflineTest {
    @Test void mismoUsuarioTipoYDatosRecuperanMismoId() {
        String h=OperacionOffline.huella(1L, 21.5, "lectura");
        var r=new OperacionOffline(UUID.randomUUID(),"operario","TEMPERATURA",h,41L);
        assertEquals(41L,r.validar("operario","TEMPERATURA",h));
        assertThrows(ResponseStatusException.class,()->r.validar("otro","TEMPERATURA",h));
        assertThrows(ResponseStatusException.class,()->r.validar("operario","FLUSHING",h));
        assertThrows(ResponseStatusException.class,()->r.validar("operario","TEMPERATURA",OperacionOffline.huella(1L,22.5,"lectura")));
    }
    @Test void huellasNoConfundenCamposONulos() {
        assertNotEquals(OperacionOffline.huella("ab","c"),OperacionOffline.huella("a","bc"));
        assertNotEquals(OperacionOffline.huella((Object)null),OperacionOffline.huella("null"));
    }
}
