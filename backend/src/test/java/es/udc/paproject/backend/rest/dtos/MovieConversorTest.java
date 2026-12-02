package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;

import org.junit.jupiter.api.Test;

import es.udc.paproject.backend.model.entities.Movie;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.StringLength;

/**
 * Pruebas de unidad (caja negra) de MovieConversor: conversión de Movie a MovieDto.
 */
public class MovieConversorTest {

    private static Movie movie(Long id, String title, String summary, short duration) {
        Movie movie = new Movie(title, summary, duration);
        movie.setId(id);
        return movie;
    }

    // Partición válida: película con datos típicos -> se copian todos los campos
    @Test
    public void toMovieDtoCopiesAllFields() {
        MovieDto dto = MovieConversor.toMovieDto(movie(1L, "Dune", "Arena y especia", (short) 155));

        assertThat(dto).usingRecursiveComparison().isEqualTo(new MovieDto(1L, "Dune", "Arena y especia", (short) 155));
    }

    // Datos aleatorios: cualquier título (hasta 60), resumen (hasta 2000) y duración se copian sin cambios
    @Property(tries = 50)
    public void toMovieDtoCopiesRandomData(@ForAll @StringLength(max = 60) String title,
            @ForAll @StringLength(max = 2000) String summary, @ForAll short duration) {
        MovieDto dto = MovieConversor.toMovieDto(movie(7L, title, summary, duration));

        assertThat(dto).usingRecursiveComparison().isEqualTo(new MovieDto(7L, title, summary, duration));
    }

    // Valor frontera: película todavía sin id (no persistida) -> id null en el DTO
    @Test
    public void toMovieDtoOfMovieWithoutIdHasNullId() {
        MovieDto dto = MovieConversor.toMovieDto(new Movie("Dune", "Resumen", (short) 155));

        assertThat(dto.getId()).isNull();
    }

    // Valor frontera: duración máxima de un short
    @Test
    public void toMovieDtoKeepsMaximumDuration() {
        MovieDto dto = MovieConversor.toMovieDto(movie(1L, "Dune", "Resumen", Short.MAX_VALUE));

        assertThat(dto.getDuration()).isEqualTo(Short.MAX_VALUE);
    }

    // Derivado de Checkstyle (HideUtilityClassConstructor): MovieConversor solo tiene métodos estáticos, así que,
    // como OrderConversor, UserConversor y BillboardEntryConversor, su constructor debería ser privado.
    // FALLA: el constructor es público y permite crear instancias sin sentido
    @Test
    public void constructorIsPrivate() throws Exception {
        assertTrue(Modifier.isPrivate(MovieConversor.class.getDeclaredConstructor().getModifiers()));
    }

}
