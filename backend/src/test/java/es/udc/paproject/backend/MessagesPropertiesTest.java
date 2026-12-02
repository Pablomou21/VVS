package es.udc.paproject.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de los ficheros de mensajes internacionalizados (messages_{es,en,gl}.properties),
 * que usan el MessageSource y el validador de la capa REST.
 *
 * Derivadas de Checkstyle (TranslationCheck), que informa de claves que están en un idioma y faltan en otro.
 */
public class MessagesPropertiesTest {

    private static Set<String> keys(String language) throws Exception {
        Properties properties = new Properties();
        try (InputStream in = MessagesPropertiesTest.class.getResourceAsStream("/messages_" + language + ".properties")) {
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties.stringPropertyNames();
    }

    // Partición: español frente a inglés -> mismas claves
    @Test
    public void spanishAndEnglishHaveSameKeys() throws Exception {
        assertEquals(keys("en"), keys("es"));
    }

    // Partición: gallego frente a español -> deberían tener las mismas claves.
    // FALLA: messages_gl.properties define los 6 mensajes de validación (jakarta.validation.constraints.*.message)
    // que no existen en messages_es ni en messages_en, así que los errores de validación usan textos propios en
    // gallego y los genéricos de Hibernate Validator en español e inglés
    @Test
    public void galicianAndSpanishHaveSameKeys() throws Exception {
        assertEquals(keys("es"), keys("gl"));
    }

    // Todos los nombres de entidad que usan los servicios en InstanceNotFoundException deben estar traducidos.
    // FALLA: falta project.entities.movie (MovieServiceImpl.findMovieById la usa); por eso el mensaje de error de
    // GET /movies/{id} muestra la clave sin traducir (ver MovieControllerTest)
    @Test
    public void everyEntityNameUsedByServicesIsTranslated() throws Exception {
        assertTrue(keys("es").containsAll(
            Set.of("project.entities.user", "project.entities.order", "project.entities.session",
                "project.entities.movie")));
    }

}
