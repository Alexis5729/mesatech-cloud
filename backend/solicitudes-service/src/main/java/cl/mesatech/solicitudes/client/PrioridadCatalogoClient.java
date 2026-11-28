package cl.mesatech.solicitudes.client;

import cl.mesatech.solicitudes.exception.CatalogoNoDisponibleException;
import cl.mesatech.solicitudes.exception.SolicitudInvalidaException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Arrays;

/** Consulta la prioridad por el API de Catalogo; nunca accede a su RDS. */
@Component
public class PrioridadCatalogoClient {

    private final RestClient restClient;

    public PrioridadCatalogoClient(
            @Value("${services.catalogo.base-url}") String baseUrl) {

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public int obtenerNivel(Long prioridadId) {
        if (prioridadId == null || prioridadId <= 0) {
            throw new SolicitudInvalidaException("prioridadId debe ser positivo");
        }

        PrioridadResumen[] prioridades;
        try {
            prioridades = restClient.get()
                    .uri("/v1/catalogo/prioridades")
                    .retrieve()
                    .body(PrioridadResumen[].class);
        } catch (RestClientException ex) {
            throw new CatalogoNoDisponibleException(
                    "No se pudo consultar las prioridades en Catalogo", ex);
        }

        if (prioridades == null) {
            throw new CatalogoNoDisponibleException(
                    "Catalogo devolvio una respuesta vacia");
        }

        return Arrays.stream(prioridades)
                .filter(p -> p != null && prioridadId.equals(p.id()))
                .findFirst()
                .map(p -> {
                    if (p.nivel() == null || p.nivel() <= 0) {
                        throw new CatalogoNoDisponibleException(
                                "Catalogo devolvio un nivel de prioridad invalido");
                    }
                    return p.nivel();
                })
                .orElseThrow(() -> new SolicitudInvalidaException(
                        "La prioridad " + prioridadId + " no existe en Catalogo"));
    }

    private record PrioridadResumen(Long id, String nombre, Integer nivel) {}
}
