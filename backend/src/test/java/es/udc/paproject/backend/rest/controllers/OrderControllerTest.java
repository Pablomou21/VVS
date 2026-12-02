package es.udc.paproject.backend.rest.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import es.udc.paproject.backend.model.entities.Movie;
import es.udc.paproject.backend.model.entities.Order;
import es.udc.paproject.backend.model.entities.Room;
import es.udc.paproject.backend.model.entities.Session;
import es.udc.paproject.backend.model.entities.User;
import es.udc.paproject.backend.model.exceptions.AlreadyDeliveredException;
import es.udc.paproject.backend.model.exceptions.CreditCardException;
import es.udc.paproject.backend.model.exceptions.InstanceNotFoundException;
import es.udc.paproject.backend.model.exceptions.NotEnoughTicketsException;
import es.udc.paproject.backend.model.exceptions.SessionAlreadyStartedException;
import es.udc.paproject.backend.model.services.Block;
import es.udc.paproject.backend.model.services.OrderService;
import es.udc.paproject.backend.testutil.RestUnitTestSupport;
import net.jqwik.api.Arbitraries;

/**
 * Pruebas de unidad (caja negra, dinámicas) de OrderController.
 *
 * OrderService se sustituye por un mock. El atributo userId, que en la aplicación pone JwtFilter a partir del token,
 * se añade directamente a la petición (requestAttr), porque el filtro no forma parte de esta unidad.
 * Las fronteras de las validaciones de los DTO se prueban a fondo en BuyTicketsParamsDtoTest y
 * DeliverOrderParamsDtoTest; aquí se comprueba que el controlador las aplica (400 + fieldErrors).
 */
@ExtendWith(MockitoExtension.class)
public class OrderControllerTest {

    private static final Long USER_ID = 1L;
    private static final String CARD = "1234567812345678";
    private static final LocalDateTime SESSION_DATE = LocalDateTime.of(2030, 5, 10, 18, 30);
    private static final LocalDateTime ORDER_DATE = LocalDateTime.of(2030, 5, 1, 12, 0);

    @Mock
    private OrderService orderService;

    private MockMvc mockMvc;

    @BeforeEach
    public void setUp() {
        MessageSource messageSource = RestUnitTestSupport.messageSource();
        OrderController controller = new OrderController();
        ReflectionTestUtils.setField(controller, "orderService", orderService);
        ReflectionTestUtils.setField(controller, "messageSource", messageSource);
        mockMvc = RestUnitTestSupport.mockMvc(controller, messageSource);
    }

    private Long randomId() {
        return Arbitraries.longs().between(1, 999).sample();
    }

    private Order order(Long id, int units, boolean delivered) {
        Movie movie = new Movie("Dune", "Resumen", (short) 120);
        Session session = new Session(movie, new Room("Sala 1", 50), SESSION_DATE, new BigDecimal("7.50"));
        Order order = new Order(units, session, CARD, ORDER_DATE, new User());
        order.setId(id);
        order.setDelivered(delivered);
        return order;
    }

    private String buyBody(Object sessionId, Object numTickets, Object creditCardNum) {
        return "{\"sessionId\": " + json(sessionId) + ", \"numTickets\": " + json(numTickets)
            + ", \"creditCardNum\": " + json(creditCardNum) + "}";
    }

    private String deliverBody(Object creditCardNum) {
        return "{\"creditCardNum\": " + json(creditCardNum) + "}";
    }

    private static String json(Object value) {
        return value instanceof String ? "\"" + value + "\"" : String.valueOf(value);
    }

