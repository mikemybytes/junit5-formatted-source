package com.mikemybytes.junit5.formatted.test;

import com.mikemybytes.junit5.formatted.FormattedSource;
import com.mikemybytes.junit5.formatted.FormattedSourceTest;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.assertj.core.presentation.StandardRepresentation;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.annotation.Testable;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Enforces some of the project conventions. See {@code AGENTS.md} for the complete list.
 */
class ProjectConventionsTest {

    // imported by location, so that classes added in unexpected packages are checked too
    private static final JavaClasses LIBRARY_CLASSES = new ClassFileImporter()
            .importUrl(FormattedSource.class.getProtectionDomain().getCodeSource().getLocation());

    @Test
    void onlyAnnotationsArePublic() {
        noClasses()
                .that().areNotAssignableTo(FormattedSource.class).and().areNotAssignableTo(FormattedSourceTest.class)
                .should().bePublic()
                .because("the two annotations are the whole public API, so everything else can change freely"
                        + " without breaking users: make the class package-private")
                .check(LIBRARY_CLASSES);
    }

    @Test
    void libraryDependsOnlyOnJavaAndJUnit() {
        classes()
                .should().onlyDependOnClassesThat()
                .resideInAnyPackage(
                        "com.mikemybytes.junit5.formatted..",
                        "java..",
                        "org.junit.jupiter..",
                        "org.junit.platform.commons.support..")
                .because("JUnit is the only dependency the library may have, and only its APIs meant for extensions"
                        + " should be used")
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
                .should().accessTargetWhere(describe(
                        "an exception is created",
                        access -> access.getTarget().getName().equals("<init>")
                                && access.getTargetOwner().isAssignableTo(Throwable.class)))
                .because("Preconditions.require keeps failures consistent: use it with a message for user errors"
                        + " (IllegalArgumentException) and without one for internal checks (IllegalStateException)")
                .check(LIBRARY_CLASSES);
    }

    @Test
    void annotationAttributesAreReadOnlyByFormattedSourceData() {
        noClasses()
                .that().doNotHaveSimpleName("FormattedSourceData")
                .should().accessTargetWhere(describe(
                        "an attribute of @FormattedSource or @FormattedSourceTest is read",
                        access -> access.getTargetOwner().isEquivalentTo(FormattedSource.class)
                                || access.getTargetOwner().isEquivalentTo(FormattedSourceTest.class)))
                .because("FormattedSourceData.from normalizes both annotations, so that they share the same pipeline")
                .check(LIBRARY_CLASSES);
    }

    @Test
    void allAnnotationAttributesAreUsed() {
        assertThat(attributesReadByFormattedSourceData(FormattedSource.class))
                .as("attributes read by FormattedSourceData.from(FormattedSource)")
                .containsAll(attributesOf(FormattedSource.class).keySet());
        assertThat(attributesReadByFormattedSourceData(FormattedSourceTest.class))
                .as("attributes read by FormattedSourceData.from(FormattedSourceTest)")
                .containsAll(attributesOf(FormattedSourceTest.class).keySet());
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

    private static Set<String> attributesReadByFormattedSourceData(Class<? extends Annotation> annotation) {
        return LIBRARY_CLASSES.get("com.mikemybytes.junit5.formatted.FormattedSourceData")
                .getAccessesFromSelf().stream()
                .filter(access -> access.getTargetOwner().isEquivalentTo(annotation))
                .map(access -> access.getTarget().getName())
                .collect(Collectors.toSet());
    }

    private static Map<String, String> attributesOf(Class<? extends Annotation> annotation) {
        Map<String, String> attributes = new TreeMap<>();
        for (Method attribute : annotation.getDeclaredMethods()) {
            // quotes strings, so that {} differs from {""} and a missing default from "null"
            String defaultValue = StandardRepresentation.STANDARD_REPRESENTATION.toStringOf(attribute.getDefaultValue());
            attributes.put(attribute.getName(), attribute.getGenericReturnType() + " default " + defaultValue);
        }
        return attributes;
    }

}
