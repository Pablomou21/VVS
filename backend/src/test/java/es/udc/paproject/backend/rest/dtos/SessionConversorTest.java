package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import es.udc.paproject.backend.model.entities.Movie;
import es.udc.paproject.backend.model.entities.Room;
import es.udc.paproject.backend.model.entities.Session;
import net.jqwik.api.Arbitraries;

/**
 * Pruebas de unidad (caja negra) de SessionConversor: conversión de Session a SessionDto, que reúne datos de la
 * sesión, de su película y de su sala.
 */
public class SessionConversorTest {

    private static Session session(LocalDateTime date, BigDecimal price, int capacity) {
        Movie movie = new Movie("Dune", "Resumen", (short) 155);
        movie.setId(4L);
        Room room = new Room("Sala 2", capacity);
        room.setId(2L);
        Session session = new Session(movie, room, date, price);
        session.setId(9L);
        return session;
    }

    // Partición válida: sesión típica -> se copian los datos de la sesión, la película y la sala
    @Test
    public void toSessionDtoCopiesAllFields() {
        SessionDto dto = SessionConversor.toSessionDto(
            session(LocalDateTime.of(2030, 5, 10, 18, 30), new BigDecimal("7.50"), 50));

        assertThat(dto).usingRecursiveComparison().isEqualTo(
            new SessionDto(9L, 4L, "Dune", (short) 155, new BigDecimal("7.50"), "2030-05-10T18:30", "Sala 2", 50));
    }

    // Partición: fecha con segundos -> el texto incluye los segundos (formato ISO de LocalDateTime)
    @Test
    public void toSessionDtoKeepsSecondsInDate() {
        SessionDto dto = SessionConversor.toSessionDto(
            session(LocalDateTime.of(2030, 5, 10, 18, 30, 15), BigDecimal.TEN, 50));

        assertEquals("2030-05-10T18:30:15", dto.getDate());
    }

    // Partición: fecha con nanosegundos -> el constructor de Session los elimina, y el texto no los incluye
    @Test
    public void toSessionDtoDateHasNoNanoseconds() {
        SessionDto dto = SessionConversor.toSessionDto(
            session(LocalDateTime.of(2030, 5, 10, 18, 30, 15, 123_456_789), BigDecimal.TEN, 50));

        assertEquals("2030-05-10T18:30:15", dto.getDate());
    }

    // Valor frontera: precio 0 -> se conserva
    @Test
    public void toSessionDtoKeepsZeroPrice() {
        SessionDto dto = SessionConversor.toSessionDto(session(LocalDateTime.of(2030, 5, 10, 18, 30), BigDecimal.ZERO, 50));

        assertEquals(BigDecimal.ZERO, dto.getPrice());
    }

    // Valor frontera: sesión sin plazas libres -> freeSeats 0
    @Test
    public void toSessionDtoKeepsZeroFreeSeats() {
        Session session = session(LocalDateTime.of(2030, 5, 10, 18, 30), BigDecimal.TEN, 50);
        session.setFreeSeats(0);

        assertEquals(0, SessionConversor.toSessionDto(session).getFreeSeats());
    }

    // Dato aleatorio: las plazas libres son las de la sesión (no la capacidad de la sala)
    @Test
    public void toSessionDtoUsesSessionFreeSeats() {
        int freeSeats = Arbitraries.integers().between(0, 49).sample();
        Session session = session(LocalDateTime.of(2030, 5, 10, 18, 30), BigDecimal.TEN, 50);
        session.setFreeSeats(freeSeats);

        assertEquals(freeSeats, SessionConversor.toSessionDto(session).getFreeSeats());
    }

    // Derivado de Checkstyle (HideUtilityClassConstructor): SessionConversor solo tiene métodos estáticos, así que,
    // como OrderConversor, UserConversor y BillboardEntryConversor, su constructor debería ser privado.
    // FALLA: el constructor es público y permite crear instancias sin sentido
    @Test
    public void constructorIsPrivate() throws Exception {
        assertTrue(Modifier.isPrivate(SessionConversor.class.getDeclaredConstructor().getModifiers()));
    }

}
