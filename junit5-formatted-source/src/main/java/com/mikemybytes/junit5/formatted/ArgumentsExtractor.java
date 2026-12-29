package com.mikemybytes.junit5.formatted;

import org.junit.jupiter.params.provider.Arguments;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.mikemybytes.junit5.formatted.Preconditions.require;

/**
 * Extracts test arguments from the provided input.
 */
class ArgumentsExtractor {

    private final FormattedSourceData sourceData;
    private final FormatSpecification formatSpecification;
    private final RawArgumentsProcessor rawArgumentsProcessor;
    private final Pattern quotedArgumentPattern;
    private final char mask;

    ArgumentsExtractor(
            FormattedSourceData sourceData,
            FormatSpecification formatSpecification,
            RawArgumentsProcessor rawArgumentsProcessor) {
        this.sourceData = sourceData;
        this.formatSpecification = formatSpecification;
        this.rawArgumentsProcessor = rawArgumentsProcessor;
        this.quotedArgumentPattern = formatSpecification.quotedArgumentPattern(sourceData.getQuoteCharacter());
        // The mask must not be part of any separator in the format.
        this.mask = (char) IntStream.rangeClosed(0, Character.MAX_VALUE)
                .filter(c -> sourceData.getFormatString().indexOf(c) < 0)
                .findFirst().orElseThrow();
    }

    Arguments extract(String line) {
        var formatMatcher = formatSpecification.getPattern().matcher(hideQuotedValues(line));

        require(formatMatcher.matches(), "Input does not match the expected format");

        List<String> args = formatSpecification.getArgumentsOrder().stream()
                .map(argIndex -> new ArgumentIndexMatcher(argIndex, new FormatArgumentMatcherGroup(argIndex)))
                .sorted(Comparator.comparing(ArgumentIndexMatcher::getIndex))
                .map(aim -> aim.getMatcherGroup().getName())
                .map(name -> line.substring(formatMatcher.start(name), formatMatcher.end(name)))
                .map(this::processArgumentValue)
                .collect(Collectors.toList());

        List<Object> processedArgs = rawArgumentsProcessor.apply(line, args);

        return Arguments.of(processedArgs.toArray());
    }

    // Hide separators only inside whole quoted arguments. Keep the original offsets for extracting the values.
    private String hideQuotedValues(String line) {
        if (formatSpecification.getArgumentsOrder().size() < 2 || line.indexOf(sourceData.getQuoteCharacter()) < 0) {
            return line;
        }
        char[] masked = line.toCharArray();
        var matcher = quotedArgumentPattern.matcher(line);
        while (matcher.find()) {
            for (int group = 1; group <= matcher.groupCount(); group++) {
                int start = matcher.start(group);
                if (start < 0) {
                    continue;
                }
                int end = matcher.end(group);
                // Consume padded pairs even when their contents must remain visible.
                if (sourceData.isIgnoreWhitespaces()
                        || formatSpecification.hasNoPadding(line, group, start - 1, end + 1)) {
                    Arrays.fill(masked, start, end, mask);
                }
                break;
            }
        }
        return new String(masked);
    }

    private String processArgumentValue(String rawValue) {
        require(rawValue != null, "Argument's raw value can't be null");

        String value = rawValue;
        if (sourceData.isIgnoreWhitespaces()) {
            value = value.strip();
        }

        if (value.isEmpty()) {
            // interpreting unquoted empty value as null just like @CsvSource does
            return null;
        }

        String quote = "" + sourceData.getQuoteCharacter();
        if (value.startsWith(quote) && value.endsWith(quote)) {
            value = value.substring(1, value.length() - 1);
        }

        if (sourceData.getNullValues().contains(value)) {
            return null;
        }

        if(value.isEmpty()) {
            return sourceData.getEmptyValue();
        }

        return value;
    }

    /**
     * Represents a tuple containing argument's index (position, starting from zero) and it's respective
     * {@link FormatArgumentMatcherGroup}, to allow capturing its value.
     */
    private static class ArgumentIndexMatcher {
        private final int index;
        private final FormatArgumentMatcherGroup matcherGroup;

        public ArgumentIndexMatcher(int index, FormatArgumentMatcherGroup matcherGroup) {
            this.index = index;
            this.matcherGroup = matcherGroup;
        }

        public int getIndex() {
            return index;
        }

        public FormatArgumentMatcherGroup getMatcherGroup() {
            return matcherGroup;
        }

    }

}
