package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de MovieDto: constructor y getters/setters.
 */
public class MovieDtoTest {

    private static MovieDto dto() {
        return new MovieDto(1L, "Dune", "Resumen", (short) 155);
    }

    // Partición válida: el constructor guarda todos los campos
    @Test
    public void constructorStoresAllFields() {
        assertThat(dto()).extracting(MovieDto::getId, MovieDto::getTitle, MovieDto::getSummary, MovieDto::getDuration)
            .containsExactly(1L, "Dune", "Resumen", (short) 155);
    }

    @Test
    public void setIdUpdatesId() {
        MovieDto dto = dto();
        dto.setId(2L);

        assertEquals(2L, dto.getId());
    }

    @Test
    public void setTitleUpdatesTitle() {
        MovieDto dto = dto();
        dto.setTitle("Up");

        assertEquals("Up", dto.getTitle());
    }

    @Test
    public void setSummaryUpdatesSummary() {
        MovieDto dto = dto();
        dto.setSummary("Otro");

        assertEquals("Otro", dto.getSummary());
    }

    // Valor frontera: duración 0
    @Test
    public void setDurationUpdatesDuration() {
        MovieDto dto = dto();
        dto.setDuration((short) 0);

        assertEquals((short) 0, dto.getDuration());
    }

}
