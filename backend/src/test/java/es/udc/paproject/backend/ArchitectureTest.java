package es.udc.paproject.backend;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.GeneralCodingRules;

import jakarta.persistence.Entity;

/**
 * Pruebas de integración estructurales (caja blanca) con ArchUnit.
 *
 * Cada regla comprueba un único aspecto estructural del código de producción (las clases de test no se analizan).
 * Se agrupan por tipo: dependencias entre capas y ciclos, nomenclatura y ubicación, anotaciones y herencia, y
 * reglas generales de código.
 */
@AnalyzeClasses(packages = "es.udc.paproject.backend", importOptions = ImportOption.DoNotIncludeTests.class)
public class ArchitectureTest {

    private static final ArchCondition<JavaClass> IMPLEMENTAR_LA_INTERFAZ_SIN_SUFIJO_IMPL =
        new ArchCondition<JavaClass>("implementar la interfaz con su mismo nombre sin el sufijo 'Impl'") {
            @Override
            public void check(JavaClass clase, ConditionEvents events) {
                String nombre = clase.getName();
                String nombreInterfaz = nombre.substring(0, nombre.length() - "Impl".length());
                boolean implementa = clase.getAllRawInterfaces().stream()
                    .anyMatch(interfaz -> interfaz.getName().equals(nombreInterfaz));
                String mensaje = nombre + (implementa ? " implementa " : " NO implementa ") + nombreInterfaz;
                events.add(new SimpleConditionEvent(clase, implementa, mensaje));
            }
        };

    // -------------------------------------------------------------------------
    // 1. Dependencias entre capas y paquetes
    // -------------------------------------------------------------------------

    /* Estructural (capas): Comprobación de que ninguna clase del modelo depende de la capa REST, es decir, que las
     * dependencias solo van de rest hacia model */
    @ArchTest
    static final ArchRule el_modelo_no_depende_de_rest =
        noClasses().that().resideInAPackage("..model..")
            .should().dependOnClassesThat().resideInAPackage("..rest..");

    /* Estructural (capas): Comprobación de que las entidades y los DAO no dependen de la capa de servicios, que está
     * por encima de ellos (la dependencia con rest ya la cubre el_modelo_no_depende_de_rest) */
    @ArchTest
    static final ArchRule las_entidades_no_dependen_de_los_servicios =
        noClasses().that().resideInAPackage("..model.entities..")
            .should().dependOnClassesThat().resideInAPackage("..model.services..");

