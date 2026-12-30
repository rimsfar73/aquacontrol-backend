package com.example.aquacontrol_backend.usuario.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "usuario",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_usuario_username",
                columnNames = "username"
        )
)
public class UsuarioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String username;

    @Column(
            name = "password_hash",
            nullable = false,
            length = 100
    )
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    // Los datos anteriores a v5.2 conservan fechas desconocidas (null).
    @Column(length = 120)
    private String nombre;

    @Column(name = "fecha_creacion")
    private Instant fechaCreacion;

    @Column(name = "ultimo_acceso")
    private Instant ultimoAcceso;

    @Column(name = "version_sesion", nullable = false)
    private long versionSesion;

    @PrePersist
    void inicializarFecha() {
        if (fechaCreacion == null) fechaCreacion = Instant.now();
    }

    protected UsuarioEntity() {
    }

    public UsuarioEntity(
            String username,
            String passwordHash,
            Rol rol
    ) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.activo = true;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Rol getRol() {
        return rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public String getNombre() { return nombre; }
    public Instant getFechaCreacion() { return fechaCreacion; }
    public Instant getUltimoAcceso() { return ultimoAcceso; }
    public long getVersionSesion() { return versionSesion; }

    public void actualizarDatos(String nombre, Rol rol, boolean activo) {
        if (this.rol != rol || this.activo != activo) revocarSesiones();
        this.nombre = nombre;
        this.rol = rol;
        this.activo = activo;
    }

    public void cambiarPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
        revocarSesiones();
    }

    public void registrarAcceso(Instant fecha) {
        this.ultimoAcceso = fecha;
    }

    public void desactivar() {
        if (activo) {
            activo = false;
            revocarSesiones();
        }
    }

    private void revocarSesiones() {
        versionSesion = Math.incrementExact(versionSesion);
    }
}
