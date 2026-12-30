package com.example.aquacontrol_backend.config;

import com.example.aquacontrol_backend.usuario.entity.Rol;
import com.example.aquacontrol_backend.usuario.entity.UsuarioEntity;
import com.example.aquacontrol_backend.usuario.repository.UsuarioRepository;
import com.example.aquacontrol_backend.usuario.service.GestionUsuariosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
@ConditionalOnProperty(prefix = "aqua.admin.bootstrap", name = "enabled", havingValue = "true")
public class AdminBootstrapConfig {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapConfig.class);

    // Activación explícita por variables de entorno. No se incluyen contraseñas en Git.
    @Bean
    CommandLineRunner provisionarAdmin(UsuarioRepository usuarios, PasswordEncoder encoder,
                                      TransactionTemplate tx,
                                      @Value("${aqua.admin.bootstrap.username:admin.ariztia}") String username,
                                      @Value("${aqua.admin.bootstrap.password:}") String password) {
        return args -> tx.executeWithoutResult(status -> {
            if (!username.matches("[a-z0-9._-]{3,80}"))
                throw new IllegalStateException("Username ADMIN inválido");
            var existente = usuarios.findByUsername(username);
            if (existente.isPresent()) {
                if (existente.get().getRol() != Rol.ADMIN || !existente.get().isActivo())
                    throw new IllegalStateException("Cuenta de bootstrap existente no es ADMIN activo");
                log.info("Cuenta ADMIN existente: no se modifica");
                return;
            }
            GestionUsuariosService.validarPasswordNueva(password);
            UsuarioEntity admin = new UsuarioEntity(username, encoder.encode(password), Rol.ADMIN);
            admin.actualizarDatos("Administrador Ariztía", Rol.ADMIN, true);
            usuarios.save(admin);
            log.info("Cuenta ADMIN provisionada");
        });
    }
}
