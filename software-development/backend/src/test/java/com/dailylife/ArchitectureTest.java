package com.dailylife;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;

/** NFR-17: no module reads another module's repositories; modules talk through services. */
class ArchitectureTest {

    private static final List<String> MODULES = List.of("auth", "user", "tasks", "calendar", "notes", "dashboard",
            "notifications", "account",
            "goals", "habits", "inbox", "responsibilities", "planner", "review");

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.dailylife");

    @Test
    void repositoriesAreOnlyUsedInsideTheirModule() {
        for (String module : MODULES) {
            String pkg = "com.dailylife." + module + "..";
            noClasses().that().resideOutsideOfPackage(pkg)
                    .should().dependOnClassesThat(resideInAPackage(pkg).and(assignableTo(Repository.class)))
                    .because("modules must use each other's services, not repositories (SADS 11.1)")
                    .check(classes);
        }
    }

    @Test
    void controllersDoNotUseRepositoriesDirectly() {
        noClasses().that().haveSimpleNameEndingWith("Controller")
                .should().dependOnClassesThat(assignableTo(Repository.class))
                .check(classes);
    }
}
