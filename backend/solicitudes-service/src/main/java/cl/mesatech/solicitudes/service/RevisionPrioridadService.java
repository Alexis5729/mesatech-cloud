package cl.mesatech.solicitudes.service;

import cl.mesatech.solicitudes.entity.RevisionPrioridad;
import cl.mesatech.solicitudes.entity.RevisionPrioridad.Resultado;
import cl.mesatech.solicitudes.kafka.dto.PrioridadNombreCambiadoEvent;
import cl.mesatech.solicitudes.repository.RevisionPrioridadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.text.Normalizer;
import java.time.ZoneOffset;
import java.util.Locale;

@Service
public class RevisionPrioridadService {
    private final RevisionPrioridadRepository repository;

    public RevisionPrioridadService(RevisionPrioridadRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ResultadoRevision procesar(PrioridadNombreCambiadoEvent evento) {
        var existente = repository.findById(evento.eventId());
        if (existente.isPresent()) {
            return new ResultadoRevision(true, existente.get().getResultadoRevision());
        }

        // Solo mayusculas, equivalencias Unicode y espacios son diferencias
        // de formato. Una palabra diferente SI requiere revision del catalogo.
        Resultado resultado = normalizar(evento.nombreAnterior()).equals(normalizar(evento.nombreNuevo()))
                ? Resultado.SOLO_CORRECCION_FORMATO
                : Resultado.REQUIERE_REVISION;

        repository.saveAndFlush(new RevisionPrioridad(
                evento.eventId(), evento.prioridadId(), evento.nombreAnterior(), evento.nombreNuevo(),
                resultado, evento.fechaEvento().atOffset(ZoneOffset.UTC)));
        return new ResultadoRevision(false, resultado);
    }

    private static String normalizar(String nombre) {
        String canonico = Normalizer.normalize(nombre, Normalizer.Form.NFC);
        return canonico.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public record ResultadoRevision(boolean duplicado, Resultado resultadoRevision) { }
}
