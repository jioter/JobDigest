package dev.jobdigest.test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {
    private static final JavaClasses JOB_DIGEST_CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("dev.jobdigest");

    private static final ArchRule DOMAIN_IS_INDEPENDENT_OF_APPLICATION_AND_ADAPTERS = noClasses()
            .that().resideInAPackage("dev.jobdigest.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.jobdigest.application..",
                    "dev.jobdigest.client..",
                    "dev.jobdigest.config..",
                    "dev.jobdigest.integration..",
                    "dev.jobdigest.source..");

    private static final ArchRule LOWER_LEVEL_PACKAGES_DO_NOT_DEPEND_ON_APPLICATION = noClasses()
            .that().resideInAnyPackage(
                    "dev.jobdigest.client..",
                    "dev.jobdigest.config..",
                    "dev.jobdigest.integration..",
                    "dev.jobdigest.source..",
                    "dev.jobdigest.util..")
            .should().dependOnClassesThat().resideInAPackage("dev.jobdigest.application..");

    private static final ArchRule MAIN_DEPENDENCIES_ARE_LIMITED_TO_BOOTSTRAP_AND_PLATFORM = classes()
            .that().haveFullyQualifiedName("dev.jobdigest.Main")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                    "dev.jobdigest.application..",
                    "org.slf4j..",
                    "java..");

    @Test
    void domainRemainsIndependentOfApplicationAndAdapters() {
        DOMAIN_IS_INDEPENDENT_OF_APPLICATION_AND_ADAPTERS.check(JOB_DIGEST_CLASSES);
    }

    @Test
    void lowerLevelPackagesDoNotDependOnApplication() {
        LOWER_LEVEL_PACKAGES_DO_NOT_DEPEND_ON_APPLICATION.check(JOB_DIGEST_CLASSES);
    }

    @Test
    void mainDependenciesAreLimitedToBootstrapAndPlatform() {
        MAIN_DEPENDENCIES_ARE_LIMITED_TO_BOOTSTRAP_AND_PLATFORM.check(JOB_DIGEST_CLASSES);
    }
}