package es.udc.paproject.backend.rest.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import io.jsonwebtoken.MalformedJwtException;
import net.jqwik.api.Arbitraries;

/**
 * Pruebas de unidad (caja negra) de JwtFilter. JwtGenerator se sustituye por un mock: se prueba solo la lógica del
 * filtro (lectura de la cabecera Authorization, atributos de la petición, contexto de seguridad y respuesta 401).
 */
@ExtendWith(MockitoExtension.class)
public class JwtFilterTest {

    private static final String TOKEN = "token.valido.firmado";

    @Mock
    private JwtGenerator jwtGenerator;

    private JwtFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain chain;

    @BeforeEach
    public void setUp() {
        filter = new JwtFilter(jwtGenerator);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void filterWithHeader(String authorization) throws Exception {
        if (authorization != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, authorization);
        }
        filter.doFilter(request, response, chain);
    }

    private void filterWithValidToken(Long userId, String role) throws Exception {
        when(jwtGenerator.getInfo(TOKEN)).thenReturn(new JwtInfo(userId, role));
        filterWithHeader("Bearer " + TOKEN);
    }

    // ---------- sin cabecera ----------

    // Partición: sin cabecera Authorization -> la petición continúa (anónima)
    @Test
    public void requestWithoutHeaderContinues() throws Exception {
        filterWithHeader(null);

        assertNotNull(chain.getRequest());
    }

    // Partición: sin cabecera -> no se pone el atributo userId
    @Test
    public void requestWithoutHeaderHasNoUserId() throws Exception {
        filterWithHeader(null);

        assertNull(request.getAttribute("userId"));
    }

    // Partición: sin cabecera -> no se autentica
    @Test
    public void requestWithoutHeaderIsNotAuthenticated() throws Exception {
        filterWithHeader(null);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    // ---------- cabecera sin el prefijo "Bearer " ----------

    // Partición: otro esquema (Basic) -> la petición continúa sin leer el token
    @Test
    public void basicAuthorizationContinues() throws Exception {
        filterWithHeader("Basic dXNlcjpwYXNz");

        assertNotNull(chain.getRequest());
    }

    // Partición: otro esquema -> no se intenta leer el token
    @Test
    public void basicAuthorizationDoesNotReadToken() throws Exception {
        filterWithHeader("Basic dXNlcjpwYXNz");

        verifyNoInteractions(jwtGenerator);
    }

    // Valor frontera: "Bearer" sin espacio final -> no tiene el prefijo, se trata como petición anónima
    @Test
    public void bearerWithoutSpaceIsIgnored() throws Exception {
        filterWithHeader("Bearer" + TOKEN);

        verifyNoInteractions(jwtGenerator);
    }

    // Partición: prefijo en minúsculas -> no se reconoce (la comparación distingue mayúsculas)
    @Test
    public void lowercaseBearerIsIgnored() throws Exception {
        filterWithHeader("bearer " + TOKEN);

        verifyNoInteractions(jwtGenerator);
    }

    // ---------- token válido ----------

    // Partición válida: el token se pasa al generador sin el prefijo
    @Test
    public void validTokenIsReadWithoutPrefix() throws Exception {
        filterWithValidToken(3L, "USER");

        verify(jwtGenerator).getInfo(TOKEN);
    }

    // Partición válida: se pone el atributo userId con el id del token
    @Test
    public void validTokenSetsUserIdAttribute() throws Exception {
        Long userId = Arbitraries.longs().between(1, Long.MAX_VALUE).sample();

        filterWithValidToken(userId, "USER");

        assertEquals(userId, request.getAttribute("userId"));
    }

    // Partición válida: se pone el atributo serviceToken con el token sin prefijo
    @Test
    public void validTokenSetsServiceTokenAttribute() throws Exception {
        filterWithValidToken(3L, "USER");

        assertEquals(TOKEN, request.getAttribute("serviceToken"));
    }

    // Partición válida: rol USER -> autoridad ROLE_USER
    @Test
    public void userTokenGrantsRoleUser() throws Exception {
        filterWithValidToken(3L, "USER");

        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
            .extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER");
    }

    // Partición válida: rol CLERK -> autoridad ROLE_CLERK
    @Test
    public void clerkTokenGrantsRoleClerk() throws Exception {
        filterWithValidToken(3L, "CLERK");

        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
            .extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_CLERK");
    }

    // Partición válida: la petición continúa por la cadena de filtros
    @Test
    public void validTokenContinues() throws Exception {
        filterWithValidToken(3L, "USER");

        assertNotNull(chain.getRequest());
    }

    // Partición válida: la respuesta no se modifica (200 por defecto)
    @Test
    public void validTokenKeepsOkStatus() throws Exception {
        filterWithValidToken(3L, "USER");

        assertEquals(200, response.getStatus());
    }

    // ---------- token inválido ----------

    // Partición inválida: el generador rechaza el token -> 401
    @Test
    public void invalidTokenReturnsUnauthorized() throws Exception {
        when(jwtGenerator.getInfo("malo")).thenThrow(new MalformedJwtException("token mal formado"));

        filterWithHeader("Bearer malo");

        assertEquals(401, response.getStatus());
    }

    // Partición inválida: token rechazado -> la petición NO continúa
    @Test
    public void invalidTokenStopsTheChain() throws Exception {
        when(jwtGenerator.getInfo("malo")).thenThrow(new MalformedJwtException("token mal formado"));

        filterWithHeader("Bearer malo");

        assertNull(chain.getRequest());
    }

    // Partición inválida: token rechazado -> no se autentica
    @Test
    public void invalidTokenIsNotAuthenticated() throws Exception {
        when(jwtGenerator.getInfo("malo")).thenThrow(new MalformedJwtException("token mal formado"));

        filterWithHeader("Bearer malo");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    // Derivado de SpotBugs (REC_CATCH_EXCEPTION en JwtFilter.doFilter): el filtro captura Exception, así que cualquier
    // error de programación al leer el token (no un token inválido) también se convierte en 401 y queda oculto.
    // Es lo que ocurre con el ClassCastException de JwtGeneratorImpl para ids > Integer.MAX_VALUE: un usuario con un
    // token correcto recibiría 401. Partición: error interno (no relacionado con la validez del token) -> la
    // excepción debería propagarse (500), no responder 401. FALLA: se responde 401
    @Test
    public void internalErrorReadingTokenIsNotReportedAsUnauthorized() throws Exception {
        when(jwtGenerator.getInfo(TOKEN)).thenThrow(new ClassCastException("error interno"));

        assertThrows(ClassCastException.class, () -> filterWithHeader("Bearer " + TOKEN));
    }

    // Valor frontera: "Bearer " sin token -> se pasa la cadena vacía y, si el generador la rechaza, 401
    @Test
    public void emptyBearerTokenReturnsUnauthorized() throws Exception {
        when(jwtGenerator.getInfo("")).thenThrow(new IllegalArgumentException("token vacío"));

        filterWithHeader("Bearer ");

        assertEquals(401, response.getStatus());
    }

}
