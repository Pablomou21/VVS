package es.udc.paproject.backend.model.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class InstanceExceptionTest {

    // Partición válida: la subclase concreta conserva el nombre recibido por InstanceException
    @Test
    public void getterReturnsName() {
        InstanceException exception = new InstanceNotFoundException("project.entities.movie", 17L);

        assertEquals("project.entities.movie", exception.getName());
    }

    // Partición válida: la subclase concreta conserva la clave recibida por InstanceException
    @Test
    public void getterReturnsKey() {
        InstanceException exception = new InstanceNotFoundException("project.entities.movie", 17L);

        assertEquals(17L, exception.getKey());
    }

    // Partición: constructor protegido con mensaje (lo usaría una subclase que no identifica la entidad por nombre y
    // clave). Ninguna excepción de producción lo usa; se prueba con una subclase anónima
    @Test
    public void messageConstructorStoresMessage() {
        InstanceException exception = new InstanceException("mensaje") {};

        assertEquals("mensaje", exception.getMessage());
    }

    // Partición: constructor con mensaje -> sin nombre de entidad
    @Test
    public void messageConstructorHasNoName() {
        InstanceException exception = new InstanceException("mensaje") {};

        assertNull(exception.getName());
    }
}
