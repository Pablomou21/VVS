package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de OrderDto: constructores y getters/setters.
 */
public class OrderDtoTest {

    // Partición válida: el constructor con argumentos guarda todos los campos
    @Test
    public void constructorStoresAllFields() {
        OrderDto dto = new OrderDto(1L, "2030-05-01T12:00", "Dune", 2, BigDecimal.TEN, "2030-05-10T18:30", true);

        assertThat(dto).extracting(OrderDto::getId, OrderDto::getDate, OrderDto::getMovieTitle, OrderDto::getUnits,
                OrderDto::getTotalPrice, OrderDto::getSessionDate, OrderDto::isDelivered)
            .containsExactly(1L, "2030-05-01T12:00", "Dune", 2, BigDecimal.TEN, "2030-05-10T18:30", true);
    }

    // Valor frontera: constructor vacío (el que usa Jackson) -> campos sin valor
    @Test
    public void emptyConstructorLeavesFieldsEmpty() {
        assertThat(new OrderDto()).hasAllNullFieldsOrPropertiesExcept("units", "delivered");
    }

    @Test
    public void setIdUpdatesId() {
        OrderDto dto = new OrderDto();
        dto.setId(3L);

        assertEquals(3L, dto.getId());
    }

    @Test
    public void setDateUpdatesDate() {
        OrderDto dto = new OrderDto();
        dto.setDate("2030-01-01T00:00");

        assertEquals("2030-01-01T00:00", dto.getDate());
    }

    @Test
    public void setMovieTitleUpdatesMovieTitle() {
        OrderDto dto = new OrderDto();
        dto.setMovieTitle("Up");

        assertEquals("Up", dto.getMovieTitle());
    }

    @Test
    public void setUnitsUpdatesUnits() {
        OrderDto dto = new OrderDto();
        dto.setUnits(10);

        assertEquals(10, dto.getUnits());
    }

    @Test
    public void setTotalPriceUpdatesTotalPrice() {
        OrderDto dto = new OrderDto();
        dto.setTotalPrice(BigDecimal.ONE);

        assertEquals(BigDecimal.ONE, dto.getTotalPrice());
    }

    @Test
    public void setSessionDateUpdatesSessionDate() {
        OrderDto dto = new OrderDto();
        dto.setSessionDate("2030-01-01T00:00");

        assertEquals("2030-01-01T00:00", dto.getSessionDate());
    }

    @Test
    public void setDeliveredUpdatesDelivered() {
        OrderDto dto = new OrderDto();
        dto.setDelivered(true);

        assertTrue(dto.isDelivered());
    }

}
