package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Pruebas de unidad (caja negra) de AuthenticatedUserDto: constructores, getters/setters y nombre del campo JSON
 * del usuario ("user", por @JsonProperty).
 */
public class AuthenticatedUserDtoTest {

    private static final UserDto USER = new UserDto(1L, "ana", "Ana", "Pérez", "ana@udc.es", "USER");

    @Test
    public void constructorStoresToken() {
        assertEquals("token", new AuthenticatedUserDto("token", USER).getServiceToken());
    }

    @Test
    public void constructorStoresUser() {
        assertSame(USER, new AuthenticatedUserDto("token", USER).getUserDto());
    }

    @Test
    public void emptyConstructorLeavesFieldsEmpty() {
        assertThat(new AuthenticatedUserDto()).hasAllNullFieldsOrProperties();
    }

    @Test
    public void setServiceTokenUpdatesToken() {
        AuthenticatedUserDto dto = new AuthenticatedUserDto();
        dto.setServiceToken("otro");

        assertEquals("otro", dto.getServiceToken());
    }

    @Test
    public void setUserDtoUpdatesUser() {
        AuthenticatedUserDto dto = new AuthenticatedUserDto();
        dto.setUserDto(USER);

        assertSame(USER, dto.getUserDto());
    }

    // El usuario se serializa en el campo "user" (es lo que espera el frontend)
    @Test
    public void userIsSerializedAsUserField() throws Exception {
        String json = new ObjectMapper().writeValueAsString(new AuthenticatedUserDto("token", USER));

        assertThat(json).contains("\"user\":{");
    }

    // El nombre del getter (getUserDto) no aparece en el JSON: @JsonProperty lo sustituye por "user"
    @Test
    public void userIsNotSerializedAsUserDtoField() throws Exception {
        String json = new ObjectMapper().writeValueAsString(new AuthenticatedUserDto("token", USER));

        assertThat(json).doesNotContain("userDto");
    }

}
