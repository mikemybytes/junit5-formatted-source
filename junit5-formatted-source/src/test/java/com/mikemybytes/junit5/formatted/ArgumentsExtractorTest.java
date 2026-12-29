package com.mikemybytes.junit5.formatted;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ArgumentsExtractorTest {

    @ParameterizedTest
    @MethodSource("linesWithLineBreaks")
    void rejectsLineBreaksInsideQuotedArguments(FormattedSourceData data, String line) {
        var specification = FormatAnalyzers.from(data).analyze(data.getFormatString(), 2);
        var extractor = new ArgumentsExtractor(data, specification, RawArgumentsProcessor.passThrough());

        var exception = assertThrows(IllegalArgumentException.class, () -> extractor.extract(line));
        assertEquals("Input does not match the expected format", exception.getMessage());
    }

    static Stream<Arguments> linesWithLineBreaks() throws NoSuchMethodException {
        var annotation = ArgumentsExtractorTest.class.getDeclaredMethod("example", String.class, String.class)
                .getAnnotation(FormattedSource.class);
        var data = FormattedSourceData.from(annotation);
        return data.getLines().stream().map(line -> Arguments.of(data, line));
    }

    @FormattedSource(format = "{0} - {1}", lines = {
            "a - 'b\nc'", "a - 'b\rc'", "a - 'b\u0085c'", "a - 'b\u2028c'", "a - 'b\u2029c'"
    })
    private void example(String a, String b) {
    }

}
