package es.udc.paproject.backend.model.exceptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import net.jqwik.api.Arbitraries;

/**
 * Pruebas de unidad (caja negra) de InstanceNotFoundException: entidad no encontrada (nombre de la entidad + clave).
 */
public class InstanceNotFoundExceptionTest {

    // Partición válida: clave numérica (id), dato aleatorio
    @Test
    public void getKeyReturnsNumericKey() {
        Long id = Arbitraries.longs().between(1, Long.MAX_VALUE).sample();

        assertEquals(id, new InstanceNotFoundException("project.entities.order", id).getKey());
    }

    // Partición válida: clave de texto (p. ej. un nombre de usuario)
    @Test
    public void getKeyReturnsTextKey() {
        assertEquals("ana", new InstanceNotFoundException("project.entities.user", "ana").getKey());
    }

    // Partición válida: nombre de la entidad (clave de traducción)
    @Test
    public void getNameReturnsEntityName() {
        assertEquals("project.entities.session", new InstanceNotFoundException("project.entities.session", 1L).getName());
    }

    // Valor frontera: clave null -> se conserva null
    @Test
    public void nullKeyIsKept() {
        assertNull(new InstanceNotFoundException("project.entities.user", null).getKey());
    }

    // Es una InstanceException: CommonControllerAdvice usa su nombre y su clave para el mensaje
    @Test
    public void isInstanceException() {
        assertInstanceOf(InstanceException.class, new InstanceNotFoundException("project.entities.user", 1L));
    }

}