    private ResultActions buy(String body) throws Exception {
        return mockMvc.perform(post("/orders").requestAttr("userId", USER_ID)
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions deliver(Long orderId, String body) throws Exception {
        return mockMvc.perform(post("/orders/" + orderId + "/deliver")
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // ---------- POST /orders (buyTickets) ----------

    // Partición válida: compra correcta -> 200
    @Test
    public void buyTicketsReturnsOk() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 3, CARD)).thenReturn(order(42L, 3, false));

        buy(buyBody(2, 3, CARD)).andExpect(status().isOk());
    }

    // Partición válida: el cuerpo de la respuesta es el id de la compra creada
    @Test
    public void buyTicketsReturnsOrderId() throws Exception {
        Long orderId = randomId();
        when(orderService.buyTickets(USER_ID, 2L, 3, CARD)).thenReturn(order(orderId, 3, false));

        buy(buyBody(2, 3, CARD)).andExpect(content().string(orderId.toString()));
    }

    // Dato aleatorio: el usuario del token, la sesión, el número de entradas y la tarjeta llegan sin cambios al servicio
    @Test
    public void buyTicketsPassesRequestDataToService() throws Exception {
        Long sessionId = randomId();
        int numTickets = Arbitraries.integers().between(1, 10).sample();
        when(orderService.buyTickets(USER_ID, sessionId, numTickets, CARD)).thenReturn(order(5L, numTickets, false));

        buy(buyBody(sessionId, numTickets, CARD));

        verify(orderService).buyTickets(USER_ID, sessionId, numTickets, CARD);
    }

    // Valor frontera inferior válido: 1 entrada -> 200
    @Test
    public void buyOneTicketReturnsOk() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 1, CARD)).thenReturn(order(5L, 1, false));

        buy(buyBody(2, 1, CARD)).andExpect(status().isOk());
    }

    // Valor frontera superior válido: 10 entradas -> 200
    @Test
    public void buyTenTicketsReturnsOk() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 10, CARD)).thenReturn(order(5L, 10, false));

        buy(buyBody(2, 10, CARD)).andExpect(status().isOk());
    }

    // Valor frontera inválido: 0 entradas -> 400
    @Test
    public void buyZeroTicketsReturnsBadRequest() throws Exception {
        buy(buyBody(2, 0, CARD)).andExpect(status().isBadRequest());
    }

    // Valor frontera inválido: 0 entradas -> el error de campo indica numTickets
    @Test
    public void buyZeroTicketsReturnsNumTicketsFieldError() throws Exception {
        buy(buyBody(2, 0, CARD)).andExpect(jsonPath("$.fieldErrors[0].fieldName").value("numTickets"));
    }

    // Valor frontera inválido: 11 entradas -> 400
    @Test
    public void buyElevenTicketsReturnsBadRequest() throws Exception {
        buy(buyBody(2, 11, CARD)).andExpect(status().isBadRequest());
    }

    // Partición inválida: datos inválidos -> no se llama al servicio
    @Test
    public void buyInvalidTicketsDoesNotCallService() throws Exception {
        buy(buyBody(2, 11, CARD));

        verifyNoInteractions(orderService);
    }

    // Partición inválida: sin sesión -> el error de campo indica sessionId
    @Test
    public void buyTicketsWithoutSessionReturnsSessionIdFieldError() throws Exception {
        buy("{\"numTickets\": 2, \"creditCardNum\": \"" + CARD + "\"}")
            .andExpect(jsonPath("$.fieldErrors[0].fieldName").value("sessionId"));
    }

    // Valor frontera inválido: tarjeta de 17 caracteres -> el error de campo indica creditCardNum
    @Test
    public void buyTicketsWithSeventeenDigitCardReturnsCardFieldError() throws Exception {
        buy(buyBody(2, 2, CARD + "9")).andExpect(jsonPath("$.fieldErrors[0].fieldName").value("creditCardNum"));
    }

    // Partición inválida: cuerpo vacío -> un error por cada campo obligatorio (sessionId, numTickets, creditCardNum)
    @Test
    public void buyTicketsWithEmptyBodyReturnsThreeFieldErrors() throws Exception {
        buy("{}").andExpect(jsonPath("$.fieldErrors.length()").value(3));
    }

    // Partición inválida: JSON mal formado -> 400
    @Test
    public void buyTicketsWithMalformedJsonReturnsBadRequest() throws Exception {
        buy("{\"sessionId\": ").andExpect(status().isBadRequest());
    }

    // Partición inválida: sesión inexistente -> 404 con el mensaje de InstanceNotFoundException
    @Test
    public void buyTicketsForNonExistentSessionReturnsNotFoundMessage() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 2, CARD))
            .thenThrow(new InstanceNotFoundException("project.entities.session", 2L));

        buy(buyBody(2, 2, CARD)).andExpect(jsonPath("$.globalError").value("session with identifier '2' not found"));
    }

    // Partición inválida: sesión inexistente -> 404
    @Test
    public void buyTicketsForNonExistentSessionReturnsNotFound() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 2, CARD))
            .thenThrow(new InstanceNotFoundException("project.entities.session", 2L));

        buy(buyBody(2, 2, CARD)).andExpect(status().isNotFound());
    }

    // Partición inválida: sesión ya empezada -> 403
    @Test
    public void buyTicketsForStartedSessionReturnsForbidden() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 2, CARD)).thenThrow(new SessionAlreadyStartedException(2L));

        buy(buyBody(2, 2, CARD)).andExpect(status().isForbidden());
    }

    // Partición inválida: no quedan suficientes entradas -> 403
    @Test
    public void buyTicketsWithoutEnoughSeatsReturnsForbidden() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 5, CARD)).thenThrow(new NotEnoughTicketsException(3));

        buy(buyBody(2, 5, CARD)).andExpect(status().isForbidden());
    }

    // Partición inválida: no quedan suficientes entradas -> el mensaje indica cuántas quedan
    @Test
    public void buyTicketsWithoutEnoughSeatsReturnsTicketsLeftMessage() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 5, CARD)).thenThrow(new NotEnoughTicketsException(3));

        buy(buyBody(2, 5, CARD)).andExpect(jsonPath("$.globalError").value("there are only '3' tickets available"));
    }

    // Valor frontera: 0 entradas disponibles -> el mensaje indica 0
    @Test
    public void buyTicketsWhenSoldOutReturnsZeroTicketsLeftMessage() throws Exception {
        when(orderService.buyTickets(USER_ID, 2L, 1, CARD)).thenThrow(new NotEnoughTicketsException(0));

        buy(buyBody(2, 1, CARD)).andExpect(jsonPath("$.globalError").value("there are only '0' tickets available"));
    }

    // ---------- GET /orders (findUserOrders) ----------

    // Partición válida: sin parámetro page -> se pide la página 0 con tamaño fijo 2
    @Test
    public void findUserOrdersWithoutPageRequestsFirstPageOfTwo() throws Exception {
        when(orderService.findUserOrders(USER_ID, 0, 2)).thenReturn(new Block<>(Collections.emptyList(), false));

        mockMvc.perform(get("/orders").requestAttr("userId", USER_ID));

        verify(orderService).findUserOrders(USER_ID, 0, 2);
    }

    // Dato aleatorio: el número de página llega sin cambios al servicio, siempre con tamaño 2
    @Test
    public void findUserOrdersPassesPageToService() throws Exception {
        int page = Arbitraries.integers().between(0, 1000).sample();
        when(orderService.findUserOrders(USER_ID, page, 2)).thenReturn(new Block<>(Collections.emptyList(), false));

        mockMvc.perform(get("/orders").param("page", String.valueOf(page)).requestAttr("userId", USER_ID));

        verify(orderService).findUserOrders(USER_ID, page, 2);
    }

    // Partición válida: historial vacío -> 200
    @Test
    public void findUserOrdersReturnsOk() throws Exception {
        when(orderService.findUserOrders(USER_ID, 0, 2)).thenReturn(new Block<>(Collections.emptyList(), false));

        mockMvc.perform(get("/orders").requestAttr("userId", USER_ID)).andExpect(status().isOk());
    }

    // Partición válida: historial vacío -> bloque sin elementos y sin más páginas
    @Test
    public void findUserOrdersWithoutOrdersReturnsEmptyBlock() throws Exception {
        when(orderService.findUserOrders(USER_ID, 0, 2)).thenReturn(new Block<>(Collections.emptyList(), false));

        mockMvc.perform(get("/orders").requestAttr("userId", USER_ID))
            .andExpect(content().json("{\"items\": [], \"existMoreItems\": false}", true));
    }

    // Partición válida: página llena con más páginas -> existMoreItems = true
    @Test
    public void findUserOrdersWithMorePagesReturnsExistMoreItems() throws Exception {
        when(orderService.findUserOrders(USER_ID, 0, 2))
            .thenReturn(new Block<>(List.of(order(1L, 1, false), order(2L, 2, true)), true));

        mockMvc.perform(get("/orders").requestAttr("userId", USER_ID))
            .andExpect(jsonPath("$.existMoreItems").value(true));
    }

    // Partición válida: cada compra se convierte a OrderDto (fecha como texto, título, total = precio x unidades)
    @Test
    public void findUserOrdersReturnsOrderDtos() throws Exception {
        when(orderService.findUserOrders(USER_ID, 0, 2))
            .thenReturn(new Block<>(List.of(order(1L, 2, false), order(2L, 1, true)), false));

        mockMvc.perform(get("/orders").requestAttr("userId", USER_ID)).andExpect(content().json("""
            {"items": [
               {"id": 1, "date": "2030-05-01T12:00", "movieTitle": "Dune", "units": 2, "totalPrice": 15.00,
                "sessionDate": "2030-05-10T18:30", "delivered": false},
               {"id": 2, "date": "2030-05-01T12:00", "movieTitle": "Dune", "units": 1, "totalPrice": 7.50,
                "sessionDate": "2030-05-10T18:30", "delivered": true}],
             "existMoreItems": false}
            """, true));
    }

    // Partición inválida: page no numérico -> 400
    @Test
    public void findUserOrdersWithNonNumericPageReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/orders").param("page", "uno").requestAttr("userId", USER_ID))
            .andExpect(status().isBadRequest());
    }

    // Valor frontera inválido: page = -1 -> el controlador debería rechazarlo con 400 sin llegar al servicio.
    // FALLA: el controlador no valida page y lo pasa al servicio (misma discrepancia que la issue #4, aquí
    // detectada a nivel de unidad, aislando el controlador)
    @Test
    public void findUserOrdersWithNegativePageReturnsBadRequest() throws Exception {
        // lenient: si el controlador validase page, este stub no llegaría a usarse
        lenient().when(orderService.findUserOrders(USER_ID, -1, 2))
            .thenReturn(new Block<>(Collections.emptyList(), false));

        mockMvc.perform(get("/orders").param("page", "-1").requestAttr("userId", USER_ID))
            .andExpect(status().isBadRequest());
    }

    // Partición inválida: usuario inexistente -> 404
    @Test
    public void findUserOrdersOfNonExistentUserReturnsNotFound() throws Exception {
        when(orderService.findUserOrders(anyLong(), anyInt(), anyInt()))
            .thenThrow(new InstanceNotFoundException("project.entities.user", USER_ID));

        mockMvc.perform(get("/orders").requestAttr("userId", USER_ID)).andExpect(status().isNotFound());
    }

    // ---------- POST /orders/{id}/deliver (deliverTickets) ----------

    // Partición válida: entrega correcta -> 200
    @Test
    public void deliverTicketsReturnsOk() throws Exception {
        deliver(5L, deliverBody(CARD)).andExpect(status().isOk());
    }

    // Partición válida: entrega correcta -> respuesta sin cuerpo
    @Test
    public void deliverTicketsReturnsEmptyBody() throws Exception {
        deliver(5L, deliverBody(CARD)).andExpect(content().string(""));
    }

    // Dato aleatorio: el id de la compra y la tarjeta llegan sin cambios al servicio
    @Test
    public void deliverTicketsPassesOrderIdAndCardToService() throws Exception {
        Long orderId = randomId();

        deliver(orderId, deliverBody(CARD));

        verify(orderService).deliverTickets(orderId, CARD);
    }

    // Valor frontera inferior válido: tarjeta de 1 carácter -> 200
    @Test
    public void deliverTicketsWithOneCharacterCardReturnsOk() throws Exception {
        deliver(5L, deliverBody("1")).andExpect(status().isOk());
    }

    // Valor frontera inválido: tarjeta vacía -> 400
    @Test
    public void deliverTicketsWithEmptyCardReturnsBadRequest() throws Exception {
        deliver(5L, deliverBody("")).andExpect(status().isBadRequest());
    }

    // Valor frontera inválido: tarjeta de 17 caracteres -> 400
    @Test
    public void deliverTicketsWithSeventeenDigitCardReturnsBadRequest() throws Exception {
        deliver(5L, deliverBody(CARD + "9")).andExpect(status().isBadRequest());
    }

    // Partición inválida: sin tarjeta -> el error de campo indica creditCardNum
    @Test
    public void deliverTicketsWithoutCardReturnsCardFieldError() throws Exception {
        deliver(5L, "{}").andExpect(jsonPath("$.fieldErrors[0].fieldName").value("creditCardNum"));
    }

    // Partición inválida: compra inexistente -> 404
    @Test
    public void deliverNonExistentOrderReturnsNotFound() throws Exception {
        doThrow(new InstanceNotFoundException("project.entities.order", 5L))
            .when(orderService).deliverTickets(5L, CARD);

        deliver(5L, deliverBody(CARD)).andExpect(status().isNotFound());
    }

    // Partición inválida: compra inexistente -> mensaje con la entidad "order" traducida
    @Test
    public void deliverNonExistentOrderReturnsNotFoundMessage() throws Exception {
        doThrow(new InstanceNotFoundException("project.entities.order", 5L))
            .when(orderService).deliverTickets(5L, CARD);

        deliver(5L, deliverBody(CARD)).andExpect(jsonPath("$.globalError").value("order with identifier '5' not found"));
    }

    // Partición inválida: la tarjeta no coincide -> 403
    @Test
    public void deliverWithWrongCardReturnsForbidden() throws Exception {
        doThrow(new CreditCardException(5L, "1111")).when(orderService).deliverTickets(anyLong(), anyString());

        deliver(5L, deliverBody("1111")).andExpect(status().isForbidden());
    }

    // Partición inválida: la tarjeta no coincide -> el mensaje incluye la tarjeta y el id de la compra
    @Test
    public void deliverWithWrongCardReturnsCreditCardMessage() throws Exception {
        doThrow(new CreditCardException(5L, "1111")).when(orderService).deliverTickets(anyLong(), anyString());

        deliver(5L, deliverBody("1111")).andExpect(jsonPath("$.globalError")
            .value("card number '1111' does not match the card used for purchase with identifier '5'"));
    }

    // Valor frontera de formato: id de compra 1000 (primer id con 4 cifras). El mensaje debería mostrar el id tal cual.
    // FALLA: OrderController pasa el id (Long) a MessageSource como número, y MessageFormat le aplica separador de
    // miles: "1,000" en inglés ("1.000" en español), en lugar de "1000"
    @Test
    public void deliverWithWrongCardShowsOrderIdWithoutThousandsSeparator() throws Exception {
        doThrow(new CreditCardException(1000L, "1111")).when(orderService).deliverTickets(anyLong(), anyString());

        deliver(1000L, deliverBody("1111")).andExpect(jsonPath("$.globalError")
            .value("card number '1111' does not match the card used for purchase with identifier '1000'"));
    }

    // Partición inválida: entradas ya entregadas -> 403
    @Test
    public void deliverAlreadyDeliveredOrderReturnsForbidden() throws Exception {
        doThrow(new AlreadyDeliveredException()).when(orderService).deliverTickets(5L, CARD);

        deliver(5L, deliverBody(CARD)).andExpect(status().isForbidden());
    }

    // Partición inválida: entradas ya entregadas -> mensaje de AlreadyDeliveredException
    @Test
    public void deliverAlreadyDeliveredOrderReturnsAlreadyDeliveredMessage() throws Exception {
        doThrow(new AlreadyDeliveredException()).when(orderService).deliverTickets(5L, CARD);

        deliver(5L, deliverBody(CARD)).andExpect(jsonPath("$.globalError").value("the tickets are already delivered"));
    }

    // Partición inválida: la sesión de la compra ya empezó -> 403
    @Test
    public void deliverOrderOfStartedSessionReturnsForbidden() throws Exception {
        doThrow(new SessionAlreadyStartedException(2L)).when(orderService).deliverTickets(any(), any());

        deliver(5L, deliverBody(CARD)).andExpect(status().isForbidden());
    }

}
