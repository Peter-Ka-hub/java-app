package com.example.demo;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureTest {

    private static JavaClasses productionClasses;

    @BeforeAll
    static void importProductionClasses() {
        productionClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.example.demo");
    }

    @Test
    void detectsAllModulesAndVerifiesTheirBoundaries() {
        var modules = ApplicationModules.of(DemoApplication.class);

        assertThat(modules.stream().map(module -> module.getIdentifier().toString()))
                .containsExactlyInAnyOrder("school", "user", "subject", "grade", "api", "shared");
        modules.verify();
    }

    @Test
    void domainDependsOnlyOnJavaAndDomainTypes() {
        classes().that().resideInAPackage("..internal.domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..internal.domain..")
                .check(productionClasses);
    }

    @Test
    void hexagonalApplicationDoesNotDependOnWebOrPersistenceAdapters() {
        noClasses().that().resideInAPackage("..internal.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..internal.adapter..", "..internal.persistence..", "com.example.demo.api.generated..",
                        "jakarta.persistence..", "org.springframework.data.jpa..", "org.springframework.data.repository..",
                        "org.springframework.web..", "org.springframework.http..")
                .check(productionClasses);
    }

    @Test
    void generatedApiTypesStayAtTheWebBoundary() {
        noClasses().that().resideOutsideOfPackages(
                        "..internal.web..", "..internal.adapter.in.web..",
                        "com.example.demo.api.generated..", "com.example.demo.api.error..",
                        "com.example.demo.api.ping..")
                .should().dependOnClassesThat().resideInAPackage("com.example.demo.api.generated..")
                .check(productionClasses);
    }

    @Test
    void webAdaptersDoNotUsePersistenceDirectly() {
        noClasses().that().resideInAnyPackage("..internal.web..", "..internal.adapter.in.web..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..internal.persistence..", "..internal.adapter.out..", "jakarta.persistence..",
                        "org.springframework.data.jpa..")
                .check(productionClasses);
    }
}
