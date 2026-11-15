package cl.rutaexpress.bff.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Proxy del timeline de auditoría: {@code GET /api/audit/timeline} del BFF reenvía a
 * {@code GET /api/audit/timeline} de ms-rutaexpress-audit con los mismos filtros.
 */
@RestController
@RequestMapping("/api/audit")
public class AuditProxyController {

    /** Filtros que acepta AuditController.timeline; cualquier otro parámetro se descarta. */
    static final List<String> TIMELINE_PARAMS =
            List.of("actor", "eventType", "shipmentId", "from", "to", "page", "size");

    private final RestTemplate restTemplate;

    @Value("${services.audit-url}")
    private String auditUrl;

    public AuditProxyController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @GetMapping("/timeline")
    public ResponseEntity<Object> getTimeline(@RequestParam MultiValueMap<String, String> params) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(auditUrl).path("/api/audit/timeline");
        TIMELINE_PARAMS.forEach(name -> {
            String value = params.getFirst(name);
            if (value != null && !value.isBlank()) {
                builder.queryParam(name, value);
            }
        });
        URI target = builder.encode().build().toUri();
        return restTemplate.getForEntity(target, Object.class);
    }
}
