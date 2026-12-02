package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import es.udc.paproject.backend.model.entities.Movie;
import es.udc.paproject.backend.model.entities.Order;
import es.udc.paproject.backend.model.entities.Room;
import es.udc.paproject.backend.model.entities.Session;
import es.udc.paproject.backend.model.entities.User;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

/**
 * Pruebas de unidad (caja negra) de OrderConversor: conversión de Order a OrderDto y de listas de compras.
 */
public class OrderConversorTest {

    private static final LocalDateTime SESSION_DATE = LocalDateTime.of(2030, 5, 10, 18, 30);
    private static final LocalDateTime ORDER_DATE = LocalDateTime.of(2030, 5, 1, 12, 0, 5);

    private static Order order(Long id, int units, BigDecimal price, boolean delivered) {
        Session session = new Session(new Movie("Dune", "Resumen", (short) 155), new Room("Sala 1", 50),
            SESSION_DATE, price);
        Order order = new Order(units, session, "1234567812345678", ORDER_DATE, new User());
        order.setId(id);
        order.setDelivered(delivered);
        return order;
    }

    // Partición válida: compra típica -> se copian los datos, con las fechas como texto y el título de la película
    @Test
    public void toOrderDtoCopiesAllFields() {
        OrderDto dto = OrderConversor.toOrderDto(order(3L, 2, new BigDecimal("7.50"), false));

        assertThat(dto).usingRecursiveComparison().isEqualTo(new OrderDto(3L, "2030-05-01T12:00:05", "Dune", 2,
            new BigDecimal("15.00"), "2030-05-10T18:30", false));
    }

    // Partición: compra entregada -> delivered = true
    @Test
    public void toOrderDtoOfDeliveredOrderIsDelivered() {
        assertTrue(OrderConversor.toOrderDto(order(3L, 2, BigDecimal.TEN, true)).isDelivered());
    }

    // Datos aleatorios: el total es siempre precio x unidades
    @Property(tries = 50)
    public void toOrderDtoTotalIsPriceTimesUnits(@ForAll @IntRange(min = 1, max = 10) int units,
            @ForAll @IntRange(min = 0, max = 10_000) int cents) {
        BigDecimal price = BigDecimal.valueOf(cents, 2);

        OrderDto dto = OrderConversor.toOrderDto(order(1L, units, price, false));

        assertEquals(0, price.multiply(BigDecimal.valueOf(units)).compareTo(dto.getTotalPrice()));
    }

    // Valor frontera: precio 0 -> total 0
    @Test
    public void toOrderDtoWithZeroPriceHasZeroTotal() {
        OrderDto dto = OrderConversor.toOrderDto(order(1L, 4, BigDecimal.ZERO, false));

        assertEquals(0, BigDecimal.ZERO.compareTo(dto.getTotalPrice()));
    }

    // Valor frontera: lista vacía -> lista vacía
    @Test
    public void toOrderDtosOfEmptyListIsEmpty() {
        assertTrue(OrderConversor.toOrderDtos(Collections.emptyList()).isEmpty());
    }

    // Partición: varias compras -> se convierten todas y se mantiene el orden
    @Test
    public void toOrderDtosKeepsOrder() {
        List<OrderDto> dtos = OrderConversor.toOrderDtos(
            List.of(order(3L, 1, BigDecimal.TEN, false), order(1L, 1, BigDecimal.TEN, false),
                order(2L, 1, BigDecimal.TEN, false)));

        assertThat(dtos).extracting(OrderDto::getId).containsExactly(3L, 1L, 2L);
    }

}
