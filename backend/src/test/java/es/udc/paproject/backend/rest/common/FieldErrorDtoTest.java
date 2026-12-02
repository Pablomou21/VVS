package es.udc.paproject.backend.rest.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de FieldErrorDto.
 */
public class FieldErrorDtoTest {

    @Test
    public void constructorStoresFieldName() {
        assertEquals("email", new FieldErrorDto("email", "mensaje").getFieldName());
    }

    @Test
    public void constructorStoresMessage() {
        assertEquals("mensaje", new FieldErrorDto("email", "mensaje").getMessage());
    }

    @Test
    public void setFieldNameUpdatesFieldName() {
        FieldErrorDto dto = new FieldErrorDto("email", "mensaje");
        dto.setFieldName("userName");

        assertEquals("userName", dto.getFieldName());
    }

    @Test
    public void setMessageUpdatesMessage() {
        FieldErrorDto dto = new FieldErrorDto("email", "mensaje");
        dto.setMessage("otro");

        assertEquals("otro", dto.getMessage());
    }

}
