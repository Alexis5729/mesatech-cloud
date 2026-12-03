package cl.mesatech.solicitudes.exception;

/** Catálogo no responde o entrega un contrato de prioridades inválido. */
public class CatalogoNoDisponibleException extends RuntimeException {
    public CatalogoNoDisponibleException(String message) {
        super(message);
    }
    public CatalogoNoDisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
