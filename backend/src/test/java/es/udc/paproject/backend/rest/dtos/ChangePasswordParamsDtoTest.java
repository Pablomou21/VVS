package es.udc.paproject.backend.rest.dtos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.AlphaChars;
import net.jqwik.api.constraints.StringLength;

/**
 * Pruebas de unidad (caja negra) de ChangePasswordParamsDto: oldPassword obligatoria; newPassword obligatoria y de
 * 1 a 60 caracteres.
 */
public class ChangePasswordParamsDtoTest {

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

    private static boolean newPasswordIsValid(String newPassword) {
        ChangePasswordParamsDto dto = new ChangePasswordParamsDto();
        dto.setNewPassword(newPassword);
        return validator.validateProperty(dto, "newPassword").isEmpty();
    }

    @Test
    public void setOldPasswordUpdatesOldPassword() {
        ChangePasswordParamsDto dto = new ChangePasswordParamsDto();
        dto.setOldPassword("vieja");

        assertEquals("vieja", dto.getOldPassword());
    }

    @Test
    public void setNewPasswordUpdatesNewPassword() {
        ChangePasswordParamsDto dto = new ChangePasswordParamsDto();
        dto.setNewPassword("nueva");

        assertEquals("nueva", dto.getNewPassword());
    }

    // Partición inválida: sin contraseña antigua
    @Test
    public void nullOldPasswordIsInvalid() {
        assertFalse(validator.validateProperty(new ChangePasswordParamsDto(), "oldPassword").isEmpty());
    }

    // Partición válida: la contraseña antigua no tiene límite de longitud (puede ser vacía)
    @Test
    public void emptyOldPasswordIsValid() {
        ChangePasswordParamsDto dto = new ChangePasswordParamsDto();
        dto.setOldPassword("");

        assertTrue(validator.validateProperty(dto, "oldPassword").isEmpty());
    }

    // Partición inválida: sin contraseña nueva
    @Test
    public void nullNewPasswordIsInvalid() {
        assertFalse(newPasswordIsValid(null));
    }

    // Valor frontera inválido: longitud 0
    @Test
    public void emptyNewPasswordIsInvalid() {
        assertFalse(newPasswordIsValid(""));
    }

    // Valor frontera válido: longitud 1
    @Test
    public void oneCharacterNewPasswordIsValid() {
        assertTrue(newPasswordIsValid("a"));
    }

    // Valor frontera válido: longitud 60
    @Test
    public void sixtyCharacterNewPasswordIsValid() {
        assertTrue(newPasswordIsValid("a".repeat(60)));
    }

    // Valor frontera inválido: longitud 61
    @Test
    public void sixtyOneCharacterNewPasswordIsInvalid() {
        assertFalse(newPasswordIsValid("a".repeat(61)));
    }

    // Aleatorio dentro de la partición válida [1, 60]
    @Property(tries = 30)
    public void newPasswordUpToSixtyCharactersIsValid(@ForAll @AlphaChars @StringLength(min = 1, max = 60) String pwd) {
        assertTrue(newPasswordIsValid(pwd));
    }

}
