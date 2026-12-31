
package com.example.aquacontrol_backend.temperatura.service;

import com.example.aquacontrol_backend.common.exception.ResourceNotFoundException;
import com.example.aquacontrol_backend.linea.repository.LineaRepository;
import com.example.aquacontrol_backend.temperatura.dto.TemperaturaDTO;
import com.example.aquacontrol_backend.temperatura.entity.TemperaturaEntity;
import com.example.aquacontrol_backend.temperatura.repository.TemperaturaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import com.example.aquacontrol_backend.common.offline.OperacionOfflineLock;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TemperaturaService {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    private final TemperaturaRepository repository;
    private final LineaRepository lineaRepository;

    public TemperaturaService(
            TemperaturaRepository repository,
            LineaRepository lineaRepository
    ) {
        this.repository = repository;
        this.lineaRepository = lineaRepository;
    }

    public List<TemperaturaDTO> listar(Long lineaId) {
        List<TemperaturaEntity> entities = lineaId == null
                ? repository.findAll()
                : repository.findByLineaIdOrderByFechaHoraDesc(lineaId);

        return entities.stream().map(this::toDto).toList();
    }

    public TemperaturaDTO obtener(Long id) {
        return toDto(buscar(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TemperaturaDTO crear(TemperaturaDTO dto) {
        String usuario = null;
        String huella = null;
        if (dto.operacionId() != null) {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
                throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED);
            }
            usuario = auth.getName();
            huella = com.example.aquacontrol_backend.common.offline.OperacionOffline.huella(dto.lineaId(), dto.temperatura(), dto.fechaHora(), dto.observacion());
            // Serializa el UUID hasta commit/rollback, incluso entre instancias.
            OperacionOfflineLock.bloquear(entityManager, dto.operacionId());
            var recibo = entityManager.find(com.example.aquacontrol_backend.common.offline.OperacionOffline.class, dto.operacionId());
            if (recibo != null) {
                Long id = recibo.validar(usuario, "TEMPERATURA", huella);
                return repository.findById(id).map(this::toDto).orElseThrow(() ->
                    new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.GONE, "Registro previamente eliminado"));
            }
        }
        TemperaturaEntity entity = new TemperaturaEntity();
        copiar(dto, entity);
        entity.setOperacionId(dto.operacionId());
        entity.setOperacionUsuario(usuario);
        var guardada = repository.save(entity);
        if (dto.operacionId() != null) {
            entityManager.persist(new com.example.aquacontrol_backend.common.offline.OperacionOffline(
                dto.operacionId(), usuario, "TEMPERATURA", huella, guardada.getId()));
            // Las restricciones únicas se verifican dentro de la misma transacción.
            entityManager.flush();
        }
        return toDto(guardada);
    }

    @Transactional
    public TemperaturaDTO actualizar(Long id, TemperaturaDTO dto) {
        TemperaturaEntity entity = buscar(id);
        copiar(dto, entity);
        return toDto(repository.save(entity));
    }

    @Transactional
    public void eliminar(Long id) {
        TemperaturaEntity entity = buscar(id);
        repository.delete(entity);
    }

    private TemperaturaEntity buscar(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException(
                        "Temperatura no encontrada: " + id
                )
        );
    }

    private void validarLinea(Long lineaId) {
        if (lineaId == null || !lineaRepository.existsById(lineaId)) {
            throw new ResourceNotFoundException(
                    "Línea no encontrada: " + lineaId
            );
        }
    }

    private void copiar(TemperaturaDTO dto, TemperaturaEntity e) {
        validarLinea(dto.lineaId());

        e.setLineaId(dto.lineaId());
        e.setTemperatura(dto.temperatura());
        e.setFechaHora(dto.fechaHora());
        e.setObservacion(dto.observacion());
    }

    private TemperaturaDTO toDto(TemperaturaEntity e) {
        return new TemperaturaDTO(
                e.getId(),
                e.getLineaId(),
                e.getTemperatura(),
                e.getFechaHora(),
                e.getObservacion()
        );
    }
}
