package cl.mesatech.solicitudes.service;

import cl.mesatech.solicitudes.client.PrioridadCatalogoClient;
import cl.mesatech.solicitudes.kafka.dto.SolicitudCreadaEvent;
import cl.mesatech.solicitudes.kafka.dto.SolicitudEstadoCambiadoEvent;
import cl.mesatech.solicitudes.kafka.producer.SolicitudEstadoCambiadoProducer;
import cl.mesatech.solicitudes.kafka.producer.SolicitudCreadaProducer;
import cl.mesatech.solicitudes.dto.ActualizarEstadoRequest;
import cl.mesatech.solicitudes.dto.CrearSolicitudRequest;
import cl.mesatech.solicitudes.dto.SolicitudResponse;
import cl.mesatech.solicitudes.dto.SolicitudV2Response;
import cl.mesatech.solicitudes.entity.EstadoSolicitud;
import cl.mesatech.solicitudes.entity.Solicitud;
import cl.mesatech.solicitudes.exception.SolicitudInvalidaException;
import cl.mesatech.solicitudes.exception.SolicitudNoEncontradaException;
import cl.mesatech.solicitudes.exception.TransicionEstadoInvalidaException;
import cl.mesatech.solicitudes.repository.CategoriaLocalRepository;
import cl.mesatech.solicitudes.repository.SolicitudRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

// Contiene la lógica del negocio; el controlador solo recibe y devuelve datos HTTP.
@Service
@Transactional(readOnly = true)
public class SolicitudService {

    private static final Logger log = LoggerFactory.getLogger(SolicitudService.class);

    private final SolicitudRepository solicitudRepository;
    private final CategoriaLocalRepository categoriaLocalRepository;
    private final PrioridadCatalogoClient prioridadCatalogoClient;
    private final SolicitudCreadaProducer solicitudCreadaProducer;
    private final SolicitudEstadoCambiadoProducer solicitudEstadoCambiadoProducer;

    public SolicitudService(
            SolicitudRepository solicitudRepository,
            CategoriaLocalRepository categoriaLocalRepository,
            PrioridadCatalogoClient prioridadCatalogoClient,
            SolicitudCreadaProducer solicitudCreadaProducer,
            SolicitudEstadoCambiadoProducer solicitudEstadoCambiadoProducer) {
        this.solicitudRepository = solicitudRepository;
        this.categoriaLocalRepository = categoriaLocalRepository;
        this.prioridadCatalogoClient = prioridadCatalogoClient;
        this.solicitudCreadaProducer = solicitudCreadaProducer;
        this.solicitudEstadoCambiadoProducer = solicitudEstadoCambiadoProducer;
    }

