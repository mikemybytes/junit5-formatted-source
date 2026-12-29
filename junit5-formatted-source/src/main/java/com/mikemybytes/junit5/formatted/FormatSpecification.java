package com.mikemybytes.junit5.formatted;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

class FormatSpecification {

    private final Pattern pattern;
    private final List<Integer> argumentsOrder;
    private final List<String> textParts;

    FormatSpecification(Pattern pattern, List<Integer> argumentsOrder, List<String> textParts) {
        this.pattern = pattern;
        this.argumentsOrder = argumentsOrder;
        this.textParts = textParts;
    }

    Pattern getPattern() {
        return pattern;
    }

    List<Integer> getArgumentsOrder() {
        return argumentsOrder;
    }

    // Require the surrounding format literals so that an apostrophe in ordinary text does not open a quote.
    List<Pattern> quotedArgumentPatterns(char quoteCharacter, boolean ignoreWhitespaces) {
        String quote = Pattern.quote(String.valueOf(quoteCharacter));
        String padding = ignoreWhitespaces ? "\\p{javaWhitespace}*" : "";
        // Leave line terminators visible so the format's .* groups still reject multiline arguments.
        String value = padding + quote + "([^" + quote + "\\r\\n\\x85\\u2028\\u2029]*)" + quote + padding;
        List<Pattern> patterns = new ArrayList<>();
        for (int i = 0; i < argumentsOrder.size(); i++) {
            String before = (i == 0 ? "^" : "") + Pattern.quote(textParts.get(i));
            String after = Pattern.quote(textParts.get(i + 1)) + (i + 1 == argumentsOrder.size() ? "$" : "");
            patterns.add(Pattern.compile(before + value + "(?=" + after + ")"));
        }
        return patterns;
    }

}
