package cl.mesatech.solicitudes.repository;

import cl.mesatech.solicitudes.entity.HistorialEstadoSolicitud;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface HistorialEstadoSolicitudRepository extends JpaRepository<HistorialEstadoSolicitud, UUID> {
    List<HistorialEstadoSolicitud> findBySolicitudIdOrderByFechaProcesamientoDesc(Long solicitudId);
}
