package es.udc.paproject.backend.rest.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import es.udc.paproject.backend.model.exceptions.DuplicateInstanceException;
import es.udc.paproject.backend.model.exceptions.InstanceNotFoundException;
import es.udc.paproject.backend.model.exceptions.PermissionException;
import es.udc.paproject.backend.model.exceptions.SessionAlreadyStartedException;
import es.udc.paproject.backend.testutil.RestUnitTestSupport;

/**
 * Pruebas de unidad (caja negra) de CommonControllerAdvice: cada manejador construye el ErrorsDto con el mensaje
 * internacionalizado de messages_*.properties (MessageSource real, como en la aplicación).
 * Los códigos HTTP de cada manejador se comprueban a través de los controladores, en los *ControllerTest.
 */
public class CommonControllerAdviceTest {

    private static final Locale EN = Locale.ENGLISH;
    private static final Locale ES = new Locale("es");

    private CommonControllerAdvice advice;

    @BeforeEach
    public void setUp() {
        advice = RestUnitTestSupport.commonControllerAdvice(RestUnitTestSupport.messageSource());
    }

    private static MethodArgumentNotValidException validationException(String... fieldsAndMessages) throws Exception {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new Object(), "dto");
        for (int i = 0; i < fieldsAndMessages.length; i += 2) {
            result.addError(new FieldError("dto", fieldsAndMessages[i],
                fieldsAndMessages[i + 1]));
        }
        MethodParameter parameter = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);
        return new MethodArgumentNotValidException(parameter, result);
    }

    // ---------- InstanceNotFoundException ----------

    // Partición: entidad user en inglés
    @Test
    public void instanceNotFoundMessageInEnglish() {
        ErrorsDto errors = advice.handleInstanceNotFoundException(
            new InstanceNotFoundException("project.entities.user", 3L), EN);

        assertEquals("user with identifier '3' not found", errors.getGlobalError());
    }

    // Partición: entidad order en español
    @Test
    public void instanceNotFoundMessageInSpanish() {
        ErrorsDto errors = advice.handleInstanceNotFoundException(
            new InstanceNotFoundException("project.entities.order", 3L), ES);

        assertEquals("no existe compra con identificador '3'", errors.getGlobalError());
    }

    // Valor frontera de formato: id de 4 cifras -> se muestra sin separador de miles (la clave se pasa como texto)
    @Test
    public void instanceNotFoundMessageShowsIdWithoutThousandsSeparator() {
        ErrorsDto errors = advice.handleInstanceNotFoundException(
            new InstanceNotFoundException("project.entities.session", 1000L), EN);

        assertEquals("session with identifier '1000' not found", errors.getGlobalError());
    }

    // Partición: nombre de entidad sin traducción -> se usa la propia clave como texto por defecto
    @Test
    public void instanceNotFoundWithUnknownEntityUsesKey() {
        ErrorsDto errors = advice.handleInstanceNotFoundException(new InstanceNotFoundException("desconocida", 1L), EN);

        assertEquals("desconocida with identifier '1' not found", errors.getGlobalError());
    }

    // ---------- DuplicateInstanceException ----------

    @Test
    public void duplicateInstanceMessageInEnglish() {
        ErrorsDto errors = advice.handleDuplicateInstanceException(
            new DuplicateInstanceException("project.entities.user", "ana"), EN);

        assertEquals("user 'ana' already exists", errors.getGlobalError());
    }

    @Test
    public void duplicateInstanceMessageInSpanish() {
        ErrorsDto errors = advice.handleDuplicateInstanceException(
            new DuplicateInstanceException("project.entities.user", "ana"), ES);

        assertEquals("ya existe usuario 'ana'", errors.getGlobalError());
    }

    // ---------- PermissionException ----------

    @Test
    public void permissionMessageInEnglish() {
        assertEquals("operation not permitted",
            advice.handlePermissionException(new PermissionException(), EN).getGlobalError());
    }

    @Test
    public void permissionMessageInSpanish() {
        assertEquals("operación no permitida",
            advice.handlePermissionException(new PermissionException(), ES).getGlobalError());
    }

    // ---------- SessionAlreadyStartedException ----------

    // Valor frontera de formato: id 999 (3 cifras) -> correcto
    @Test
    public void sessionAlreadyStartedMessageWithThreeDigitId() {
        ErrorsDto errors = advice.handleSessionAlreadyStartedException(new SessionAlreadyStartedException(999L), EN);

        assertEquals("session with identifier '999' already started", errors.getGlobalError());
    }

    // Valor frontera de formato: id 1000 (4 cifras). Debería mostrarse "1000", como en InstanceNotFoundException.
    // FALLA: el id se pasa a MessageFormat como número (no como texto) y se formatea con separador de miles: "1,000"
    @Test
    public void sessionAlreadyStartedMessageShowsIdWithoutThousandsSeparator() {
        ErrorsDto errors = advice.handleSessionAlreadyStartedException(new SessionAlreadyStartedException(1000L), EN);

        assertEquals("session with identifier '1000' already started", errors.getGlobalError());
    }

    // ---------- MethodArgumentNotValidException ----------

    // Partición: un campo erróneo -> un FieldErrorDto con su nombre
    @Test
    public void validationErrorContainsFieldName() throws Exception {
        ErrorsDto errors = advice.handleMethodArgumentNotValidException(validationException("email", "no válido"));

        assertEquals("email", errors.getFieldErrors().get(0).getFieldName());
    }

    // Partición: un campo erróneo -> el FieldErrorDto lleva el mensaje del validador
    @Test
    public void validationErrorContainsMessage() throws Exception {
        ErrorsDto errors = advice.handleMethodArgumentNotValidException(validationException("email", "no válido"));

        assertEquals("no válido", errors.getFieldErrors().get(0).getMessage());
    }

    // Partición: varios campos erróneos -> un FieldErrorDto por campo
    @Test
    public void validationErrorsContainOneEntryPerField() throws Exception {
        ErrorsDto errors = advice.handleMethodArgumentNotValidException(
            validationException("email", "a", "firstName", "b", "lastName", "c"));

        assertEquals(3, errors.getFieldErrors().size());
    }

    // Partición: errores de validación -> no hay error global
    @Test
    public void validationErrorsHaveNoGlobalError() throws Exception {
        assertNull(advice.handleMethodArgumentNotValidException(validationException("email", "a")).getGlobalError());
    }

    // Valor frontera: sin errores de campo -> lista vacía
    @Test
    public void validationWithoutFieldErrorsHasEmptyList() throws Exception {
        assertTrue(advice.handleMethodArgumentNotValidException(validationException()).getFieldErrors().isEmpty());
    }

}
