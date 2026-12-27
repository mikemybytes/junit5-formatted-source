package com.mikemybytes.junit5.formatted;

import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FormattedSourceDataTest {

    @Test
    void shouldRejectFormattedSourceWithBothLinesAndTextBlock() throws Exception {
        FormattedSource annotation = getAnnotation("formattedSource", FormattedSource.class);

        var exception = assertThrows(IllegalArgumentException.class, () -> FormattedSourceData.from(annotation));

        assertEquals(
                "Test cases must be provided with either `lines` or `textBlock` but not both",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectFormattedSourceTestWithBothLinesAndTextBlock() throws Exception {
        FormattedSourceTest annotation = getAnnotation("formattedSourceTest", FormattedSourceTest.class);

        var exception = assertThrows(IllegalArgumentException.class, () -> FormattedSourceData.from(annotation));

        assertEquals(
                "Test cases must be provided with either `lines` or `textBlock` but not both",
                exception.getMessage()
        );
    }

    private static <A extends Annotation> A getAnnotation(String methodName, Class<A> type) throws Exception {
        return BothLinesAndTextBlock.class
                .getDeclaredMethod(methodName, String.class, String.class)
                .getAnnotation(type);
    }

    /**
     * Private, so that JUnit doesn't try to execute the (invalid) test method below.
     */
    private static class BothLinesAndTextBlock {

        @FormattedSource(format = "{0} - {1}", lines = "x - y", textBlock = "a - b")
        void formattedSource(String a, String b) {
        }

        @FormattedSourceTest(format = "{0} - {1}", lines = "x - y", textBlock = "a - b")
        void formattedSourceTest(String a, String b) {
        }

    }

}
