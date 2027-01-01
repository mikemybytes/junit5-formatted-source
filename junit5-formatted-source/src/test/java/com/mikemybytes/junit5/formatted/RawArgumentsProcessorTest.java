package com.mikemybytes.junit5.formatted;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RawArgumentsProcessorTest {

    @Test
    void namesTestCaseAfterInputLine() {
        List<Object> processed = RawArgumentsProcessor.testCaseName()
                .apply("1 + 2 = 3", new ArrayList<>(Arrays.asList("1", "2", "3")));

        assertEquals("1 + 2 = 3", processed.get(0).toString());
        assertEquals(Arrays.<Object>asList("2", "3"), processed.subList(1, processed.size()));
    }

    @Test
    void failsWithMessageWhenFormatHasNoArgumentPlaceholders() {
        // given: a format without argument placeholders produces no arguments (#104)
        List<String> noArguments = new ArrayList<>();
        // when
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> RawArgumentsProcessor.testCaseName().apply("no placeholders", noArguments)
        );
        // then
        assertEquals("Format must contain at least one argument placeholder", exception.getMessage());
    }

}
