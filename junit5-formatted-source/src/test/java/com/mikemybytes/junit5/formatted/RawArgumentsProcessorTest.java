package com.mikemybytes.junit5.formatted;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RawArgumentsProcessorTest {

    @Test
    void failsWithMessageWhenFormatHasNoArgumentPlaceholders() {
        // given: a format without argument placeholders produces no arguments (#104)
        List<String> noArguments = List.of();
        // when
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> RawArgumentsProcessor.testCaseName().apply("no placeholders", noArguments)
        );
        // then
        assertEquals("Format must contain at least one argument placeholder", exception.getMessage());
    }

}
