package com.banking.customerservice

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import spock.lang.Shared
import spock.lang.Specification

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses

class ArquitecturaSpec extends Specification {

    static final String BASE = 'com.banking.customerservice'

    @Shared
    JavaClasses clases = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(BASE)

    def "el dominio no depende de aplicación, infraestructura ni frameworks"() {
        expect:
        noClasses().that().resideInAPackage("${BASE}.dominio..")
                .should().dependOnClassesThat().resideInAnyPackage(
                "${BASE}.aplicacion..", "${BASE}.infraestructura..",
                // Se permite solo org.springframework.util (Assert) para validar invariantes
                'org.springframework.web..', 'org.springframework.data..', 'org.springframework.stereotype..',
                'org.springframework.context..', 'org.springframework.boot..', 'org.springframework.transaction..',
                'org.springframework.beans..', 'org.springframework.core..',
                'jakarta..', 'com.fasterxml..')
                .allowEmptyShould(true).check(clases)
    }

    def "la aplicación no depende de la infraestructura ni de JPA"() {
        expect:
        noClasses().that().resideInAPackage("${BASE}.aplicacion..")
                .should().dependOnClassesThat().resideInAnyPackage(
                "${BASE}.infraestructura..", 'jakarta.persistence..', 'org.springframework.web..')
                .allowEmptyShould(true).check(clases)
    }

    def "la capa web no toca la persistencia"() {
        expect:
        noClasses().that().resideInAPackage("${BASE}.infraestructura.web..")
                .should().dependOnClassesThat().resideInAPackage("${BASE}.infraestructura.persistencia..")
                .allowEmptyShould(true).check(clases)
    }
}
