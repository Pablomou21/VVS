package es.udc.paproject.backend.rest.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de ErrorsDto: un error global o una lista de errores de campo.
 */
public class ErrorsDtoTest {

    private static final List<FieldErrorDto> FIELD_ERRORS = List.of(new FieldErrorDto("email", "formato incorrecto"));

    // Partición: error global -> se guarda el mensaje
    @Test
    public void globalErrorConstructorStoresMessage() {
        assertEquals("error", new ErrorsDto("error").getGlobalError());
    }

    // Partición: error global -> no hay errores de campo
    @Test
    public void globalErrorConstructorHasNoFieldErrors() {
        assertNull(new ErrorsDto("error").getFieldErrors());
    }

    // Partición: errores de campo -> se guarda la lista
    @Test
    public void fieldErrorsConstructorStoresFieldErrors() {
        assertEquals(FIELD_ERRORS, new ErrorsDto(FIELD_ERRORS).getFieldErrors());
    }

    // Partición: errores de campo -> no hay error global
    @Test
    public void fieldErrorsConstructorHasNoGlobalError() {
        assertNull(new ErrorsDto(FIELD_ERRORS).getGlobalError());
    }

    @Test
    public void setGlobalErrorUpdatesGlobalError() {
        ErrorsDto dto = new ErrorsDto(FIELD_ERRORS);
        dto.setGlobalError("otro");

        assertEquals("otro", dto.getGlobalError());
    }

    @Test
    public void setFieldErrorsUpdatesFieldErrors() {
        ErrorsDto dto = new ErrorsDto("error");
        dto.setFieldErrors(FIELD_ERRORS);

        assertEquals(FIELD_ERRORS, dto.getFieldErrors());
    }

}
