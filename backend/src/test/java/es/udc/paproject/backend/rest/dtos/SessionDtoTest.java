package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de SessionDto: constructores y getters/setters.
 */
public class SessionDtoTest {

    // Partición válida: el constructor con argumentos guarda todos los campos
    @Test
    public void constructorStoresAllFields() {
        SessionDto dto = new SessionDto(1L, 2L, "Dune", (short) 155, BigDecimal.TEN, "2030-05-10T18:30", "Sala 1", 50);

        assertThat(dto).extracting(SessionDto::getId, SessionDto::getMovieId, SessionDto::getMovieTitle,
                SessionDto::getMovieDuration, SessionDto::getPrice, SessionDto::getDate, SessionDto::getRoomName,
                SessionDto::getFreeSeats)
            .containsExactly(1L, 2L, "Dune", (short) 155, BigDecimal.TEN, "2030-05-10T18:30", "Sala 1", 50);
    }

    // Valor frontera: constructor vacío (el que usa Jackson) -> campos sin valor
    @Test
    public void emptyConstructorLeavesFieldsEmpty() {
        assertThat(new SessionDto()).hasAllNullFieldsOrPropertiesExcept("movieDuration", "freeSeats");
    }

    @Test
    public void setIdUpdatesId() {
        SessionDto dto = new SessionDto();
        dto.setId(3L);

        assertEquals(3L, dto.getId());
    }

    @Test
    public void setMovieIdUpdatesMovieId() {
        SessionDto dto = new SessionDto();
        dto.setMovieId(4L);

        assertEquals(4L, dto.getMovieId());
    }

    @Test
    public void setMovieTitleUpdatesMovieTitle() {
        SessionDto dto = new SessionDto();
        dto.setMovieTitle("Up");

        assertEquals("Up", dto.getMovieTitle());
    }

    @Test
    public void setMovieDurationUpdatesMovieDuration() {
        SessionDto dto = new SessionDto();
        dto.setMovieDuration((short) 90);

        assertEquals((short) 90, dto.getMovieDuration());
    }

    @Test
    public void setPriceUpdatesPrice() {
        SessionDto dto = new SessionDto();
        dto.setPrice(BigDecimal.ONE);

        assertEquals(BigDecimal.ONE, dto.getPrice());
    }

    @Test
    public void setDateUpdatesDate() {
        SessionDto dto = new SessionDto();
        dto.setDate("2030-01-01T00:00");

        assertEquals("2030-01-01T00:00", dto.getDate());
    }

    @Test
    public void setRoomNameUpdatesRoomName() {
        SessionDto dto = new SessionDto();
        dto.setRoomName("Sala 2");

        assertEquals("Sala 2", dto.getRoomName());
    }

    // Valor frontera: 0 plazas libres
    @Test
    public void setFreeSeatsUpdatesFreeSeats() {
        SessionDto dto = new SessionDto();
        dto.setFreeSeats(0);

        assertEquals(0, dto.getFreeSeats());
    }

}
