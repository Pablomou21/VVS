package es.udc.paproject.backend.rest.dtos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de BlockDto: constructores y getters/setters.
 */
public class BlockDtoTest {

    @Test
    public void constructorStoresItems() {
        assertEquals(List.of("a", "b"), new BlockDto<>(List.of("a", "b"), true).getItems());
    }

    @Test
    public void constructorStoresExistMoreItems() {
        assertTrue(new BlockDto<>(List.of("a"), true).getExistMoreItems());
    }

    // Valor frontera: bloque vacío sin más elementos
    @Test
    public void emptyBlockHasNoMoreItems() {
        assertFalse(new BlockDto<>(Collections.emptyList(), false).getExistMoreItems());
    }

    // Constructor vacío (el que usa Jackson) -> sin elementos
    @Test
    public void emptyConstructorHasNullItems() {
        assertNull(new BlockDto<String>().getItems());
    }

    @Test
    public void setItemsUpdatesItems() {
        BlockDto<String> dto = new BlockDto<>();
        dto.setItems(List.of("x"));

        assertEquals(List.of("x"), dto.getItems());
    }

    @Test
    public void setExistMoreItemsUpdatesExistMoreItems() {
        BlockDto<String> dto = new BlockDto<>();
        dto.setExistMoreItems(true);

        assertTrue(dto.getExistMoreItems());
    }

}
