package es.udc.paproject.backend.rest.controllers;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import es.udc.paproject.backend.model.entities.Movie;
import es.udc.paproject.backend.model.entities.Room;
import es.udc.paproject.backend.model.entities.Session;
import es.udc.paproject.backend.model.exceptions.DayOutOfRangeException;
import es.udc.paproject.backend.model.exceptions.InstanceNotFoundException;
import es.udc.paproject.backend.model.exceptions.SessionAlreadyStartedException;
import es.udc.paproject.backend.model.services.BillboardEntry;
import es.udc.paproject.backend.model.services.MovieService;
import es.udc.paproject.backend.testutil.RestUnitTestSupport;
import net.jqwik.api.Arbitraries;

/**
 * Pruebas de unidad (caja negra, dinámicas) de MovieController.
 *
 * El servicio MovieService se sustituye por un mock: se prueba solo la capa REST (mapeo de rutas, conversión
 * entidad -> DTO, traducción de excepciones a códigos HTTP y mensajes de error).
 */
@ExtendWith(MockitoExtension.class)
public class MovieControllerTest {

    private static final LocalDateTime SESSION_DATE = LocalDateTime.of(2030, 5, 10, 18, 30);

    @Mock
    private MovieService movieService;

    private MockMvc mockMvc;

    @BeforeEach
    public void setUp() {
        MessageSource messageSource = RestUnitTestSupport.messageSource();
        MovieController controller = new MovieController();
        ReflectionTestUtils.setField(controller, "movieService", movieService);
        ReflectionTestUtils.setField(controller, "messageSource", messageSource);
        mockMvc = RestUnitTestSupport.mockMvc(controller, messageSource);
    }

    private Long randomId() {
        return Arbitraries.longs().between(1, 999).sample();
    }

    private Movie movie(Long id, String title) {
        Movie movie = new Movie(title, "Resumen de " + title, (short) 120);
        movie.setId(id);
        return movie;
    }

    private Session session(Long id, Movie movie, LocalDateTime date) {
        Room room = new Room("Sala 1", 50);
        room.setId(1L);
        Session session = new Session(movie, room, date, new BigDecimal("7.50"));
        session.setId(id);
        return session;
    }

    // ---------- GET /movies/{id} ----------

    // Partición válida: película existente -> 200
    @Test
    public void findExistingMovieReturnsOk() throws Exception {
        when(movieService.findMovieById(1L)).thenReturn(movie(1L, "Dune"));

        mockMvc.perform(get("/movies/1")).andExpect(status().isOk());
    }

    // Partición válida: el cuerpo contiene todos los campos de la película convertidos a MovieDto
    @Test
    public void findExistingMovieReturnsMovieDto() throws Exception {
        when(movieService.findMovieById(1L)).thenReturn(movie(1L, "Dune"));

        mockMvc.perform(get("/movies/1")).andExpect(content().json("""
            {"id": 1, "title": "Dune", "summary": "Resumen de Dune", "duration": 120}
            """, true));
    }

    // Dato aleatorio: el id de la ruta se pasa sin modificar al servicio
    @Test
    public void findMoviePassesPathIdToService() throws Exception {
        Long id = randomId();
        when(movieService.findMovieById(id)).thenReturn(movie(id, "Dune"));

        mockMvc.perform(get("/movies/" + id));

        verify(movieService).findMovieById(id);
    }

    // Partición inválida: película inexistente -> 404
    @Test
    public void findNonExistentMovieReturnsNotFound() throws Exception {
        Long id = randomId();
        when(movieService.findMovieById(id)).thenThrow(new InstanceNotFoundException("project.entities.movie", id));

        mockMvc.perform(get("/movies/" + id)).andExpect(status().isNotFound());
    }

