package es.udc.paproject.backend.rest.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de JwtInfo.
 */
public class JwtInfoTest {

    @Test
    public void constructorStoresUserId() {
        assertEquals(3L, new JwtInfo(3L, "USER").getUserId());
    }

    @Test
    public void constructorStoresRole() {
        assertEquals("CLERK", new JwtInfo(3L, "CLERK").getRole());
    }

    @Test
    public void setUserIdUpdatesUserId() {
        JwtInfo info = new JwtInfo(3L, "USER");
        info.setUserId(4L);

        assertEquals(4L, info.getUserId());
    }

    @Test
    public void setRoleUpdatesRole() {
        JwtInfo info = new JwtInfo(3L, "USER");
        info.setRole("CLERK");

        assertEquals("CLERK", info.getRole());
    }

}
