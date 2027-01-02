package com.mikemybytes.junit5.formatted;

import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArgumentsExtractorTest {

    @Test
    void includesLineAndFormatInMismatchError() throws Exception {
        FormattedSourceTest annotation = getAnnotation("mismatchedLine", FormattedSourceTest.class);
        FormattedSourceData data = FormattedSourceData.from(annotation);
        FormatSpecification specification = FormatAnalyzers.from(data)
                .analyze(data.getFormatString(), 2);
        ArgumentsExtractor extractor = new ArgumentsExtractor(
                data,
                specification,
                RawArgumentsProcessor.passThrough()
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> extractor.extract("nope")
        );

        String message = exception.getMessage();
        assertTrue(message.contains("nope"), () -> "The error message does not contain input line. Message: '" + message + "'");
        assertTrue(message.contains("{0} - {1}"), () -> "The error message does not contain format. Message: '" + message + "'");
    }

    private static <A extends Annotation> A getAnnotation(String methodName, Class<A> type) throws Exception {
        return MismatchFixtures.class.getDeclaredMethod(methodName, String.class, String.class).getAnnotation(type);
    }

    /**
     * Private, so that JUnit doesn't try to execute the test method below.
     */
    private static class MismatchFixtures {

        @FormattedSourceTest(format = "{0} - {1}", lines = {"a - b", "nope"})
        void mismatchedLine(String a, String b) {
        }

    }

}