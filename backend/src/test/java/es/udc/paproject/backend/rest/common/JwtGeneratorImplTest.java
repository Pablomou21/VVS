package es.udc.paproject.backend.rest.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.LongRange;

/**
 * Pruebas de unidad (caja negra) de JwtGeneratorImpl: generación de tokens firmados (HMAC) y lectura de su
 * información. Las propiedades que Spring inyecta con @Value (clave y caducidad) se fijan con ReflectionTestUtils.
 */
public class JwtGeneratorImplTest {

    // Clave de prueba de 32 bytes (256 bits, el mínimo para HS256); distinta de la de application.yml
    private static final String SIGN_KEY = "clave-de-pruebas-de-32-bytes-xyz";
    private static final String OTHER_SIGN_KEY = "otra-clave-de-pruebas-32-bytes-z";

    private JwtGeneratorImpl jwtGenerator;

    private static JwtGeneratorImpl generator(String signKey, long expirationMinutes) {
        JwtGeneratorImpl generator = new JwtGeneratorImpl();
        ReflectionTestUtils.setField(generator, "signKey", signKey);
        ReflectionTestUtils.setField(generator, "expirationMinutes", expirationMinutes);
        return generator;
    }

    @BeforeEach
    public void setUp() {
        jwtGenerator = generator(SIGN_KEY, 60);
    }

    // ---------- ida y vuelta: generate -> getInfo ----------

    // Partición válida: el userId sobrevive a la ida y vuelta
    @Test
    public void getInfoReturnsGeneratedUserId() {
        String token = jwtGenerator.generate(new JwtInfo(7L, "USER"));

        assertEquals(7L, jwtGenerator.getInfo(token).getUserId());
    }

    // Partición válida: rol USER
    @Test
    public void getInfoReturnsUserRole() {
        String token = jwtGenerator.generate(new JwtInfo(7L, "USER"));

        assertEquals("USER", jwtGenerator.getInfo(token).getRole());
    }

    // Partición válida: rol CLERK
    @Test
    public void getInfoReturnsClerkRole() {
        String token = jwtGenerator.generate(new JwtInfo(7L, "CLERK"));

        assertEquals("CLERK", jwtGenerator.getInfo(token).getRole());
    }

    // Aleatorio dentro de la partición de ids que caben en un int
    @Property(tries = 50)
    public void getInfoReturnsRandomIntegerUserId(@ForAll @LongRange(min = 1, max = Integer.MAX_VALUE) long userId) {
        JwtGeneratorImpl generator = generator(SIGN_KEY, 60);
        String token = generator.generate(new JwtInfo(userId, "USER"));

        assertEquals(userId, generator.getInfo(token).getUserId());
    }

    // Valor frontera: el mayor id que cabe en un int
    @Test
    public void getInfoReturnsMaxIntegerUserId() {
        String token = jwtGenerator.generate(new JwtInfo((long) Integer.MAX_VALUE, "USER"));

        assertEquals((long) Integer.MAX_VALUE, jwtGenerator.getInfo(token).getUserId());
    }

    // Valor frontera: Integer.MAX_VALUE + 1. Los ids son Long (BIGINT en la BD), así que el token debería funcionar
    // con cualquier id. FALLA: getInfo hace (Integer) claims.get("userId"), y el parser JSON devuelve un Long para
    // valores que no caben en un int -> ClassCastException
    @Test
    public void getInfoReturnsUserIdLargerThanInteger() {
        long userId = Integer.MAX_VALUE + 1L;
        String token = jwtGenerator.generate(new JwtInfo(userId, "USER"));

        assertEquals(userId, jwtGenerator.getInfo(token).getUserId());
    }

    // Derivado de PIT (mutante superviviente "Replaced long multiplication with division" en generate): ningún test
    // comprobaba el instante de caducidad, solo que el token se podía leer justo después de generarlo.
    // Partición válida: caducidad de 60 minutos -> el claim exp está a 60 minutos del momento de generación
    // (margen de 5 s por la ejecución y porque exp se guarda en segundos)
    @Test
    public void tokenExpiresAfterConfiguredMinutes() {
        long expected = System.currentTimeMillis() + 60 * 60 * 1000L;
        String token = jwtGenerator.generate(new JwtInfo(7L, "USER"));

        Date expiration = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(SIGN_KEY.getBytes())).build()
            .parseSignedClaims(token).getPayload().getExpiration();

        assertTrue(Math.abs(expiration.getTime() - expected) < 5000);
    }

    // Dos usuarios distintos reciben tokens distintos
    @Test
    public void differentUsersGetDifferentTokens() {
        assertNotEquals(jwtGenerator.generate(new JwtInfo(1L, "USER")), jwtGenerator.generate(new JwtInfo(2L, "USER")));
    }

    // ---------- tokens no válidos ----------

    // Partición inválida: token caducado (caducidad negativa -> ya caducó al generarlo)
    @Test
    public void expiredTokenIsRejected() {
        String token = generator(SIGN_KEY, -1).generate(new JwtInfo(7L, "USER"));

        assertThrows(ExpiredJwtException.class, () -> jwtGenerator.getInfo(token));
    }

    // Partición inválida: token firmado con otra clave
    @Test
    public void tokenSignedWithOtherKeyIsRejected() {
        String token = generator(OTHER_SIGN_KEY, 60).generate(new JwtInfo(7L, "USER"));

        assertThrows(SignatureException.class, () -> jwtGenerator.getInfo(token));
    }

    // Partición inválida: token con la carga modificada (se cambia el rol a mano) -> la firma ya no coincide
    @Test
    public void tamperedTokenIsRejected() {
        String token = jwtGenerator.generate(new JwtInfo(7L, "USER"));
        String clerkToken = generator(OTHER_SIGN_KEY, 60).generate(new JwtInfo(7L, "CLERK"));
        String[] parts = token.split("\\.");
        String tampered = parts[0] + "." + clerkToken.split("\\.")[1] + "." + parts[2];

        assertThrows(SignatureException.class, () -> jwtGenerator.getInfo(tampered));
    }

    // Partición inválida: texto que no es un JWT
    @Test
    public void garbageTokenIsRejected() {
        assertThrows(JwtException.class, () -> jwtGenerator.getInfo("esto-no-es-un-token"));
    }

    // Partición inválida: token sin firma (algoritmo "none")
    @Test
    public void unsignedTokenIsRejected() {
        String token = jwtGenerator.generate(new JwtInfo(7L, "USER"));
        String unsigned = token.substring(0, token.lastIndexOf('.') + 1);

        assertThrows(JwtException.class, () -> jwtGenerator.getInfo(unsigned));
    }

    // Valor frontera: token vacío
    @Test
    public void emptyTokenIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> jwtGenerator.getInfo(""));
    }

    // Valor frontera: clave de firma demasiado corta (menos de 256 bits) -> no se puede generar
    @Test
    public void shortSignKeyIsRejected() {
        JwtGeneratorImpl generator = generator("corta", 60);

        assertThrows(JwtException.class, () -> generator.generate(new JwtInfo(7L, "USER")));
    }

}