    // Partición inválida: película inexistente -> el mensaje debe nombrar la entidad traducida ("movie"), igual que
    // ocurre con "user", "order" o "session". FALLA: falta la clave project.entities.movie en messages_*.properties,
    // así que el mensaje muestra la clave sin traducir ("project.entities.movie with identifier ...")
    @Test
    public void findNonExistentMovieReturnsTranslatedEntityName() throws Exception {
        when(movieService.findMovieById(7L)).thenThrow(new InstanceNotFoundException("project.entities.movie", 7L));

        mockMvc.perform(get("/movies/7"))
            .andExpect(jsonPath("$.globalError").value("movie with identifier '7' not found"));
    }

    // Partición inválida: id no numérico -> 400, sin llegar al servicio
    @Test
    public void findMovieWithNonNumericIdReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/movies/abc")).andExpect(status().isBadRequest());
    }

    // Partición inválida: id no numérico -> no se llama al servicio
    @Test
    public void findMovieWithNonNumericIdDoesNotCallService() throws Exception {
        mockMvc.perform(get("/movies/abc"));

        verifyNoInteractions(movieService);
    }

    // ---------- GET /movies/sessions/{id} ----------

    // Partición válida: sesión futura existente -> 200
    @Test
    public void findExistingSessionReturnsOk() throws Exception {
        when(movieService.findSessionById(3L)).thenReturn(session(3L, movie(1L, "Dune"), SESSION_DATE));

        mockMvc.perform(get("/movies/sessions/3")).andExpect(status().isOk());
    }

    // Partición válida: el cuerpo es el SessionDto con los datos de la sesión, la película y la sala
    @Test
    public void findExistingSessionReturnsSessionDto() throws Exception {
        when(movieService.findSessionById(3L)).thenReturn(session(3L, movie(1L, "Dune"), SESSION_DATE));

        mockMvc.perform(get("/movies/sessions/3")).andExpect(content().json("""
            {"id": 3, "movieId": 1, "movieTitle": "Dune", "movieDuration": 120, "price": 7.50,
             "date": "2030-05-10T18:30", "roomName": "Sala 1", "freeSeats": 50}
            """, true));
    }

    // Partición inválida: sesión inexistente -> 404
    @Test
    public void findNonExistentSessionReturnsNotFound() throws Exception {
        Long id = randomId();
        when(movieService.findSessionById(id)).thenThrow(new InstanceNotFoundException("project.entities.session", id));

        mockMvc.perform(get("/movies/sessions/" + id)).andExpect(status().isNotFound());
    }

    // Partición inválida: sesión inexistente -> mensaje con la entidad traducida y el id
    @Test
    public void findNonExistentSessionReturnsNotFoundMessage() throws Exception {
        when(movieService.findSessionById(8L)).thenThrow(new InstanceNotFoundException("project.entities.session", 8L));

        mockMvc.perform(get("/movies/sessions/8"))
            .andExpect(jsonPath("$.globalError").value("session with identifier '8' not found"));
    }

    // Partición inválida: sesión ya empezada -> 403
    @Test
    public void findStartedSessionReturnsForbidden() throws Exception {
        Long id = randomId();
        when(movieService.findSessionById(id)).thenThrow(new SessionAlreadyStartedException(id));

        mockMvc.perform(get("/movies/sessions/" + id)).andExpect(status().isForbidden());
    }

    // Partición inválida: sesión ya empezada -> mensaje con el id de la sesión
    @Test
    public void findStartedSessionReturnsAlreadyStartedMessage() throws Exception {
        when(movieService.findSessionById(9L)).thenThrow(new SessionAlreadyStartedException(9L));

        mockMvc.perform(get("/movies/sessions/9"))
            .andExpect(jsonPath("$.globalError").value("session with identifier '9' already started"));
    }

    // ---------- GET /movies/billboard/{day} ----------

    // Valor frontera inferior válido: día 0 -> 200
    @Test
    public void viewBillboardOfDayZeroReturnsOk() throws Exception {
        when(movieService.viewBillboard(0)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/movies/billboard/0")).andExpect(status().isOk());
    }

    // Valor frontera superior válido: día 6 -> 200
    @Test
    public void viewBillboardOfDaySixReturnsOk() throws Exception {
        when(movieService.viewBillboard(6)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/movies/billboard/6")).andExpect(status().isOk());
    }

    // Dato aleatorio dentro de la partición válida [0, 6]: el día se pasa sin modificar al servicio
    @Test
    public void viewBillboardPassesDayToService() throws Exception {
        int day = Arbitraries.integers().between(0, 6).sample();
        when(movieService.viewBillboard(day)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/movies/billboard/" + day));

        verify(movieService).viewBillboard(day);
    }

    // Valor frontera inválido: día -1 -> el servicio lanza DayOutOfRangeException -> 403
    @Test
    public void viewBillboardOfDayMinusOneReturnsForbidden() throws Exception {
        when(movieService.viewBillboard(-1)).thenThrow(new DayOutOfRangeException());

        mockMvc.perform(get("/movies/billboard/-1")).andExpect(status().isForbidden());
    }

    // Valor frontera inválido: día 7 -> 403
    @Test
    public void viewBillboardOfDaySevenReturnsForbidden() throws Exception {
        when(movieService.viewBillboard(7)).thenThrow(new DayOutOfRangeException());

        mockMvc.perform(get("/movies/billboard/7")).andExpect(status().isForbidden());
    }

    // Partición inválida: día fuera de rango -> mensaje de DayOutOfRangeException
    @Test
    public void viewBillboardOutOfRangeReturnsDayOutOfRangeMessage() throws Exception {
        when(movieService.viewBillboard(anyInt())).thenThrow(new DayOutOfRangeException());

        mockMvc.perform(get("/movies/billboard/7"))
            .andExpect(jsonPath("$.globalError").value("the billboard for this day is not available"));
    }

    // Partición de idioma: con Accept-Language es, el mensaje de error sale en español
    @Test
    public void viewBillboardOutOfRangeReturnsSpanishMessage() throws Exception {
        when(movieService.viewBillboard(anyInt())).thenThrow(new DayOutOfRangeException());

        mockMvc.perform(get("/movies/billboard/7").locale(new Locale("es")))
            .andExpect(jsonPath("$.globalError").value("la cartelera para este día no está disponible"));
    }

    // Partición inválida: día no numérico -> 400
    @Test
    public void viewBillboardWithNonNumericDayReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/movies/billboard/hoy")).andExpect(status().isBadRequest());
    }

    // Partición válida: cartelera vacía -> lista JSON vacía
    @Test
    public void viewEmptyBillboardReturnsEmptyList() throws Exception {
        when(movieService.viewBillboard(2)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/movies/billboard/2")).andExpect(content().json("[]", true));
    }

    // Partición válida: varias películas con varias sesiones -> se respeta la agrupación y el orden del servicio
    @Test
    public void viewBillboardReturnsEntriesWithTheirSessions() throws Exception {
        Movie dune = movie(1L, "Dune");
        Movie up = movie(2L, "Up");
        List<BillboardEntry> billboard = List.of(
            new BillboardEntry(dune, List.of(session(10L, dune, SESSION_DATE), session(11L, dune, SESSION_DATE.plusHours(3)))),
            new BillboardEntry(up, List.of(session(12L, up, SESSION_DATE.plusMinutes(15)))));
        when(movieService.viewBillboard(1)).thenReturn(billboard);

        mockMvc.perform(get("/movies/billboard/1")).andExpect(content().json("""
            [
              {"movieId": 1, "movieTitle": "Dune", "sessions": [
                  {"id": 10, "date": "2030-05-10T18:30"}, {"id": 11, "date": "2030-05-10T21:30"}]},
              {"movieId": 2, "movieTitle": "Up", "sessions": [{"id": 12, "date": "2030-05-10T18:45"}]}
            ]
            """, true));
    }

}
