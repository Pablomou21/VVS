# Análisis de cobertura JaCoCo

## Ejecución

- Comando: `mvn clean test jacoco:report "-Dmaven.test.failure.ignore=true"`, con MySQL en marcha (bases de datos `paproject` y `paprojecttest`).
- JaCoCo: `0.8.14`; Surefire usa `forkCount=1` en el `pom.xml` (con `forkCount=0` JaCoCo no puede engancharse a los tests).
- El informe analiza las 51 clases de producción del backend.
- HTML: `target/site/jacoco/index.html`; XML: `target/site/jacoco/jacoco.xml`.
- El fichero de ejecución se configura como `target/jacoco.exec` y `append=false`, para que cada ejecución mida únicamente la suite actual.

**Nota de entorno (Java 25).** El proyecto está pensado para Java 21. Con un JDK 25, el Byte Buddy 1.14.19 que trae Spring Boot 3.3.8 no puede instrumentar `BCryptPasswordEncoder`, y los tests de Mockito dan error (`Mockito cannot mock this class`) aunque el código esté bien. Con JDK 25 hay que ejecutar con la variable `JAVA_TOOL_OPTIONS=-Dnet.bytebuddy.experimental=true`; con JDK 21 no hace falta.

Se ejecutaron **806 tests: 25 fallos, 2 errores y 0 omitidos**. El parámetro `maven.test.failure.ignore` permite llegar a la generación del informe, pero **`BUILD SUCCESS` no significa que la suite esté verde**. Los 27 tests que fallan son intencionados: cada uno detecta un bug ya reportado y no se debe "arreglar" el test.

