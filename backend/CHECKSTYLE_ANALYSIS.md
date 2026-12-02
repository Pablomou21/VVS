# Análisis estático con Checkstyle

Checkstyle es una herramienta de análisis **estático, de caja blanca y no funcional**: lee el código fuente sin ejecutarlo y comprueba que cumple unas convenciones de estilo y diseño. No detecta si el programa hace lo que debe, sino si el código es legible, coherente y mantenible.

## Ejecución

- Comando: `mvn checkstyle:checkstyle` (no necesita MySQL).
- Plugin: `maven-checkstyle-plugin` 3.6.0, con el motor de Checkstyle que trae.
- Reglas: `sun_checks.xml` (convenciones de Sun, incluidas en el plugin).
- Configuración en el `pom.xml`:
  - `includeTestSourceDirectory=false`: solo se analiza el código de producción.
  - `failsOnError=false` y `failOnViolation=false`: los hallazgos se informan sin romper el build, porque se analizan uno a uno y se convierten en tests o issues.
- Informe: `target/checkstyle-result.xml` (y `target/site/checkstyle.html` con `mvn site`).

## Resultado global

**1565 avisos en 66 ficheros** (51 clases Java más los ficheros `.properties` de mensajes).

| Regla | Avisos | Valoración |
|---|---:|---|
| `MissingJavadocMethod` | 270 | Convención no adoptada por el proyecto |
| `FinalParameters` | 242 | Convención no adoptada |
| `DesignForExtension` | 213 | No aplicable (ver abajo) |
| `RegexpSingleline` (espacios al final de línea) | 178 | Estilo |
| `HiddenField` | 151 | Falso positivo en constructores y setters |
| `LineLength` (> 80) | 141 | Estilo |
| `WhitespaceAround` | 138 | Estilo |
| `JavadocVariable` | 122 | Convención no adoptada |
| `FileTabCharacter` | 27 | Estilo (ficheros con tabuladores y espacios mezclados) |
| `ModifierOrder` | 19 | Estilo (`final static` en lugar de `static final`) |
| `MagicNumber` | 14 | Revisado (ver abajo) |
| **`Translation`** | 13 | **Relevante → test + issue** |
| `NewlineAtEndOfFile` | 12 | Estilo |
| `JavadocPackage` | 7 | Convención no adoptada |
| `NeedBraces` | 6 | Estilo (`Block.equals`, generado por el IDE) |
| `AvoidStarImport` | 5 | Estilo |
| `FinalClass` | 3 | Relacionado con el siguiente |
| **`HideUtilityClassConstructor`** | 2 | **Relevante → tests + issue** |
| `UnusedImports` | 1 | Estilo (`MovieDao` importa `List` sin usarlo) |
| `ParameterNumber` | 1 | Aceptable (`SessionDto` tiene 8 campos) |

## Interpretación

La mayoría de los avisos (más del 90 %) vienen de reglas de `sun_checks` que el proyecto no sigue: Javadoc obligatorio, parámetros `final` y líneas de 80 columnas. Arreglarlos no cambia el comportamiento ni reduce el riesgo de errores, así que no se abren issues por ellos. Abrir una issue por cada aviso de estilo mezclaría ruido con las discrepancias reales.

Algunas reglas no son aplicables al proyecto:

- **`DesignForExtension`** pide que los métodos públicos sean `final` o abstractos. En Spring es justo lo contrario: los servicios (`@Transactional`) y las entidades JPA (carga `LAZY`) se envuelven en *proxies* que sobrescriben sus métodos, y un método `final` rompería las transacciones y la carga perezosa.
- **`HiddenField`** salta en todos los constructores y setters del tipo `this.x = x`, que es el patrón estándar de Java.
- **`MagicNumber`**: los números señalados son límites de validación que ya están documentados en las propias anotaciones (`@Max(10)`, `@Size(max = 16)`, `@Size(max = 60)`), el `6` del último día de cartelera, el `60*1000` de minutos a milisegundos y las constantes de `hashCode` generadas por el IDE. Ninguno esconde un error.

## Hallazgos convertidos en tests e issues

### 1. `MovieConversor` y `SessionConversor` tienen constructor público (`HideUtilityClassConstructor`, `FinalClass`)

Los cinco conversores son clases de utilidad con solo métodos estáticos. `OrderConversor`, `UserConversor` y `BillboardEntryConversor` ocultan su constructor (`private`), pero `MovieConversor` y `SessionConversor` lo dejan público, así que se pueden crear instancias que no tienen sentido. Es una incoherencia de diseño dentro de la misma capa.

- Tests (fallan): `MovieConversorTest.constructorIsPrivate` y `SessionConversorTest.constructorIsPrivate`.
- Issue: [#36](https://github.com/Pablomou21/VVS/issues/36).

### 2. Los ficheros de mensajes no tienen las mismas claves (`Translation`)

Checkstyle compara `messages_es`, `messages_en` y `messages_gl`:

- `messages_gl.properties` define 6 mensajes de validación propios (`jakarta.validation.constraints.{NotNull,Size,Email,NotBlank,Min,Max}.message`) que **no existen** en español ni en inglés. Por eso los errores de validación (`fieldErrors`) usan textos del proyecto en gallego y los textos genéricos de Hibernate Validator en los otros dos idiomas.
- Tampoco existe `messages.properties`, el fichero por defecto para idiomas no soportados.

- Test (falla): `MessagesPropertiesTest.galicianAndSpanishHaveSameKeys`.
- Issue: [#37](https://github.com/Pablomou21/VVS/issues/37).

Esta regla no detecta la falta de `project.entities.movie`, porque esa clave falta en los tres ficheros y por tanto no hay diferencia entre ellos. Ese bug se detectó con `MovieControllerTest` y se confirma con `MessagesPropertiesTest.everyEntityNameUsedByServicesIsTranslated`.
