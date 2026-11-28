package io.github.woxlo1.exsuperiordungeons.plugin.arch;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Enforces the module rules from AGENTS.md sections 5.1 and 9. */
@AnalyzeClasses(packages = "io.github.woxlo1.exsuperiordungeons")
class ArchitectureTest {

    private static final String CORE = "io.github.woxlo1.exsuperiordungeons.core..";
    private static final String PLATFORM = "io.github.woxlo1.exsuperiordungeons.platform..";

    @ArchTest
    static final ArchRule CORE_HAS_NO_BUKKIT_OR_PAPER = noClasses()
            .that().resideInAPackage(CORE)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.bukkit..", "io.papermc..", "io.github.woxlo1.exsuperiordungeons.api..");

    @ArchTest
    static final ArchRule ADVENTURE_ONLY_IN_CORE_I18N = noClasses()
            .that().resideInAPackage(CORE)
            .and().resideOutsideOfPackages("io.github.woxlo1.exsuperiordungeons.core.i18n..")
            .should().dependOnClassesThat().resideInAPackage("net.kyori..");

    @ArchTest
    static final ArchRule SCHEDULER_ONLY_IN_PLATFORM_MODULES = noClasses()
            .that().resideOutsideOfPackages(PLATFORM)
            .should().dependOnClassesThat().resideInAPackage("org.bukkit.scheduler..");

    @ArchTest
    static final ArchRule NO_NMS = noClasses()
            .should().dependOnClassesThat().resideInAPackage("net.minecraft..");

    @ArchTest
    static final ArchRule PAPER_DOES_NOT_REFERENCE_FOLIA = noClasses()
            .that().resideInAPackage("io.github.woxlo1.exsuperiordungeons.platform.paper..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "io.github.woxlo1.exsuperiordungeons.platform.folia..",
                    "io.papermc.paper.threadedregions..");
}