| Test que falla | Issue |
|---|---|
| `OrderTest.orderWithNonPositiveUnitsIsRejected` | [#1](https://github.com/Pablomou21/VVS/issues/1) |
| `RoomTest.roomWithNonPositiveCapacityIsRejected` | [#2](https://github.com/Pablomou21/VVS/issues/2) |
| `RoomTest.roomWithEmptyNameIsRejected` | [#3](https://github.com/Pablomou21/VVS/issues/3) |
| `OrderControllerIntegrationTest.testFindUserOrdersNegativePageReturnsBadRequest` (error) y `OrderControllerTest.findUserOrdersWithNegativePageReturnsBadRequest` | [#4](https://github.com/Pablomou21/VVS/issues/4) |
| `OrderServiceImplTest.buyTicketsWithZeroTicketsIsRejected` y `buyTicketsWithNegativeTicketsIsRejected` | [#13](https://github.com/Pablomou21/VVS/issues/13) |
| `OrderServiceIntegrationTest.testBuyTicketsWithNonPositiveTickets` y `testBuyTicketsWithZeroTickets` | [#13](https://github.com/Pablomou21/VVS/issues/13) |
| `UserControllerIntegrationTest.testLoginFromServiceTokenWithoutTokenReturnsUnauthorized` | [#14](https://github.com/Pablomou21/VVS/issues/14) |
| `MovieServiceIntegrationTest.testViewBillboardExcludesSessionAtStartOfNextDay` | [#16](https://github.com/Pablomou21/VVS/issues/16) |
| `MovieTest.movieWithNonPositiveDurationIsRejected` | [#21](https://github.com/Pablomou21/VVS/issues/21) |
| `MovieTest.movieWithEmptyTitleIsRejected` | [#22](https://github.com/Pablomou21/VVS/issues/22) |
| `MovieControllerTest.findNonExistentMovieReturnsTranslatedEntityName` y `MessagesPropertiesTest.everyEntityNameUsedByServicesIsTranslated` | [#27](https://github.com/Pablomou21/VVS/issues/27) |
| `CommonControllerAdviceTest.sessionAlreadyStartedMessageShowsIdWithoutThousandsSeparator` | [#28](https://github.com/Pablomou21/VVS/issues/28) |
| `OrderControllerTest.deliverWithWrongCardShowsOrderIdWithoutThousandsSeparator` | [#29](https://github.com/Pablomou21/VVS/issues/29) |
| `UserControllerTest.loginWithNullUserNameReturnsUserNameFieldError` y `LoginParamsDtoTest.setUserNameAcceptsNull` | [#30](https://github.com/Pablomou21/VVS/issues/30) |
| `UserDtoTest.setFirstNameAcceptsNull` | [#31](https://github.com/Pablomou21/VVS/issues/31) |
| `UserControllerTest.signUpReturnsLocationOfCreatedUser` | [#32](https://github.com/Pablomou21/VVS/issues/32) |
| `JwtGeneratorImplTest.getInfoReturnsUserIdLargerThanInteger` (error) | [#33](https://github.com/Pablomou21/VVS/issues/33) |
| `JwtFilterTest.internalErrorReadingTokenIsNotReportedAsUnauthorized` | [#34](https://github.com/Pablomou21/VVS/issues/34) |
| `BlockTest.blockIsNotModifiedWhenOriginalListChanges` | [#35](https://github.com/Pablomou21/VVS/issues/35) |
| `MovieConversorTest.constructorIsPrivate` y `SessionConversorTest.constructorIsPrivate` | [#36](https://github.com/Pablomou21/VVS/issues/36) |
| `MessagesPropertiesTest.galicianAndSpanishHaveSameKeys` | [#37](https://github.com/Pablomou21/VVS/issues/37) |

## Evolución respecto a las mediciones anteriores

| Medición | Tests | Líneas | Ramas | Métodos |
|---|---:|---:|---:|---:|
| 5-nov | 285 | 87,0 % | 97,4 % | 84,1 % |
| Antes de los tests REST unitarios | 450 | 87,0 % (590/678) | 97,4 % (74/76) | 84,1 % (244/290) |
| **Actual** | **806** | **99,1 % (672/678)** | **98,7 % (75/76)** | **99,0 % (287/290)** |

La subida viene sobre todo de:

- los tests unitarios de la capa REST: 17 ficheros de DTOs, controladores con MockMvc standalone y `rest/common`;
- los tests de todas las excepciones de `model.exceptions`.

Entre los DTOs, los tests de `UserDto` con `userName == null` cubren la rama que faltaba. El constructor protegido de `InstanceException` también queda cubierto, mediante una subclase anónima en `InstanceExceptionTest`.

## Resultado global

| Métrica | Cubierto | Total | Cobertura |
|---|---:|---:|---:|
| Líneas | 672 | 678 | 99,1 % |
| Ramas | 75 | 76 | 98,7 % |
| Instrucciones | 2.406 | 2.417 | 99,5 % |
| Métodos | 287 | 290 | 99,0 % |
| Clases | 51 | 51 | 100 % |

## Cobertura por paquete

| Paquete | Líneas | Ramas | Métodos |
|---|---:|---:|---:|
| `model.entities` | 117/117 (100 %) | No aplica | 63/63 (100 %) |
| `model.services` | 130/130 (100 %) | 65/66 (98,5 %) | 26/26 (100 %) |
| `model.exceptions` | 36/36 (100 %) | No aplica | 20/20 (100 %) |
| `rest.controllers` | 51/51 (100 %) | 4/4 (100 %) | 21/21 (100 %) |
| `rest.dtos` | 215/219 (98,2 %) | 2/2 (100 %) | 118/120 (98,3 %) |
| `rest.common` | 114/114 (100 %) | 4/4 (100 %) | 35/35 (100 %) |
| Paquete raíz (`Application`) | 9/11 (81,8 %) | No aplica | 4/5 (80 %) |

Las implementaciones proxy de Spring Data para los DAO se generan en ejecución y no aparecen como clases de producción en el informe JaCoCo. Sus consultas sí se verifican funcionalmente con los tests DAO y de integración.

## Justificación de cobertura inferior al 100 %

Quedan sin cubrir **6 líneas y 1 rama**. No se cubren a propósito, porque hacerlo exigiría tests sin valor o cambiar el código de producción, y la práctica no permite lo segundo.

1. **`MovieConversor.java` líneas 7–8 y `SessionConversor.java` líneas 6–7**: el constructor público implícito de las dos clases de utilidad.
   - Estas clases solo tienen métodos estáticos y nunca deberían instanciarse.
   - El hueco es en sí un defecto, reportado en [#36](https://github.com/Pablomou21/VVS/issues/36) a partir de Checkstyle (`HideUtilityClassConstructor`). Los tests `constructorIsPrivate` lo detectan y fallan.
   - Instanciar las clases en un test solo para cubrir esas líneas no comprobaría nada útil. Al corregir #36 (constructor privado), las líneas pasarían a ser código inalcanzable por diseño.
2. **`Application.java` líneas 15–16**: el método `main` y la llamada a `SpringApplication.run`.
   - Los tests de integración levantan Spring con `@SpringBootTest`, no invocando `main`.
   - Es código de arranque sin lógica de negocio. Cubrirlo exigiría arrancar el servidor completo, con su puerto y conexión real, desde un test.
3. **`MovieServiceImpl.java` línea 68**, rama falsa de `if (!movieSessions.isEmpty())`: es **inalcanzable**.
   - Si `sessions` está vacío, el método retorna antes.
   - Si no lo está, el bucle añade al menos una sesión a `movieSessions`.
   - Ningún test válido puede cubrirla sin cambiar el código.

La cobertura no se ha elevado eliminando ni debilitando tests: los 25 fallos y 2 errores descritos arriba siguen visibles en los informes de Surefire, y cada uno tiene su issue.
