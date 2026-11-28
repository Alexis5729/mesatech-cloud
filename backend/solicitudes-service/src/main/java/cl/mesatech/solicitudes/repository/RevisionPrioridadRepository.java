package cl.mesatech.solicitudes.repository;

import cl.mesatech.solicitudes.entity.RevisionPrioridad;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface RevisionPrioridadRepository extends JpaRepository<RevisionPrioridad, UUID> { }
