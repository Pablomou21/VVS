package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de BillboardEntryDto: constructores y getters/setters.
 */
public class BillboardEntryDtoTest {

    private static final List<BillboardSessionDto> SESSIONS = List.of(new BillboardSessionDto(1L, "2030-05-10T18:30"));

    @Test
    public void constructorStoresAllFields() {
        assertThat(new BillboardEntryDto(4L, "Dune", SESSIONS))
            .extracting(BillboardEntryDto::getMovieId, BillboardEntryDto::getMovieTitle, BillboardEntryDto::getSessions)
            .containsExactly(4L, "Dune", SESSIONS);
    }

    @Test
    public void emptyConstructorLeavesFieldsEmpty() {
        assertThat(new BillboardEntryDto()).hasAllNullFieldsOrProperties();
    }

    @Test
    public void setMovieIdUpdatesMovieId() {
        BillboardEntryDto dto = new BillboardEntryDto();
        dto.setMovieId(4L);

        assertEquals(4L, dto.getMovieId());
    }

    @Test
    public void setMovieTitleUpdatesMovieTitle() {
        BillboardEntryDto dto = new BillboardEntryDto();
        dto.setMovieTitle("Dune");

        assertEquals("Dune", dto.getMovieTitle());
    }

    @Test
    public void setSessionsUpdatesSessions() {
        BillboardEntryDto dto = new BillboardEntryDto();
        dto.setSessions(SESSIONS);

        assertEquals(SESSIONS, dto.getSessions());
    }

}
