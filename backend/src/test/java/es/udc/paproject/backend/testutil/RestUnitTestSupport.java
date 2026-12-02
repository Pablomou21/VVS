package es.udc.paproject.backend.testutil;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import es.udc.paproject.backend.rest.common.CommonControllerAdvice;

/**
 * Utilidad común para las pruebas de unidad de la capa REST.
 *
 * Construye un MockMvc "standalone": solo se carga el controlador que se prueba, sin contexto de Spring,
 * sin seguridad (JwtFilter) y sin base de datos. Los servicios que usa el controlador se sustituyen por mocks
 * de Mockito. Sí se usan, igual que en la aplicación real:
 * - el MessageSource con los ficheros messages_*.properties (para comprobar los mensajes de error),
 * - el validador de Bean Validation (para comprobar las validaciones de los DTO),
 * - CommonControllerAdvice (para comprobar la traducción de excepciones a códigos HTTP).
 */
public final class RestUnitTestSupport {

    private RestUnitTestSupport() {}

    /** MessageSource configurado igual que el bean de Application. */
    public static MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        return messageSource;
    }

    /** Validador configurado igual que el bean de Application. */
    public static LocalValidatorFactoryBean validator(MessageSource messageSource) {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);
        validator.afterPropertiesSet();
        return validator;
    }

    /** Advice común con el MessageSource real inyectado. */
    public static CommonControllerAdvice commonControllerAdvice(MessageSource messageSource) {
        CommonControllerAdvice advice = new CommonControllerAdvice();
        ReflectionTestUtils.setField(advice, "messageSource", messageSource);
        return advice;
    }

    /**
     * Crea el MockMvc para un controlador cuyas dependencias ya se han inyectado. Las peticiones usan por defecto
     * el idioma inglés, para que los mensajes de error esperados sean deterministas.
     */
    public static MockMvc mockMvc(Object controller, MessageSource messageSource) {
        return MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(commonControllerAdvice(messageSource))
            .setValidator(validator(messageSource))
            .defaultRequest(MockMvcRequestBuilders.get("/").locale(Locale.ENGLISH))
            .build();
    }

}
