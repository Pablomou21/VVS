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
import net.jqwik.api.constraints.NumericChars;
import net.jqwik.api.constraints.StringLength;

/**
 * Pruebas de unidad (caja negra) de DeliverOrderParamsDto: creditCardNum no vacío y de 1 a 16 caracteres.
 */
public class DeliverOrderParamsDtoTest {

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

    private static boolean isValid(String creditCardNum) {
        DeliverOrderParamsDto dto = new DeliverOrderParamsDto();
        dto.setCreditCardNum(creditCardNum);
        return validator.validate(dto).isEmpty();
    }

    @Test
    public void setCreditCardNumUpdatesCreditCardNum() {
        DeliverOrderParamsDto dto = new DeliverOrderParamsDto();
        dto.setCreditCardNum("1234");

        assertEquals("1234", dto.getCreditCardNum());
    }

    // Partición inválida: null
    @Test
    public void nullCreditCardIsInvalid() {
        assertFalse(isValid(null));
    }

    // Valor frontera inválido: longitud 0
    @Test
    public void emptyCreditCardIsInvalid() {
        assertFalse(isValid(""));
    }

    // Partición inválida: solo espacios
    @Test
    public void blankCreditCardIsInvalid() {
        assertFalse(isValid(" "));
    }

    // Valor frontera válido: longitud 1
    @Test
    public void oneCharacterCreditCardIsValid() {
        assertTrue(isValid("1"));
    }

    // Valor frontera válido: longitud 16
    @Test
    public void sixteenCharacterCreditCardIsValid() {
        assertTrue(isValid("1234567812345678"));
    }

    // Valor frontera inválido: longitud 17
    @Test
    public void seventeenCharacterCreditCardIsInvalid() {
        assertFalse(isValid("12345678123456789"));
    }

    // Aleatorio: más de 16 dígitos siempre es inválido
    @Property(tries = 30)
    public void creditCardLongerThanSixteenIsInvalid(
            @ForAll @NumericChars @StringLength(min = 17, max = 64) String creditCardNum) {
        assertFalse(isValid(creditCardNum));
    }

}
