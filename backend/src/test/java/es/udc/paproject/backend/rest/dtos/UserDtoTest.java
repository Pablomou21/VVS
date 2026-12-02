package es.udc.paproject.backend.rest.dtos;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/**
 * Pruebas de unidad (caja negra) de UserDto: constructor, getters/setters (que quitan espacios a los lados) y
 * validaciones por grupo. En el alta (AllValidations) son obligatorios los 5 campos; en la actualización
 * (UpdateValidations) solo firstName, lastName y email. Todos de 1 a 60 caracteres; email con formato de email.
 */
public class UserDtoTest {

    private static final String SIXTY = "a".repeat(60);
    private static final String SIXTY_ONE = "a".repeat(61);

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    public static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    public static void closeValidator() {
        factory.close();
    }

    private static UserDto valid() {
        UserDto dto = new UserDto();
        dto.setUserName("ana");
        dto.setPassword("secreta");
        dto.setFirstName("Ana");
        dto.setLastName("Pérez");
        dto.setEmail("ana@udc.es");
        return dto;
    }

    private static boolean validForSignUp(UserDto dto) {
        return validator.validate(dto, UserDto.AllValidations.class).isEmpty();
    }

    private static boolean validForUpdate(UserDto dto) {
        return validator.validate(dto, UserDto.UpdateValidations.class).isEmpty();
    }

    // ---------- constructor ----------

    // Partición válida: el constructor quita espacios a los lados de los textos
    @Test
    public void constructorTrimsFirstName() {
        assertEquals("Ana", new UserDto(1L, "ana", " Ana ", "Pérez", "ana@udc.es", "USER").getFirstName());
    }

    // Valor frontera: userName null en el constructor -> se queda null (rama userName == null)
    @Test
    public void constructorAcceptsNullUserName() {
        assertNull(new UserDto(1L, null, "Ana", "Pérez", "ana@udc.es", "USER").getUserName());
    }

    @Test
    public void constructorTrimsUserName() {
        assertEquals("ana", new UserDto(1L, " ana ", "Ana", "Pérez", "ana@udc.es", "USER").getUserName());
    }

    @Test
    public void constructorStoresRole() {
        assertEquals("CLERK", new UserDto(1L, "ana", "Ana", "Pérez", "ana@udc.es", "CLERK").getRole());
    }

    // ---------- getters / setters ----------

    @Test
    public void setIdUpdatesId() {
        UserDto dto = new UserDto();
        dto.setId(8L);

        assertEquals(8L, dto.getId());
    }

    @Test
    public void setRoleUpdatesRole() {
        UserDto dto = new UserDto();
        dto.setRole("USER");

        assertEquals("USER", dto.getRole());
    }

    @Test
    public void setUserNameTrimsSpaces() {
        UserDto dto = new UserDto();
        dto.setUserName(" ana ");

        assertEquals("ana", dto.getUserName());
    }

    @Test
    public void setLastNameTrimsSpaces() {
        UserDto dto = new UserDto();
        dto.setLastName(" Pérez ");

        assertEquals("Pérez", dto.getLastName());
    }

    @Test
    public void setEmailTrimsSpaces() {
        UserDto dto = new UserDto();
        dto.setEmail(" ana@udc.es ");

        assertEquals("ana@udc.es", dto.getEmail());
    }

    // La contraseña no se recorta: los espacios forman parte de ella
    @Test
    public void setPasswordKeepsSpaces() {
        UserDto dto = new UserDto();
        dto.setPassword(" secreta ");

        assertEquals(" secreta ", dto.getPassword());
    }

    // Partición inválida: firstName null explícito (JSON "firstName": null). El setter debería aceptarlo para que
    // @NotNull lo rechace con un error de campo. FALLA: setFirstName hace trim() sobre null y lanza
    // NullPointerException; la petición se rechaza como JSON ilegible, sin indicar qué campo es el erróneo
    @Test
    public void setFirstNameAcceptsNull() {
        UserDto dto = new UserDto();

        assertDoesNotThrow(() -> dto.setFirstName(null));
    }

    // ---------- validación del alta (AllValidations) ----------

    // Partición válida: los 5 campos correctos
    @Test
    public void completeUserIsValidForSignUp() {
        assertTrue(validForSignUp(valid()));
    }

    // Partición inválida: sin contraseña
    @Test
    public void userWithoutPasswordIsInvalidForSignUp() {
        UserDto dto = valid();
        dto.setPassword(null);

        assertFalse(validForSignUp(dto));
    }

    // Valor frontera válido: userName de 60 caracteres
    @Test
    public void sixtyCharacterUserNameIsValidForSignUp() {
        UserDto dto = valid();
        dto.setUserName(SIXTY);

        assertTrue(validForSignUp(dto));
    }

    // Valor frontera inválido: userName de 61 caracteres
    @Test
    public void sixtyOneCharacterUserNameIsInvalidForSignUp() {
        UserDto dto = valid();
        dto.setUserName(SIXTY_ONE);

        assertFalse(validForSignUp(dto));
    }

    // Valor frontera inválido: userName que solo tiene espacios -> tras el trim queda vacío (longitud 0)
    @Test
    public void blankUserNameIsInvalidForSignUp() {
        UserDto dto = valid();
        dto.setUserName("   ");

        assertFalse(validForSignUp(dto));
    }

    // Valor frontera inválido: contraseña de 61 caracteres
    @Test
    public void sixtyOneCharacterPasswordIsInvalidForSignUp() {
        UserDto dto = valid();
        dto.setPassword(SIXTY_ONE);

        assertFalse(validForSignUp(dto));
    }

    // Partición inválida: email sin @
    @Test
    public void emailWithoutAtIsInvalidForSignUp() {
        UserDto dto = valid();
        dto.setEmail("ana.udc.es");

        assertFalse(validForSignUp(dto));
    }

    // ---------- validación de la actualización (UpdateValidations) ----------

    // Partición válida: sin userName ni password (no se exigen al actualizar)
    @Test
    public void userWithoutUserNameAndPasswordIsValidForUpdate() {
        UserDto update = new UserDto(null, null, "Ana", "Pérez", "ana@udc.es", null);

        assertTrue(validForUpdate(update));
    }

    // Valor frontera válido: lastName de 60 caracteres
    @Test
    public void sixtyCharacterLastNameIsValidForUpdate() {
        UserDto dto = valid();
        dto.setLastName(SIXTY);

        assertTrue(validForUpdate(dto));
    }

    // Valor frontera inválido: lastName de 61 caracteres
    @Test
    public void sixtyOneCharacterLastNameIsInvalidForUpdate() {
        UserDto dto = valid();
        dto.setLastName(SIXTY_ONE);

        assertFalse(validForUpdate(dto));
    }

    // Valor frontera inválido: firstName vacío
    @Test
    public void emptyFirstNameIsInvalidForUpdate() {
        UserDto dto = valid();
        dto.setFirstName("");

        assertFalse(validForUpdate(dto));
    }

    // Partición inválida: email con formato incorrecto
    @Test
    public void invalidEmailIsInvalidForUpdate() {
        UserDto dto = valid();
        dto.setEmail("@@");

        assertFalse(validForUpdate(dto));
    }

}
