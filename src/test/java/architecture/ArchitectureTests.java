package architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArchitectureTests {
    private static final String REST_ADAPTERS = "..rest..";
    private static final String PERSISTENCE_ADAPTER = "clubmanagement.persistence..";
    private static final String INSEE_ADAPTER = "clubmanagement.insee..";
    private static final String LA_POSTE_ADAPTER = "clubmanagement.laposte..";
    private static final String COMPETITION_PERSISTENCE_ADAPTER = "competition.persistence..";

    private static final String CHESSLIB_ADAPTER = "chessmoves.chesslib..";
    private static final String CHESSLIB = "com.github.bhlangonijr..";
    private static final String CHESS_MOVES_PERSISTENCE_ADAPTER = "chessmoves.persistence..";

    private static final String ACCOUNTS_PERSISTENCE_ADAPTER = "accounts.persistence..";
    private static final String ACCOUNTS_SECURITY_ADAPTER = "accounts.security..";
    private static final String ACCOUNTS_SIGN_IN_ADAPTER = "accounts.signin.security..";
    private static final String SPRING_SECURITY = "org.springframework.security..";

    private static final JavaClasses ACCOUNTS = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("accounts");

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("accounts", "chessmoves", "clubmanagement", "competition", "infrastructure");

    private static final JavaClasses CLUB_MANAGEMENT = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("clubmanagement");

    private static final JavaClasses CHESS_MOVES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("chessmoves");

    private static final JavaClasses BOTH_CONTEXTS = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("clubmanagement", "chessmoves");

    private static final JavaClasses COMPETITION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("competition");

    @Test
    void domain_should_not_depend_on_slices_ports_or_infrastructure() {
        noClasses().that().resideInAPackage("clubmanagement.domain..")
                .should().dependOnClassesThat(
                        resideInAnyPackage("clubmanagement..", "infrastructure..")
                                .and(resideOutsideOfPackage("clubmanagement.domain..")))
                .because("the domain must remain independent of the slices, their ports and the infrastructure")
                .check(CLUB_MANAGEMENT);
    }

    @Test
    void competition_domain_should_not_depend_on_slices_ports_or_infrastructure() {
        noClasses().that().resideInAPackage("competition.domain..")
                .should().dependOnClassesThat(
                        resideInAnyPackage("competition..", "infrastructure..")
                                .and(resideOutsideOfPackage("competition.domain..")))
                .because("the domain must remain independent of the slices, their ports and the infrastructure")
                .check(COMPETITION);
    }

    @Test
    void core_should_not_depend_on_frameworks_or_adapters() {
        noClasses().that().resideInAPackage("clubmanagement..")
                .and().resideOutsideOfPackages(REST_ADAPTERS, PERSISTENCE_ADAPTER, INSEE_ADAPTER, LA_POSTE_ADAPTER)
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "infrastructure..",
                        REST_ADAPTERS, PERSISTENCE_ADAPTER, INSEE_ADAPTER, LA_POSTE_ADAPTER)
                .because("the hexagon's core must not know about Spring or about the adapters around it")
                .check(CLUB_MANAGEMENT);
    }

    @Test
    void competition_core_should_not_depend_on_frameworks_or_adapters() {
        noClasses().that().resideInAPackage("competition..")
                .and().resideOutsideOfPackages(REST_ADAPTERS, COMPETITION_PERSISTENCE_ADAPTER)
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "infrastructure..",
                        REST_ADAPTERS, COMPETITION_PERSISTENCE_ADAPTER)
                .because("the hexagon's core must not know about Spring or about the adapters around it")
                .check(COMPETITION);
    }

    @Test
    void slices_should_not_depend_on_each_other() {
        slices().matching("clubmanagement.(*)..")
                .should().notDependOnEachOther()
                .ignoreDependency(alwaysTrue(), resideInAnyPackage("clubmanagement.domain..", "clubmanagement.ports.."))
                .because("a slice relies only on the shared domain and ports, never on another slice")
                .check(CLUB_MANAGEMENT);
    }

    @Test
    void chessmoves_domain_should_not_depend_on_slices_ports_or_infrastructure() {
        noClasses().that().resideInAPackage("chessmoves.domain..")
                .should().dependOnClassesThat(
                        resideInAnyPackage("chessmoves..", "infrastructure..")
                                .and(resideOutsideOfPackage("chessmoves.domain..")))
                .because("the domain must remain independent of the slices, their ports and the infrastructure")
                .check(CHESS_MOVES);
    }

    @Test
    void chessmoves_core_should_not_depend_on_frameworks_chesslib_or_adapters() {
        noClasses().that().resideInAPackage("chessmoves..")
                .and().resideOutsideOfPackages(REST_ADAPTERS, CHESSLIB_ADAPTER, CHESS_MOVES_PERSISTENCE_ADAPTER)
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "infrastructure..", CHESSLIB, REST_ADAPTERS,
                        CHESSLIB_ADAPTER, CHESS_MOVES_PERSISTENCE_ADAPTER)
                .because("only the chesslib adapter may know chesslib, and the core must not know Spring or the adapters")
                .check(CHESS_MOVES);
    }

    @Test
    void chessmoves_slices_should_not_depend_on_each_other() {
        slices().matching("chessmoves.(*)..")
                .should().notDependOnEachOther()
                .ignoreDependency(alwaysTrue(), resideInAnyPackage("chessmoves.domain..", "chessmoves.ports.."))
                .because("a slice relies only on the shared domain and ports, never on another slice")
                .check(CHESS_MOVES);
    }

    @Test
    void chessmoves_and_clubmanagement_should_not_depend_on_each_other() {
        noClasses().that().resideInAPackage("chessmoves..")
                .should().dependOnClassesThat().resideInAPackage("clubmanagement..")
                .because("the bounded contexts share the JVM, never their model")
                .check(BOTH_CONTEXTS);
        noClasses().that().resideInAPackage("clubmanagement..")
                .should().dependOnClassesThat().resideInAPackage("chessmoves..")
                .because("the bounded contexts share the JVM, never their model")
                .check(BOTH_CONTEXTS);
    }

    @Test
    void competition_should_not_depend_on_clubmanagement() {
        noClasses().that().resideInAPackage("competition..")
                .should().dependOnClassesThat().resideInAPackage("clubmanagement..")
                .because("contexts share their JVM, never their model: until an anticorruption adapter exists, "
                        + "competition ignores clubmanagement (ADR 0027)")
                .check(COMPETITION);
    }

    @Test
    void clubmanagement_should_not_depend_on_competition() {
        noClasses().that().resideInAPackage("clubmanagement..")
                .should().dependOnClassesThat().resideInAPackage("competition..")
                .because("clubmanagement is upstream of competition and never depends on it (ADR 0027)")
                .check(CLUB_MANAGEMENT);
    }

    @Test
    void competition_slices_should_not_depend_on_each_other() {
        slices().matching("competition.(*)..")
                .should().notDependOnEachOther()
                .ignoreDependency(alwaysTrue(), resideInAnyPackage("competition.domain..", "competition.ports.."))
                .because("a slice relies only on the shared domain and ports, never on another slice")
                .check(COMPETITION);
    }

    @Test
    void chessmoves_and_competition_should_not_depend_on_each_other() {
        noClasses().that().resideInAPackage("chessmoves..")
                .should().dependOnClassesThat().resideInAPackage("competition..")
                .because("the bounded contexts share the JVM, never their model")
                .check(CHESS_MOVES);
        noClasses().that().resideInAPackage("competition..")
                .should().dependOnClassesThat().resideInAPackage("chessmoves..")
                .because("the bounded contexts share the JVM, never their model")
                .check(COMPETITION);
    }

    @Test
    void accounts_domain_should_not_depend_on_slices_ports_or_infrastructure() {
        noClasses().that().resideInAPackage("accounts.domain..")
                .should().dependOnClassesThat(
                        resideInAnyPackage("accounts..", "infrastructure..")
                                .and(resideOutsideOfPackage("accounts.domain..")))
                .because("the domain must remain independent of the slices, their ports and the infrastructure")
                .check(ACCOUNTS);
    }

    @Test
    void accounts_core_should_not_depend_on_frameworks_or_adapters() {
        noClasses().that().resideInAPackage("accounts..")
                .and().resideOutsideOfPackages(REST_ADAPTERS, ACCOUNTS_PERSISTENCE_ADAPTER, ACCOUNTS_SECURITY_ADAPTER,
                        ACCOUNTS_SIGN_IN_ADAPTER)
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "infrastructure..", REST_ADAPTERS,
                        ACCOUNTS_PERSISTENCE_ADAPTER, ACCOUNTS_SECURITY_ADAPTER, ACCOUNTS_SIGN_IN_ADAPTER)
                .because("the hexagon's core must not know about Spring or about the adapters around it")
                .check(ACCOUNTS);
    }

    @Test
    void accounts_slices_should_not_depend_on_each_other() {
        slices().matching("accounts.(*)..")
                .should().notDependOnEachOther()
                .ignoreDependency(alwaysTrue(), resideInAnyPackage("accounts.domain..", "accounts.ports.."))
                .because("a slice relies only on the shared domain and ports, never on another slice")
                .check(ACCOUNTS);
    }

    @Test
    void accounts_and_the_business_contexts_should_not_depend_on_each_other() {
        noClasses().that().resideInAPackage("accounts..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("chessmoves..", "clubmanagement..", "competition..")
                .because("who signs in is not part of any business model (ADR 0047)")
                .check(PRODUCTION);
        noClasses().that().resideInAnyPackage("chessmoves..", "clubmanagement..", "competition..")
                .should().dependOnClassesThat().resideInAPackage("accounts..")
                .because("the business contexts know an owner, never an account (ADR 0047)")
                .check(PRODUCTION);
    }

    @Test
    void only_accounts_and_infrastructure_should_know_spring_security() {
        noClasses().that().resideOutsideOfPackages("accounts..", "infrastructure..")
                .should().dependOnClassesThat().resideInAPackage(SPRING_SECURITY)
                .because("authentication stays out of the business contexts (ADR 0047)")
                .check(PRODUCTION);
    }
}
