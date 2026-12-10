package br.com.gentegestao;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Regras de dependência entre camadas (spec §2, ADR 0001). */
@AnalyzeClasses(packages = "br.com.gentegestao", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule dominioDependeSoDeJavaEDoProprioDominio = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideOutsideOfPackages("java..", "br.com.gentegestao.domain..")
            .because("o domínio é Java puro, sem framework (ADR 0001)");

    @ArchTest
    static final ArchRule aplicacaoNaoDependeDeFrameworkNemDeAdapters = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "tools.jackson..", "com.fasterxml..",
                    "..infrastructure..", "..interfaces..")
            .because("use cases e ports não conhecem Spring nem adapters (ADR 0001)");

    @ArchTest
    static final ArchRule interfacesNaoDependemDeInfraestrutura = noClasses()
            .that().resideInAPackage("..interfaces..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule infraestruturaNaoDependeDeInterfaces = noClasses()
            .that().resideInAPackage("..infrastructure..")
            .should().dependOnClassesThat().resideInAPackage("..interfaces..")
            .allowEmptyShould(true);
}
