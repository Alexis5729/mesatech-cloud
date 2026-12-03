package cl.mesatech.solicitudes;

import cl.mesatech.solicitudes.entity.EstadoSolicitud;
import cl.mesatech.solicitudes.entity.HistorialEstadoSolicitud.ResultadoAtencion;
import cl.mesatech.solicitudes.entity.Solicitud;
import cl.mesatech.solicitudes.kafka.dto.SolicitudEstadoCambiadoEvent;
import cl.mesatech.solicitudes.repository.HistorialEstadoSolicitudRepository;
import cl.mesatech.solicitudes.repository.SolicitudRepository;
import cl.mesatech.solicitudes.service.HistorialEstadoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class HistorialEstadoServiceTests {

    @Autowired private SolicitudRepository solicitudes;
    @Autowired private HistorialEstadoSolicitudRepository historiales;
    @Autowired private HistorialEstadoService service;

    @AfterEach
    void limpiar() {
        historiales.deleteAll();
        solicitudes.deleteAll();
    }

    @Test
    void cambiosValidosRegistranAmbosResultadosYPreservanIdempotencia() {
        Solicitud solicitud = solicitudes.saveAndFlush(new Solicitud(
                "Prueba de seguimiento", "Descripcion de prueba", 1L, 3L, "test"));
        Long id = solicitud.getId();
        var a = evento(id, EstadoSolicitud.CREADA, EstadoSolicitud.ASIGNADA);
        var b = evento(id, EstadoSolicitud.EN_PROCESO, EstadoSolicitud.RESUELTA);

        assertEquals(ResultadoAtencion.EN_SEGUIMIENTO, service.procesar(a).resultadoAtencion());
        assertEquals(ResultadoAtencion.FUERA_DE_ATENCION, service.procesar(b).resultadoAtencion());
        assertTrue(service.procesar(a).duplicado());
        assertTrue(historiales.existsById(a.eventId()));
        assertTrue(historiales.existsById(b.eventId()));
    }

    @Test
    void transicionInvalidaNoCreaHistorial() {
        Solicitud solicitud = solicitudes.saveAndFlush(new Solicitud(
                "Otra prueba", "Descripcion de prueba", 1L, 3L, "test"));
        var invalido = evento(solicitud.getId(), EstadoSolicitud.CREADA, EstadoSolicitud.RESUELTA);
        assertThrows(IllegalArgumentException.class, () -> service.procesar(invalido));
        assertFalse(historiales.existsById(invalido.eventId()));
    }

    private SolicitudEstadoCambiadoEvent evento(Long id, EstadoSolicitud anterior, EstadoSolicitud nuevo) {
        return new SolicitudEstadoCambiadoEvent(UUID.randomUUID(), "solicitud.estado.cambiado",
                Instant.now(), id, anterior, nuevo);
    }
}
