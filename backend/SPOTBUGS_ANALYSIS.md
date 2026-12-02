# Análisis estático con SpotBugs

SpotBugs es una herramienta de análisis **estático, de caja blanca y funcional**: analiza el *bytecode* sin ejecutarlo y busca patrones que suelen corresponder a errores, como accesos a `null`, excepciones tragadas, estado mutable expuesto o problemas de serialización.

## Ejecución

- Comando: `mvn compile spotbugs:spotbugs` (no necesita MySQL). Para ver los hallazgos en una interfaz gráfica: `mvn spotbugs:gui`.
- Plugin: `spotbugs-maven-plugin` **4.10.5.0** (SpotBugs 4.10.5). La versión que había en el `pom.xml` (4.8.6.6) no puede leer las clases de un JDK 25 (`Unsupported class file major version 69`), así que se actualizó. Con JDK 21 funcionaban las dos.
- Configuración en el `pom.xml`:
  - `effort=Max`: análisis completo, incluidos los detectores más costosos.
  - `threshold=Low`: se informan todos los niveles de confianza, no solo los altos.
  - `includeTests=false`: solo se analiza el código de producción.
  - `failOnError=false`: los hallazgos se informan sin romper el build.
- Informe: `target/spotbugsXml.xml`.

## Resultado global

**35 hallazgos en 5 tipos.**

| Tipo | Nº | Categoría | Dónde |
|---|---:|---|---|
| `EI_EXPOSE_REP2` | 21 | MALICIOUS_CODE | Constructores y setters que guardan una referencia a un objeto mutable recibido |
| `EI_EXPOSE_REP` | 11 | MALICIOUS_CODE | Getters que devuelven una referencia a un objeto mutable interno |
| `REC_CATCH_EXCEPTION` | 1 | STYLE | `JwtFilter.doFilter` |
| `SE_BAD_FIELD` | 1 | BAD_PRACTICE | `JwtFilter` |
| `SE_NO_SERIALVERSIONID` | 1 | BAD_PRACTICE | `JwtFilter` |

### Distribución de `EI_EXPOSE_REP` / `EI_EXPOSE_REP2` (32)

| Clase | Nº | Valoración |
|---|---:|---|
| `Order`, `Session` (entidades JPA) | 12 | Falso positivo |
| `BillboardEntry` | 6 | Aceptable |
| `ErrorsDto`, `AuthenticatedUserDto`, `BillboardEntryDto`, `BlockDto` (DTOs) | 12 | Falso positivo |
| **`Block`** | 2 | **Relevante → test + issue** |

## Interpretación

- **Entidades JPA** (`Order.getSession`, `Session.getMovie`…): compartir referencias es justo lo que hace un ORM. Las relaciones `@ManyToOne` deben apuntar al mismo objeto gestionado por Hibernate; si se devolviesen copias, se perdería el seguimiento de cambios y la carga perezosa. Falso positivo.
- **DTOs**: son objetos de transporte que Jackson rellena y serializa con getters y setters. No tienen invariantes que proteger. Falso positivo.
- **`BillboardEntry`**: tiene setters, así que es mutable a propósito; el aviso describe su diseño. Aceptable.
- **`SE_BAD_FIELD` / `SE_NO_SERIALVERSIONID` en `JwtFilter`**: `HttpFilter` es `Serializable` por herencia, pero el filtro nunca se serializa (vive dentro del `SecurityFilterChain` de Spring). Falso positivo.

## Hallazgos convertidos en tests e issues

### 1. `JwtFilter` captura `Exception` y lo convierte todo en 401 (`REC_CATCH_EXCEPTION`)

`doFilter` envuelve la lectura del token en `catch (Exception e)` y responde 401. Así, un token inválido (firma incorrecta, caducado, mal formado) recibe 401, que es lo correcto. Pero cualquier **error de programación** también se convierte en 401, queda oculto y no deja traza.

El caso no es teórico: `JwtGeneratorImpl.getInfo` lanza `ClassCastException` con los `userId` mayores que `Integer.MAX_VALUE` (bug detectado por `JwtGeneratorImplTest.getInfoReturnsUserIdLargerThanInteger`). Por culpa de este `catch`, ese usuario recibiría 401 con un token válido y nadie vería el error real.

- Test (falla): `JwtFilterTest.internalErrorReadingTokenIsNotReportedAsUnauthorized`.
- Issue: [#34](https://github.com/Pablomou21/VVS/issues/34).

### 2. `Block` no es inmutable aunque lo parece (`EI_EXPOSE_REP2`)

`Block` no tiene setters y define `equals`/`hashCode`, así que se usa como un valor inmutable. Pero el constructor guarda la lista que recibe sin copiarla: si quien la creó modifica después la lista, el bloque cambia, y con él su `hashCode`.

- Test (falla): `BlockTest.blockIsNotModifiedWhenOriginalListChanges`.
- Issue: [#35](https://github.com/Pablomou21/VVS/issues/35).

## Hallazgos que SpotBugs no detecta

Por revisión de código (no por SpotBugs), `IncorrectLoginException` guarda la contraseña en claro y la expone con `getPassword()`. Ningún detector de SpotBugs señala este patrón; es un límite de la herramienta, que busca patrones de bytecode y no conoce el significado de los datos.
