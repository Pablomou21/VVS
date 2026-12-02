package es.udc.paproject.backend.rest.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;

/**
 * Pruebas de unidad (caja negra) de la configuración CORS de SecurityConfig. Las reglas de autorización por rol
 * dependen de la cadena de filtros de Spring Security completa y se prueban en los tests de integración REST
 * (*ControllerIntegrationTest), que tienen la matriz de permisos.
 */
public class SecurityConfigTest {

    private CorsConfiguration cors;

    @BeforeEach
    public void setUp() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/movies/billboard/0");
        cors = new SecurityConfig().corsConfigurationSource().getCorsConfiguration(request);
    }

    // Se admite cualquier origen (frontend en otro puerto)
    @Test
    public void corsAllowsAnyOriginPattern() {
        assertEquals(List.of("*"), cors.getAllowedOriginPatterns());
    }

    // Se admiten credenciales (cabecera Authorization)
    @Test
    public void corsAllowsCredentials() {
        assertTrue(cors.getAllowCredentials());
    }

    // Se admite cualquier método HTTP
    @Test
    public void corsAllowsAnyMethod() {
        assertEquals(List.of("*"), cors.getAllowedMethods());
    }

    // Se admite cualquier cabecera
    @Test
    public void corsAllowsAnyHeader() {
        assertEquals(List.of("*"), cors.getAllowedHeaders());
    }

    // La configuración se aplica a todas las rutas (frontera: una ruta cualquiera de otro controlador)
    @Test
    public void corsAppliesToEveryPath() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/orders/1/deliver");

        assertEquals(cors.getAllowedOriginPatterns(),
            new SecurityConfig().corsConfigurationSource().getCorsConfiguration(request).getAllowedOriginPatterns());
    }

}
