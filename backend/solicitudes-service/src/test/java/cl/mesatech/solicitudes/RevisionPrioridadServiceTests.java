package cl.mesatech.solicitudes;

import cl.mesatech.solicitudes.entity.RevisionPrioridad.Resultado;
import cl.mesatech.solicitudes.kafka.dto.PrioridadNombreCambiadoEvent;
import cl.mesatech.solicitudes.repository.RevisionPrioridadRepository;
import cl.mesatech.solicitudes.service.RevisionPrioridadService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class RevisionPrioridadServiceTests {
    @Autowired RevisionPrioridadRepository repository;
    @Autowired RevisionPrioridadService service;

    @AfterEach void limpiar() { repository.deleteAll(); }

    @Test void cambioSustantivoRequiereRevisionYEsIdempotente() {
        var evento = evento("Alta", "Alta Operacional");
        assertEquals(Resultado.REQUIERE_REVISION, service.procesar(evento).resultadoRevision());
        assertTrue(service.procesar(evento).duplicado());
        assertEquals(1L, repository.count());
    }

    @Test void cambioSoloDeMayusculasNoRequiereRevision() {
        var evento = evento("Alta", "ALTA");
        assertEquals(Resultado.SOLO_CORRECCION_FORMATO, service.procesar(evento).resultadoRevision());
    }

    @Test void correccionDeEspaciosNoRequiereRevision() {
        var evento = evento("Alta Operacional", "alta   operacional");
        assertEquals(Resultado.SOLO_CORRECCION_FORMATO, service.procesar(evento).resultadoRevision());
    }

    private PrioridadNombreCambiadoEvent evento(String anterior, String nuevo) {
        return new PrioridadNombreCambiadoEvent(UUID.randomUUID(), "prioridad.nombre.cambiado",
                Instant.now(), 3L, anterior, nuevo);
    }
}