    /* Estructural (capas): Comprobación de que las excepciones de negocio solo dependen de Java y de su propio
     * paquete, para que cualquier capa pueda usarlas sin arrastrar dependencias */
    @ArchTest
    static final ArchRule las_excepciones_solo_dependen_de_java_y_de_su_paquete =
        classes().that().resideInAPackage("..model.exceptions..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("..model.exceptions..", "java..");

    /* Estructural (capas): Comprobación de que los DTO no dependen de los controladores que los usan */
    @ArchTest
    static final ArchRule los_dtos_no_dependen_de_los_controladores =
        noClasses().that().resideInAPackage("..rest.dtos..")
            .should().dependOnClassesThat().resideInAPackage("..rest.controllers..");

    /* Estructural (capas): Comprobación de que a los DAO solo se accede desde la capa de servicios. También se permite
     * el acceso desde model.entities porque los propios DAO residen ahí; lo que se prohíbe es que la capa REST (o
     * cualquier otra) los use directamente */
    @ArchTest
    static final ArchRule los_daos_solo_se_usan_desde_servicios_y_su_paquete =
        classes().that().haveSimpleNameEndingWith("Dao")
            .should().onlyBeAccessed().byAnyPackage("..model.services..", "..model.entities..");

    /* Estructural (capas): Comprobación de que el modelo no depende de tecnología web (Spring Web ni la API de
     * servlets), que es responsabilidad exclusiva de la capa REST */
    @ArchTest
    static final ArchRule el_modelo_no_depende_de_tecnologia_web =
        noClasses().that().resideInAPackage("..model..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework.web..", "jakarta.servlet..");

    /* Estructural (capas): Comprobación de que la API de persistencia (JPA) solo se usa en las entidades */
    @ArchTest
    static final ArchRule jpa_solo_se_usa_en_las_entidades =
        noClasses().that().resideOutsideOfPackage("..model.entities..")
            .should().dependOnClassesThat().resideInAPackage("jakarta.persistence..");

    /* Estructural (ciclos): Comprobación de que no hay dependencias cíclicas entre los subpaquetes del backend
     * (model.entities, model.services, rest.controllers, rest.dtos...) */
    @ArchTest
    static final ArchRule no_hay_ciclos_entre_paquetes =
        slices().matching("es.udc.paproject.backend.(*).(*)..").should().beFreeOfCycles();

    // -------------------------------------------------------------------------
    // 2. Nomenclatura y ubicación
    // -------------------------------------------------------------------------

    /* Estructural (ubicación): Comprobación de que las clases *Controller están en rest.controllers */
    @ArchTest
    static final ArchRule los_controladores_estan_en_rest_controllers =
        classes().that().haveSimpleNameEndingWith("Controller")
            .should().resideInAPackage("..rest.controllers..");

    /* Estructural (ubicación): Comprobación de que los *Dao están en model.entities, junto a sus entidades */
    @ArchTest
    static final ArchRule los_daos_estan_en_model_entities =
        classes().that().haveSimpleNameEndingWith("Dao")
            .should().resideInAPackage("..model.entities..");

    /* Estructural (herencia): Comprobación de que los *Dao son interfaces, cuya implementación genera Spring Data */
    @ArchTest
    static final ArchRule los_daos_son_interfaces =
        classes().that().haveSimpleNameEndingWith("Dao")
            .should().beInterfaces();

    /* Estructural (ubicación): Comprobación de que las implementaciones *ServiceImpl están en model.services */
    @ArchTest
    static final ArchRule los_servicios_estan_en_model_services =
        classes().that().haveSimpleNameEndingWith("ServiceImpl")
            .should().resideInAPackage("..model.services..");

    /* Estructural (nomenclatura): Comprobación de que cada clase *Impl de model.services implementa la interfaz con su
     * mismo nombre sin el sufijo (MovieServiceImpl -> MovieService, PermissionCheckerImpl -> PermissionChecker) */
    @ArchTest
    static final ArchRule cada_impl_de_servicio_implementa_su_interfaz =
        classes().that().resideInAPackage("..model.services..").and().haveSimpleNameEndingWith("Impl")
            .should(IMPLEMENTAR_LA_INTERFAZ_SIN_SUFIJO_IMPL);

    /* Estructural (ubicación): Comprobación de que los *Dto están en rest.dtos, o en rest.common los DTO de error
     * comunes a todos los controladores (ErrorsDto, FieldErrorDto) */
    @ArchTest
    static final ArchRule los_dtos_estan_en_rest_dtos_o_rest_common =
        classes().that().haveSimpleNameEndingWith("Dto")
            .should().resideInAnyPackage("..rest.dtos..", "..rest.common..");

    /* Estructural (ubicación): Comprobación de que los *Conversor (entidad -> DTO) están en rest.dtos */
    @ArchTest
    static final ArchRule los_conversores_estan_en_rest_dtos =
        classes().that().haveSimpleNameEndingWith("Conversor")
            .should().resideInAPackage("..rest.dtos..");

    /* Estructural (ubicación): Comprobación de que las clases *Exception están en model.exceptions */
    @ArchTest
    static final ArchRule las_excepciones_estan_en_model_exceptions =
        classes().that().haveSimpleNameEndingWith("Exception")
            .should().resideInAPackage("..model.exceptions..");

    // -------------------------------------------------------------------------
    // 3. Anotaciones y herencia
    // -------------------------------------------------------------------------

    /* Estructural (anotaciones): Comprobación de que los *Controller están anotados con @RestController */
    @ArchTest
    static final ArchRule los_controladores_llevan_rest_controller =
        classes().that().haveSimpleNameEndingWith("Controller")
            .should().beAnnotatedWith(RestController.class);

    /* Estructural (anotaciones): Comprobación de que las implementaciones de model.services están anotadas con
     * @Service */
    @ArchTest
    static final ArchRule las_impl_de_servicio_llevan_service =
        classes().that().resideInAPackage("..model.services..").and().haveSimpleNameEndingWith("Impl")
            .should().beAnnotatedWith(Service.class);

    /* Estructural (anotaciones): Comprobación de que las implementaciones de model.services son transaccionales
     * (@Transactional a nivel de clase) */
    @ArchTest
    static final ArchRule las_impl_de_servicio_llevan_transactional =
        classes().that().resideInAPackage("..model.services..").and().haveSimpleNameEndingWith("Impl")
            .should().beAnnotatedWith(Transactional.class);

    /* Estructural (anotaciones): Comprobación de que las clases de model.entities (que no son DAO ni clases anidadas)
     * están anotadas con @Entity */
    @ArchTest
    static final ArchRule las_entidades_llevan_entity =
        classes().that().resideInAPackage("..model.entities..").and().areTopLevelClasses().and().areNotInterfaces()
            .should().beAnnotatedWith(Entity.class);

    /* Estructural (ubicación): Comprobación de que toda clase anotada con @Entity está en model.entities */
    @ArchTest
    static final ArchRule las_clases_entity_estan_en_model_entities =
        classes().that().areAnnotatedWith(Entity.class)
            .should().resideInAPackage("..model.entities..");

    /* Estructural (herencia): Comprobación de que los *Dao extienden CrudRepository de Spring Data */
    @ArchTest
    static final ArchRule los_daos_extienden_crud_repository =
        classes().that().haveSimpleNameEndingWith("Dao")
            .should().beAssignableTo(CrudRepository.class);

    /* Estructural (herencia): Comprobación de que las clases *Exception heredan de Exception */
    @ArchTest
    static final ArchRule las_excepciones_heredan_de_exception =
        classes().that().haveSimpleNameEndingWith("Exception")
            .should().beAssignableTo(Exception.class);

    // -------------------------------------------------------------------------
    // 4. Reglas generales de código
    // -------------------------------------------------------------------------

    /* Estructural (reglas generales): Comprobación de que ninguna clase escribe en System.out ni en System.err */
    @ArchTest
    static final ArchRule no_se_usan_los_flujos_estandar =
        GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

    /* Estructural (reglas generales): Comprobación de que ninguna clase lanza excepciones genéricas (Exception,
     * RuntimeException, Throwable), sino excepciones específicas */
    @ArchTest
    static final ArchRule no_se_lanzan_excepciones_genericas =
        GeneralCodingRules.NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS;
}
