# Análisis de calidad de las pruebas con PIT (mutación)

PIT (piTest) evalúa **la calidad de los tests, no la del código**. Genera *mutantes*: copias del código de producción con un pequeño cambio (`<` por `<=`, `+` por `-`, devolver `null`, quitar una llamada…). Después ejecuta los tests contra cada mutante:

- **Mutante matado (KILLED):** algún test falla. Los tests detectan ese cambio.
- **Mutante superviviente (SURVIVED):** todos los tests siguen pasando. Hay un comportamiento que ningún test comprueba, aunque las líneas estén cubiertas.
- **Sin cobertura (NO_COVERAGE):** ningún test ejecuta esa línea.

La cobertura de JaCoCo dice qué código *se ejecuta*; PIT dice qué código *se comprueba*.

## Configuración

Comando: `mvn test-compile org.pitest:pitest-maven:mutationCoverage` (requiere MySQL para los tests de integración y `forkCount >= 1`, que ya está en el `pom.xml`). Informe: `target/pit-reports/index.html` y `mutations.xml`.

Cambios hechos en el `pom.xml`:

| Parámetro | Antes | Ahora | Motivo |
|---|---|---|---|
| `targetTests` | `es.udc.paproject.backend.test.*` | `es.udc.paproject.backend.*` | El paquete `...backend.test` no existe, así que PIT no encontraba **ningún** test. |
| `targetClasses` | `model.*` | `model.*` y `rest.*` | Se muta también la capa REST (controladores, DTOs, conversores, JWT). |
| `excludedGroups` | — | `performance` | Excluye los 10 tests JETM, marcados con `@Tag("performance")`. Repiten la operación 60 veces (muy lentos × nº de mutantes), y un mutante que solo hace el código más lento podría superar el umbral y contarse como "matado" sin que ningún test funcional lo detecte, inflando la puntuación. |
| `excludedTestClasses` | — | `ArchitectureTest` | ArchUnit analiza el bytecode sin ejecutar la lógica, así que no puede matar mutantes; excluirlo solo ahorra tiempo. |
| `skipFailingTests` | — | `true` | Los tests que fallan a propósito (cada uno detecta un bug con su issue) harían que PIT se negase a ejecutarse. |
| `threads` | — | `1` | Los tests de integración comparten la BD `paprojecttest`. |

## Resultados

### Ejecución con los tests de unidad (sin BD)

Mutando `model.*` y `rest.*` con todos los tests de unidad (entidades, servicios con Mockito, excepciones, DTOs, conversores, controladores con MockMvc, JWT):

| Métrica | Valor |
|---|---:|
| Mutantes generados | 221 |
| Matados | 215 (**97 %**) |
| Supervivientes | 5 |
| Sin cobertura | 1 |
| Fuerza de los tests (matados / cubiertos) | 98 % |
| Cobertura de líneas de las clases mutadas | 94 % |

| Paquete | Matados | Supervivientes | Sin cobertura |
|---|---:|---:|---:|
| `model` | 104 | 5 | 0 |
| `rest` | 111 | 0 | 1 |

### Ejecución completa (con BD)

Mismos mutantes, pero ejecutando todos los tests del backend: los de unidad, más los de DAO y los de integración de servicios y REST contra MySQL. Ejecución del 02/12/2026 (JDK 25, MySQL 9.5); unos 12 minutos.

| Métrica | Valor |
|---|---:|
| Mutantes generados | 221 |
| Matados | 215 (**97 %**) |
| Supervivientes | 6 |
| Sin cobertura | 0 |
| Fuerza de los tests (matados / cubiertos) | 97 % |
| Cobertura de líneas de las clases mutadas | 98 % (657/669) |
| Tests ejecutados contra los mutantes | 362 (1,64 por mutante) |

| Paquete | Matados | Supervivientes | Sin cobertura |
|---|---:|---:|---:|
| `model` | 104 | 5 | 0 |
| `rest` | 111 | 1 | 0 |

