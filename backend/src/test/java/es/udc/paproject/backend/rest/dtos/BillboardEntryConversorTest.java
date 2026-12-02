package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import es.udc.paproject.backend.model.entities.Movie;
import es.udc.paproject.backend.model.entities.Room;
import es.udc.paproject.backend.model.entities.Session;
import es.udc.paproject.backend.model.services.BillboardEntry;

/**
 * Pruebas de unidad (caja negra) de BillboardEntryConversor: cartelera (BillboardEntry) -> BillboardEntryDto y
 * sesiones -> BillboardSessionDto.
 */
public class BillboardEntryConversorTest {

    private static final LocalDateTime DATE = LocalDateTime.of(2030, 5, 10, 18, 30);

    private static Movie movie(Long id, String title) {
        Movie movie = new Movie(title, "Resumen", (short) 100);
        movie.setId(id);
        return movie;
    }

    private static Session session(Long id, Movie movie, LocalDateTime date) {
        Session session = new Session(movie, new Room("Sala 1", 50), date, BigDecimal.TEN);
        session.setId(id);
        return session;
    }

    // Partición válida: sesión -> id y fecha como texto
    @Test
    public void toBillboardSessionDtoCopiesIdAndDate() {
        assertThat(BillboardEntryConversor.toBillboardSessionDto(session(3L, movie(1L, "Dune"), DATE)))
            .usingRecursiveComparison().isEqualTo(new BillboardSessionDto(3L, "2030-05-10T18:30"));
    }

    // Partición válida: entrada con varias sesiones -> película y sesiones en el mismo orden
    @Test
    public void toBillboardEntryDtoCopiesMovieAndSessions() {
        Movie dune = movie(1L, "Dune");
        BillboardEntry entry = new BillboardEntry(dune,
            List.of(session(3L, dune, DATE), session(4L, dune, DATE.plusHours(2))));

        assertThat(BillboardEntryConversor.toBillboardEntryDto(entry)).usingRecursiveComparison().isEqualTo(
            new BillboardEntryDto(1L, "Dune",
                List.of(new BillboardSessionDto(3L, "2030-05-10T18:30"), new BillboardSessionDto(4L, "2030-05-10T20:30"))));
    }

    // Valor frontera: entrada sin sesiones -> lista de sesiones vacía
    @Test
    public void toBillboardEntryDtoWithoutSessionsHasEmptySessions() {
        BillboardEntry entry = new BillboardEntry(movie(1L, "Dune"), Collections.emptyList());

        assertTrue(BillboardEntryConversor.toBillboardEntryDto(entry).getSessions().isEmpty());
    }

    // Valor frontera: cartelera vacía -> lista vacía
    @Test
    public void toBillboardEntryDtosOfEmptyBillboardIsEmpty() {
        assertTrue(BillboardEntryConversor.toBillboardEntryDtos(Collections.emptyList()).isEmpty());
    }

    // Partición: varias películas -> se mantiene el orden de la cartelera
    @Test
    public void toBillboardEntryDtosKeepsMovieOrder() {
        Movie a = movie(2L, "Amélie");
        Movie b = movie(1L, "Blade Runner");
        List<BillboardEntry> billboard = List.of(new BillboardEntry(a, List.of(session(5L, a, DATE))),
            new BillboardEntry(b, List.of(session(6L, b, DATE))));

        assertThat(BillboardEntryConversor.toBillboardEntryDtos(billboard))
            .extracting(BillboardEntryDto::getMovieTitle).containsExactly("Amélie", "Blade Runner");
    }

    // Valor frontera: lista de sesiones vacía -> lista vacía
    @Test
    public void toBillboardSessionDtosOfEmptyListIsEmpty() {
        assertTrue(BillboardEntryConversor.toBillboardSessionDtos(Collections.emptyList()).isEmpty());
    }

}
