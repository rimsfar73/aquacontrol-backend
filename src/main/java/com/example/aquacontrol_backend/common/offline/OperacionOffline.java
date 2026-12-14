package com.example.aquacontrol_backend.common.offline;

import jakarta.persistence.*;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Receipt retained after business-record deletion; UUID unique across both types. */
@Entity
@Table(name="operacion_offline")
public class OperacionOffline {
    @Id private UUID id;
    @Column(nullable=false) private String usuario;
    @Column(nullable=false, length=32) private String tipo;
    @Column(nullable=false, length=64) private String huella;
    @Column(nullable=false) private Long registroId;
    protected OperacionOffline() {}
    public OperacionOffline(UUID id,String usuario,String tipo,String huella,Long registroId) {
        this.id=id; this.usuario=usuario; this.tipo=tipo; this.huella=huella; this.registroId=registroId;
    }
    public Long validar(String usuario,String tipo,String huella) {
        if (!Objects.equals(this.usuario,usuario) || !Objects.equals(this.tipo,tipo) || !Objects.equals(this.huella,huella)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Identificador de operación en conflicto");
        }
        return registroId;
    }
    public static String huella(Object... campos) {
        try {
            var digest=MessageDigest.getInstance("SHA-256");
            for (Object campo:campos) {
                if(campo==null) { digest.update((byte)0); continue; }
                digest.update((byte)1);
                byte[] bytes=campo.toString().getBytes(StandardCharsets.UTF_8);
                digest.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.length).array());
                digest.update(bytes);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