Con los tests de integración, la cobertura de líneas sube del 94 % al 98 % y desaparece el único mutante sin cobertura (`SecurityConfig.securityFilterChain`), que pasa a superviviente. El número de mutantes matados no cambia: los tests de unidad ya mataban todo lo que los de integración pueden matar.

## Mutantes supervivientes y tests derivados

### Primera ejecución: 8 supervivientes → tests nuevos

| Mutante | Por qué sobrevivía | Test añadido |
|---|---|---|
| `JwtGeneratorImpl.generate`, línea 27: `expirationMinutes*60*1000` → división | Los tests generaban un token y lo leían al momento: no comprobaban **cuándo** caduca. | `JwtGeneratorImplTest.tokenExpiresAfterConfiguredMinutes` (lo mata) |
| `Block.hashCode`: devolver 0, condición negada y cambios aritméticos | Solo se comprobaba que dos bloques iguales tienen el mismo `hashCode`, algo que también cumple un `hashCode` constante. | `BlockTest.blocksWithDifferentFlagHaveDifferentHashCode` y `blocksWithDifferentItemsHaveDifferentHashCode` (matan 2) |

### Supervivientes que quedan: mutantes equivalentes

Un mutante equivalente cambia el código, pero no su comportamiento observable. No existe ningún test que pueda matarlo.

- **`Block.hashCode`, 4 mutantes** (`* → /` y `+ → -` en las líneas 29–30, y la condición negada de la 29). En la línea 29, `result` vale 1, y `31 * 1` es igual que `31 / 1`. El resto cambia el **valor** del hash, pero lo cambia igual para objetos iguales, así que el contrato de `hashCode` se sigue cumpliendo. Para matarlos habría que fijar en el test el número exacto que devuelve `hashCode`, lo que acoplaría el test a la implementación y no a su especificación.
- **`MovieServiceImpl.viewBillboard`, línea 53**: cambiar `return billboardEntries` (una `ArrayList` vacía) por `return Collections.emptyList()`. Las dos son listas vacías; el comportamiento es el mismo.

### Superviviente por una limitación de PIT con Spring

- **`SecurityConfig.securityFilterChain`, línea 48** (devolver `null` en lugar de la cadena de filtros). En la ejecución sin BD no tenía cobertura, porque este método solo se ejecuta al arrancar el contexto de Spring. En la ejecución completa sí se cubre, pero sobrevive.

  No es un hueco de los tests. Los tests de integración REST (`UserControllerIntegrationTest`, `OrderControllerIntegrationTest`, `MovieControllerIntegrationTest` y `CinemaFlowIntegrationTest`) comprueban la matriz de permisos por rol (401/403/200), que depende de esa cadena de filtros. Para comprobarlo se repitió PIT solo sobre `SecurityConfig` y solo con `UserControllerIntegrationTest`: no mató **ninguno** de sus 6 mutantes, ni siquiera los de la configuración CORS, que en la ejecución completa sí mata `SecurityConfigTest` (un test de unidad que llama al método directamente).

  La causa es que, en las clases `@Configuration`, Spring crea los beans a través de un *proxy* generado en tiempo de ejecución y guarda en caché el contexto entre tests. PIT no consigue que el contexto use la versión mutada del método, así que los tests de integración se ejecutan siempre con la configuración original. El propio PIT avisa de esta limitación en su salida ("*Project uses Spring, but the Arcmutate Spring plugin is not present*"): el soporte de Spring es una extensión comercial (Arcmutate) que no se ha usado.

## Conclusión

Con la suite completa, PIT mata el 97 % de los mutantes, cubre el 98 % de las líneas mutadas y no deja ningún mutante sin cobertura. De los 6 supervivientes, 5 son equivalentes y el sexto se debe a una limitación de PIT con la configuración de Spring, ya cubierta funcionalmente por los tests de permisos. Esto indica que los tests no solo recorren el código, sino que **comprueban** sus resultados. PIT sirvió para encontrar dos huecos reales (la caducidad del token y la calidad de `Block.hashCode`), que se cerraron con tests nuevos.
