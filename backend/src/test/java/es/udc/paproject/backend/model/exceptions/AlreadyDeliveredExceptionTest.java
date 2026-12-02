package es.udc.paproject.backend.model.exceptions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de AlreadyDeliveredException: entradas de una compra que ya se entregaron (OrderController la traduce a 403).
 * No tiene atributos propios: el mensaje de error lo construye la capa REST a partir de messages_*.properties.
 */
public class AlreadyDeliveredExceptionTest {

    // Es una excepción comprobada (no RuntimeException): los servicios la declaran y el llamante debe tratarla
    @Test
    public void isCheckedException() {
        assertFalse(RuntimeException.class.isInstance(new AlreadyDeliveredException()));
    }

    // No lleva mensaje propio: el texto internacionalizado lo pone el manejador de la capa REST
    @Test
    public void hasNoMessage() {
        assertNull(new AlreadyDeliveredException().getMessage());
    }

    // Se puede lanzar y capturar por su tipo concreto (los manejadores @ExceptionHandler la seleccionan por tipo)
    @Test
    public void canBeCaughtByItsType() {
        assertThrows(AlreadyDeliveredException.class, () -> {
            throw new AlreadyDeliveredException();
        });
    }

}
