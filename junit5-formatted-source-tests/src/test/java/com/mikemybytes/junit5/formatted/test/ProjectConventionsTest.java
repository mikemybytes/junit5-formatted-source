package com.mikemybytes.junit5.formatted.test;

import com.mikemybytes.junit5.formatted.FormattedSource;
import com.mikemybytes.junit5.formatted.FormattedSourceTest;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.annotation.Testable;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Enforces the project conventions that can be checked automatically. See {@code AGENTS.md} for the complete list.
 */
class ProjectConventionsTest {

    private static final String LIBRARY_PACKAGE = "com.mikemybytes.junit5.formatted";

    // integration tests live in a subpackage of the library package, but are not a part of it
    private static final JavaClasses LIBRARY_CLASSES = new ClassFileImporter()
            .importPackages(LIBRARY_PACKAGE)
            .that(describe("belong to the library", c -> !c.getPackageName().startsWith(LIBRARY_PACKAGE + ".test")));

    @Test
    void onlyAnnotationsArePublic() {
        noClasses()
                .that().doNotBelongToAnyOf(FormattedSource.class, FormattedSourceTest.class)
                .should().bePublic()
                .because("the two annotations are the whole public API, so everything else can change freely"
                        + " without breaking users: make the class package-private")
                .check(LIBRARY_CLASSES);
    }

    @Test
    void libraryDependsOnlyOnJavaAndJUnit() {
        classes()
                .should().onlyDependOnClassesThat()
                .resideInAnyPackage(LIBRARY_PACKAGE + "..", "java..", "org.junit.jupiter..")
                .because("JUnit is the only dependency the library may bring to its users")
                .check(LIBRARY_CLASSES);
    }

    @Test
    void typeConversionIsLeftToJUnit() {
        noClasses()
                .should().dependOnClassesThat().resideInAPackage("org.junit.jupiter.params.converter..")
                .because("the library only extracts strings: JUnit's implicit argument conversion does the rest")
                .check(LIBRARY_CLASSES);
    }

    @Test
    void failuresAreReportedViaPreconditions() {
        noClasses()
                .that().doNotHaveSimpleName("Preconditions")
                .should().callConstructorWhere(describe(
                        "an exception is created",
                        call -> call.getTargetOwner().isAssignableTo(Throwable.class)))
                .because("Preconditions.require keeps failures consistent: use it with a message for user errors"
                        + " (IllegalArgumentException) and without one for internal checks (IllegalStateException)")
                .check(LIBRARY_CLASSES);
    }

    @Test
    void annotationAttributesAreReadOnlyByFormattedSourceData() {
        noClasses()
                .that().doNotHaveSimpleName("FormattedSourceData")
                .should().callMethodWhere(describe(
                        "an attribute of @FormattedSource or @FormattedSourceTest is read",
                        call -> call.getTargetOwner().isEquivalentTo(FormattedSource.class)
                                || call.getTargetOwner().isEquivalentTo(FormattedSourceTest.class)))
                .because("FormattedSourceData.from normalizes both annotations, so that they share the same pipeline")
                .check(LIBRARY_CLASSES);
    }

    @Test
    void annotationsHaveIdenticalAttributes() {
        assertThat(attributesOf(FormattedSourceTest.class))
                .as("@FormattedSourceTest and @FormattedSource must have the same attributes (name, type and default):"
                        + " change both annotations, and both FormattedSourceData.from methods")
                .isEqualTo(attributesOf(FormattedSource.class));
    }

    @Test
    void testNamesDescribeActualBehaviour() {
        ArchRule rule = methods()
                .that().areMetaAnnotatedWith(Testable.class)
                .should().haveNameNotMatching("should([^a-z].*)?")
                .because("tests state how the system works, not how it should work:"
                        + " prefer 'supportsEmptyValues' over 'shouldSupportEmptyValues'");

        // checked separately, as a rule fails when there is nothing to check
        rule.check(new ClassFileImporter().importPath("target/test-classes"));
        rule.check(new ClassFileImporter().importPath("../junit5-formatted-source/target/test-classes"));
    }

    private static Map<String, String> attributesOf(Class<? extends Annotation> annotation) {
        Map<String, String> attributes = new TreeMap<>();
        for (Method attribute : annotation.getDeclaredMethods()) {
            // wrapping in an array allows comparing array defaults by their content
            String defaultValue = Arrays.deepToString(new Object[]{attribute.getDefaultValue()});
            attributes.put(attribute.getName(), attribute.getGenericReturnType() + " default " + defaultValue);
        }
        return attributes;
    }

}
