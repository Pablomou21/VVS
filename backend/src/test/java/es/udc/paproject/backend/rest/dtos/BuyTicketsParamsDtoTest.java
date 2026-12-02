package es.udc.paproject.backend.rest.dtos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.NumericChars;
import net.jqwik.api.constraints.StringLength;

/**
 * Pruebas de unidad (caja negra) de BuyTicketsParamsDto: getters/setters y restricciones de Bean Validation
 * (sessionId obligatorio; numTickets obligatorio entre 1 y 10; creditCardNum no vacío y de 1 a 16 caracteres).
 * Cada test valida solo la propiedad que se prueba (validateProperty).
 */
public class BuyTicketsParamsDtoTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    public static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    public static void closeValidator() {
        factory.close();
    }

    private static boolean numTicketsIsValid(Integer numTickets) {
        BuyTicketsParamsDto dto = new BuyTicketsParamsDto();
        dto.setNumTickets(numTickets);
        return validator.validateProperty(dto, "numTickets").isEmpty();
    }

    private static boolean creditCardIsValid(String creditCardNum) {
        BuyTicketsParamsDto dto = new BuyTicketsParamsDto();
        dto.setCreditCardNum(creditCardNum);
        return validator.validateProperty(dto, "creditCardNum").isEmpty();
    }

    // ---------- getters / setters ----------

    @Test
    public void setSessionIdUpdatesSessionId() {
        BuyTicketsParamsDto dto = new BuyTicketsParamsDto();
        dto.setSessionId(4L);

        assertEquals(4L, dto.getSessionId());
    }

    @Test
    public void setNumTicketsUpdatesNumTickets() {
        BuyTicketsParamsDto dto = new BuyTicketsParamsDto();
        dto.setNumTickets(3);

        assertEquals(3, dto.getNumTickets());
    }

    @Test
    public void setCreditCardNumUpdatesCreditCardNum() {
        BuyTicketsParamsDto dto = new BuyTicketsParamsDto();
        dto.setCreditCardNum("1234");

        assertEquals("1234", dto.getCreditCardNum());
    }

    // ---------- sessionId ----------

    // Partición inválida: sessionId null
    @Test
    public void nullSessionIdIsInvalid() {
        assertFalse(validator.validateProperty(new BuyTicketsParamsDto(), "sessionId").isEmpty());
    }

    // Partición válida: cualquier sessionId no nulo
    @Test
    public void nonNullSessionIdIsValid() {
        BuyTicketsParamsDto dto = new BuyTicketsParamsDto();
        dto.setSessionId(1L);

        assertTrue(validator.validateProperty(dto, "sessionId").isEmpty());
    }

    // ---------- numTickets ----------

    // Partición inválida: numTickets null
    @Test
    public void nullNumTicketsIsInvalid() {
        assertFalse(numTicketsIsValid(null));
    }

    // Valor frontera inválido: 0
    @Test
    public void zeroTicketsIsInvalid() {
        assertFalse(numTicketsIsValid(0));
    }

    // Valor frontera válido: 1
    @Test
    public void oneTicketIsValid() {
        assertTrue(numTicketsIsValid(1));
    }

    // Valor frontera válido: 10
    @Test
    public void tenTicketsIsValid() {
        assertTrue(numTicketsIsValid(10));
    }

    // Valor frontera inválido: 11
    @Test
    public void elevenTicketsIsInvalid() {
        assertFalse(numTicketsIsValid(11));
    }

    // Aleatorio dentro de la partición válida [1, 10]
    @Property(tries = 30)
    public void ticketsBetweenOneAndTenAreValid(@ForAll @IntRange(min = 1, max = 10) int numTickets) {
        assertTrue(numTicketsIsValid(numTickets));
    }

    // Aleatorio dentro de la partición inválida de negativos
    @Property(tries = 30)
    public void negativeTicketsAreInvalid(@ForAll @IntRange(min = Integer.MIN_VALUE, max = -1) int numTickets) {
        assertFalse(numTicketsIsValid(numTickets));
    }

    // Aleatorio dentro de la partición inválida de mayores que 10
    @Property(tries = 30)
    public void moreThanTenTicketsAreInvalid(@ForAll @IntRange(min = 11, max = Integer.MAX_VALUE) int numTickets) {
        assertFalse(numTicketsIsValid(numTickets));
    }

    // ---------- creditCardNum ----------

    // Partición inválida: null
    @Test
    public void nullCreditCardIsInvalid() {
        assertFalse(creditCardIsValid(null));
    }

    // Valor frontera inválido: longitud 0
    @Test
    public void emptyCreditCardIsInvalid() {
        assertFalse(creditCardIsValid(""));
    }

    // Partición inválida: solo espacios (@NotBlank)
    @Test
    public void blankCreditCardIsInvalid() {
        assertFalse(creditCardIsValid("    "));
    }

    // Valor frontera válido: longitud 1
    @Test
    public void oneCharacterCreditCardIsValid() {
        assertTrue(creditCardIsValid("1"));
    }

    // Valor frontera válido: longitud 16
    @Test
    public void sixteenCharacterCreditCardIsValid() {
        assertTrue(creditCardIsValid("1234567812345678"));
    }

    // Valor frontera inválido: longitud 17
    @Test
    public void seventeenCharacterCreditCardIsInvalid() {
        assertFalse(creditCardIsValid("12345678123456789"));
    }

    // Aleatorio: cualquier cadena de dígitos de 1 a 16 caracteres es válida
    @Property(tries = 30)
    public void numericCreditCardUpToSixteenDigitsIsValid(
            @ForAll @NumericChars @StringLength(min = 1, max = 16) String creditCardNum) {
        assertTrue(creditCardIsValid(creditCardNum));
    }

}
