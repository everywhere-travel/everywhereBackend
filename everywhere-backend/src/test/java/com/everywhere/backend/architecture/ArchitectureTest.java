package com.everywhere.backend.architecture;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.everywhere.backend", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
  @ArchTest static final ArchRule controladores_no_usan_repositorios =
    noClasses().that().resideInAnyPackage("..api..", "..controller..")
      .should().dependOnClassesThat().resideInAPackage("..repository..");
  @ArchTest static final ArchRule servicios_no_dependen_de_controladores =
    noClasses().that().resideInAPackage("..service..")
      .should().dependOnClassesThat().resideInAnyPackage("..api..", "..controller..");
  @ArchTest static final ArchRule repositorios_no_dependen_de_capas_superiores =
    noClasses().that().resideInAPackage("..repository..")
      .should().dependOnClassesThat().resideInAnyPackage("..service..", "..api..", "..controller..");
}
