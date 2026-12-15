package com.empresa.app.test;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;

import org.junit.jupiter.api.DisplayName;

@DisplayName("El dominio com.empresa.app no debe tener atributos públicos")
@AnalyzeClasses(packages = "com.empresa.app")
public class SimpleArchTest {

    @ArchTest
    static final ArchRule fields_should_not_be_public =
        fields()
            .should()
            .notBePublic()
            .because("los atributos no deben ser públicos para mantener el encapsulamiento");
}
