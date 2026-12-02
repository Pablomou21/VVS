package es.udc.paproject.backend.rest.dtos;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/**
 * Pruebas de unidad (caja negra) de LoginParamsDto: userName y password obligatorios; userName sin espacios a los
 * lados.
 */
public class LoginParamsDtoTest {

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

    private static LoginParamsDto login(String userName, String password) {
        LoginParamsDto dto = new LoginParamsDto();
        dto.setUserName(userName);
        dto.setPassword(password);
        return dto;
    }

    // Partición válida: el nombre de usuario se guarda sin espacios a los lados
    @Test
    public void setUserNameTrimsSpaces() {
        assertEquals("ana", login("  ana ", "x").getUserName());
    }

    // Partición válida: la contraseña se guarda tal cual (los espacios forman parte de ella)
    @Test
    public void setPasswordKeepsSpaces() {
        assertEquals(" x ", login("ana", " x ").getPassword());
    }

    // Partición válida: los dos campos informados
    @Test
    public void loginWithBothFieldsIsValid() {
        assertTrue(validator.validate(login("ana", "x")).isEmpty());
    }

    // Partición inválida: sin contraseña
    @Test
    public void loginWithoutPasswordIsInvalid() {
        LoginParamsDto dto = new LoginParamsDto();
        dto.setUserName("ana");

        assertFalse(validator.validate(dto).isEmpty());
    }

    // Partición inválida: sin nombre de usuario (setter no invocado, como cuando falta el campo en el JSON)
    @Test
    public void loginWithoutUserNameIsInvalid() {
        LoginParamsDto dto = new LoginParamsDto();
        dto.setPassword("x");

        assertFalse(validator.validate(dto).isEmpty());
    }

    // Partición inválida: userName null explícito (JSON "userName": null). El setter debería aceptarlo para que la
    // validación @NotNull lo rechace con un error de campo. FALLA: setUserName hace trim() sobre null y lanza
    // NullPointerException (es la causa del fallo de UserControllerTest.loginWithNullUserNameReturnsUserNameFieldError)
    @Test
    public void setUserNameAcceptsNull() {
        LoginParamsDto dto = new LoginParamsDto();

        assertDoesNotThrow(() -> dto.setUserName(null));
    }

}
