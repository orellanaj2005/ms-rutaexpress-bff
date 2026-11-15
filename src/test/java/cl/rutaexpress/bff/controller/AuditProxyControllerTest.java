package cl.rutaexpress.bff.controller;

import cl.rutaexpress.bff.config.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El timeline que pide el frontend ({@code GET /api/audit/timeline}) llega a la misma ruta de
 * ms-rutaexpress-audit con los filtros que ese servicio entiende, y solo para Admin o Auditor.
 */
@WebMvcTest(AuditProxyController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "TENANT_ID=00000000-0000-0000-0000-000000000000",
        "API_CLIENT_ID=00000000-0000-0000-0000-000000000000",
        "services.audit-url=http://audit-test:8083"
})
class AuditProxyControllerTest {

    private static final String AUDIT_URL = "http://audit-test:8083";
    private static final String PAGE = "{\"content\":[{\"eventId\":\"e1\",\"eventType\":\"AuditAction\"}],\"totalElements\":1}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestTemplate restTemplate;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        server = MockRestServiceServer.bindTo(restTemplate).build();
    }

    @Test
    void timelineWithoutFiltersForwardsToAuditTimeline() throws Exception {
        server.expect(requestTo(AUDIT_URL + "/api/audit/timeline"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(PAGE, MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/audit/timeline").with(jwt().authorities(new SimpleGrantedAuthority("Admin"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].eventId").value("e1"));
        server.verify();
    }

    @Test
    void timelineForwardsOnlyKnownFiltersEncoded() throws Exception {
        server.expect(requestTo(AUDIT_URL
                        + "/api/audit/timeline?actor=ana%20p%C3%A9rez&eventType=AuditAction&shipmentId=42&page=1"))
                .andRespond(withSuccess(PAGE, MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/audit/timeline")
                        .param("actor", "ana pérez")
                        .param("eventType", "AuditAction")
                        .param("shipmentId", "42")
                        .param("from", "")
                        .param("page", "1")
                        .param("noExiste", "x")
                        .with(jwt().authorities(new SimpleGrantedAuthority("Auditor"))))
                .andExpect(status().isOk());
        server.verify();
    }

    @Test
    void operadorCannotReadTimeline() throws Exception {
        mockMvc.perform(get("/api/audit/timeline").with(jwt().authorities(new SimpleGrantedAuthority("Operador"))))
                .andExpect(status().isForbidden());
    }
}
