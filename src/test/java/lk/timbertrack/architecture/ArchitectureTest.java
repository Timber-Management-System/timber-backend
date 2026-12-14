package lk.timbertrack.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import java.util.List;

/**
 * The layered architecture, checked on every build (docs/02-architecture.md).
 * If this test fails, move the code to the right layer; do not change the rule.
 */
@AnalyzeClasses(packages = "lk.timbertrack", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    static final List<String> MODULES = List.of("useraccess", "admin", "licence", "site", "felling", "transport", "sawmill", "inventory", "sales", "procurement", "finance", "reporting");

    @ArchTest
    static final ArchRule controllersDoNotUseRepositories = noClasses().that().resideInAPackage("..api..")
            .should().dependOnClassesThat().resideInAPackage("..repository..")
            .because("controllers call services; services call repositories");

    @ArchTest
    static final ArchRule domainIsInnermost = noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("..api..", "..service..")
            .because("entities must not know about HTTP or services");

    @ArchTest
    static final ArchRule repositoriesOnlyFromServices = classes().that().resideInAPackage("..repository..")
            .should().onlyHaveDependentClassesThat().resideInAnyPackage("..service..", "..repository..")
            .because("only services use repositories");

    @ArchTest
    static final ArchRule coreDoesNotDependOnModules = noClasses().that().resideInAPackage("lk.timbertrack.core..")
            .should().dependOnClassesThat().resideInAnyPackage(MODULES.stream().map(m -> "lk.timbertrack." + m + "..").toArray(String[]::new))
            .because("core is shared by every module and must not depend on any of them");

    @ArchTest
    static final ArchRule businessRulesArePure = noClasses().that().resideInAPackage("lk.timbertrack.businessrules..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..", "..repository..", "..api..")
            .because("business rules are plain Java functions that are easy to test");

    @ArchTest
    static final ArchRule controllersLiveInApi = classes().that().haveSimpleNameEndingWith("Controller").and().resideOutsideOfPackage("lk.timbertrack.core..")
            .should().resideInAPackage("..api..");

    /** A module's repositories are private to that module: other modules call its services instead. */
    @ArchTest
    static void repositoriesStayInTheirModule(JavaClasses classes) {
        for (String module : MODULES) {
            noClasses().that().resideOutsideOfPackage("lk.timbertrack." + module + "..")
                    .should().dependOnClassesThat().resideInAPackage("lk.timbertrack." + module + "..repository..")
                    .because("other modules must use the " + module + " services, not its repositories")
                    .check(classes);
        }
    }
}
