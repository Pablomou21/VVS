package es.udc.paproject.backend.model.exceptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;

import net.jqwik.api.Arbitraries;

/**
 * Pruebas de unidad (caja negra) de DuplicateInstanceException: entidad que ya existe (nombre de la entidad + clave).
 */
public class DuplicateInstanceExceptionTest {

    // Partición válida: clave de texto (nombre de usuario repetido), dato aleatorio
    @Test
    public void getKeyReturnsDuplicatedUserName() {
        String userName = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(60).sample();

        assertEquals(userName, new DuplicateInstanceException("project.entities.user", userName).getKey());
    }

    // Partición válida: nombre de la entidad (clave de traducción)
    @Test
    public void getNameReturnsEntityName() {
        assertEquals("project.entities.user", new DuplicateInstanceException("project.entities.user", "ana").getName());
    }

    // Valor frontera: clave vacía -> se conserva tal cual
    @Test
    public void emptyKeyIsKept() {
        assertEquals("", new DuplicateInstanceException("project.entities.user", "").getKey());
    }

    // Es una InstanceException: CommonControllerAdvice usa su nombre y su clave para el mensaje
    @Test
    public void isInstanceException() {
        assertInstanceOf(InstanceException.class, new DuplicateInstanceException("project.entities.user", "ana"));
    }

}
