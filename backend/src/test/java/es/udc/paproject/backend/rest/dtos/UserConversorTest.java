package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import es.udc.paproject.backend.model.entities.User;

/**
 * Pruebas de unidad (caja negra) de UserConversor: User -> UserDto, UserDto -> User y User -> AuthenticatedUserDto.
 */
public class UserConversorTest {

    private static User user(User.RoleType role) {
        User user = new User("ana", "cifrada", "Ana", "Pérez", "ana@udc.es");
        user.setId(5L);
        user.setRole(role);
        return user;
    }

    private static UserDto userDto() {
        UserDto dto = new UserDto();
        dto.setUserName("ana");
        dto.setPassword("secreta");
        dto.setFirstName("Ana");
        dto.setLastName("Pérez");
        dto.setEmail("ana@udc.es");
        return dto;
    }

    // Partición válida: usuario con rol USER -> se copian los datos y el rol como texto
    @Test
    public void toUserDtoCopiesAllFields() {
        assertThat(UserConversor.toUserDto(user(User.RoleType.USER))).usingRecursiveComparison()
            .isEqualTo(new UserDto(5L, "ana", "Ana", "Pérez", "ana@udc.es", "USER"));
    }

    // Partición: rol CLERK -> "CLERK"
    @Test
    public void toUserDtoOfClerkHasClerkRole() {
        assertEquals("CLERK", UserConversor.toUserDto(user(User.RoleType.CLERK)).getRole());
    }

    // La contraseña (cifrada) nunca se copia al DTO que se devuelve al cliente
    @Test
    public void toUserDtoDoesNotCopyPassword() {
        assertNull(UserConversor.toUserDto(user(User.RoleType.USER)).getPassword());
    }

    // Partición válida: DTO del alta -> se copian los datos (incluida la contraseña sin cifrar)
    @Test
    public void toUserCopiesSignUpData() {
        assertThat(UserConversor.toUser(userDto())).usingRecursiveComparison()
            .isEqualTo(new User("ana", "secreta", "Ana", "Pérez", "ana@udc.es"));
    }

    // El rol no viene del cliente: aunque el DTO traiga un rol, la entidad no lo recibe (lo asigna el servicio)
    @Test
    public void toUserIgnoresRoleFromClient() {
        UserDto dto = userDto();
        dto.setRole("CLERK");

        assertNull(UserConversor.toUser(dto).getRole());
    }

    // El id tampoco viene del cliente
    @Test
    public void toUserIgnoresIdFromClient() {
        UserDto dto = userDto();
        dto.setId(99L);

        assertNull(UserConversor.toUser(dto).getId());
    }

    // Partición válida: token + usuario -> AuthenticatedUserDto con ambos
    @Test
    public void toAuthenticatedUserDtoContainsTokenAndUser() {
        AuthenticatedUserDto dto = UserConversor.toAuthenticatedUserDto("token", user(User.RoleType.USER));

        assertThat(dto).usingRecursiveComparison().isEqualTo(
            new AuthenticatedUserDto("token", new UserDto(5L, "ana", "Ana", "Pérez", "ana@udc.es", "USER")));
    }

}
