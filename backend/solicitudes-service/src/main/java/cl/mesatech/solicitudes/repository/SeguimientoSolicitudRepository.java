
package cl.mesatech.solicitudes.repository;

import cl.mesatech.solicitudes.entity.SeguimientoSolicitud;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SeguimientoSolicitudRepository
        extends JpaRepository<SeguimientoSolicitud, UUID> {

    List<SeguimientoSolicitud>
        findBySolicitudIdOrderByFechaProcesamientoDesc(Long solicitudId);
}