    @Transactional
    public SolicitudResponse crear(CrearSolicitudRequest request, String usuarioId) {
        String usuarioNormalizado = validarUsuario(usuarioId);

        if (!categoriaLocalRepository.existsById(request.categoriaId())) {
            throw new SolicitudInvalidaException(
                    "La categoría " + request.categoriaId()
                            + " no existe en el catálogo local de Solicitudes"
            );
        }

        // Resolucion por API: nunca se consulta el RDS propietario de Catalogo.
        // Si la prioridad no existe o Catalogo no responde, no creamos la solicitud.
        int nivelPrioridad = prioridadCatalogoClient.obtenerNivel(request.prioridadId());

        Solicitud solicitud = new Solicitud(
                request.titulo().trim(),
                request.descripcion().trim(),
                request.categoriaId(),
                request.prioridadId(),
                usuarioNormalizado
        );

        Solicitud guardada = solicitudRepository.saveAndFlush(solicitud);

        SolicitudCreadaEvent evento = new SolicitudCreadaEvent(
                UUID.randomUUID(),
                "solicitud.creada",
                Instant.now(),
                guardada.getId(),
                guardada.getCategoriaId(),
                guardada.getPrioridadId(),
                nivelPrioridad
        );

        // Esperar el COMMIT: el consumidor de Kafka no debe buscar una fila
        // que todavia no es visible desde su propia transaccion.
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("No hay transaccion activa para publicar el evento");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    solicitudCreadaProducer.publicar(evento);
                } catch (RuntimeException ex) {
                    // La BD ya confirmo la transaccion. No ocultar el fallo en logs.
                    log.error("KAFKA_PUBLICACION_INMEDIATA_FALLIDA eventId={} solicitudId={}",
                            evento.eventId(), evento.solicitudId(), ex);
                }
            }
        });

        return convertir(guardada);
    }

    public List<SolicitudResponse> listarTodas() {
        // El orden descendente entrega primero las solicitudes más recientes.
        return solicitudRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaCreacion")).stream()
                .map(this::convertir)
                .toList();
    }

    public List<SolicitudV2Response> listarTodasV2() {
        // V2 reutiliza la misma persistencia y solo amplía la representación de salida.
        return solicitudRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaCreacion")).stream()
                .map(this::convertirV2)
                .toList();
    }

    public List<SolicitudResponse> listarDelUsuario(String usuarioId) {
        String usuarioNormalizado = validarUsuario(usuarioId);
        return solicitudRepository
                .findByUsuarioSolicitanteOrderByFechaCreacionDesc(usuarioNormalizado)
                .stream()
                .map(this::convertir)
                .toList();
    }

    @Transactional
    public SolicitudResponse actualizarEstado(Long id, ActualizarEstadoRequest request) {
        Solicitud solicitud = solicitudRepository.findById(id)
                .orElseThrow(() -> new SolicitudNoEncontradaException(id));

        EstadoSolicitud nuevoEstado = request.estado();

        // Esta validación garantiza, entre otras reglas, que CREADA no pueda pasar directo a RESUELTA.
        if (!solicitud.getEstado().puedeCambiarA(nuevoEstado)) {
            throw new TransicionEstadoInvalidaException(solicitud.getEstado(), nuevoEstado);
        }

        EstadoSolicitud estadoAnterior = solicitud.getEstado();
        solicitud.cambiarEstado(nuevoEstado);
        Solicitud guardada = solicitudRepository.saveAndFlush(solicitud);

        SolicitudEstadoCambiadoEvent evento = new SolicitudEstadoCambiadoEvent(
                UUID.randomUUID(), "solicitud.estado.cambiado", Instant.now(),
                guardada.getId(), estadoAnterior, nuevoEstado);

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("No hay transaccion activa para publicar cambio de estado");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    solicitudEstadoCambiadoProducer.publicar(evento);
                } catch (RuntimeException ex) {
                    log.error("KAFKA_PUBLICACION_INMEDIATA_FALLIDA eventId={} solicitudId={}",
                            evento.eventId(), evento.solicitudId(), ex);
                }
            }
        });
        return convertir(guardada);
    }

    private String validarUsuario(String usuarioId) {
        if (usuarioId == null || usuarioId.isBlank()) {
            throw new SolicitudInvalidaException("X-User-Id no puede estar vacío");
        }
        return usuarioId.trim();
    }

    private SolicitudResponse convertir(Solicitud solicitud) {
        return new SolicitudResponse(
                solicitud.getId(),
                solicitud.getTitulo(),
                solicitud.getDescripcion(),
                solicitud.getCategoriaId(),
                solicitud.getPrioridadId(),
                solicitud.getUsuarioSolicitante(),
                solicitud.getEstado(),
                solicitud.getFechaCreacion()
        );
    }

    private SolicitudV2Response convertirV2(Solicitud solicitud) {
        return new SolicitudV2Response(
                solicitud.getId(),
                solicitud.getTitulo(),
                solicitud.getDescripcion(),
                solicitud.getCategoriaId(),
                solicitud.getPrioridadId(),
                solicitud.getUsuarioSolicitante(),
                solicitud.getEstado(),
                solicitud.getFechaCreacion(),
                calcularDiasAbierta(solicitud)
        );
    }

    private long calcularDiasAbierta(Solicitud solicitud) {
        // Como la EP1 no guarda fecha de cierre, se cuentan días calendario desde la creación hasta hoy.
        LocalDate fechaCreacion = solicitud.getFechaCreacion().toLocalDate();
        long dias = ChronoUnit.DAYS.between(fechaCreacion, LocalDate.now(ZoneOffset.UTC));
        return Math.max(dias, 0);
    }
}
