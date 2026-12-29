package com.mikemybytes.junit5.formatted;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.regex.Pattern;

class FormatSpecification {

    private final Pattern pattern;
    private final List<Integer> argumentsOrder;
    private final List<String> textParts;

    FormatSpecification(Pattern pattern, List<Integer> argumentsOrder, List<String> textParts) {
        this.pattern = pattern;
        this.argumentsOrder = argumentsOrder;
        // Adjacent greedy placeholders share the same outer boundaries.
        this.textParts = new ArrayList<>();
        for (int i = 0; i < textParts.size(); i++) {
            if (i == 0 || i == textParts.size() - 1 || !textParts.get(i).isEmpty()) {
                this.textParts.add(textParts.get(i));
            }
        }
    }

    Pattern getPattern() {
        return pattern;
    }

    List<Integer> getArgumentsOrder() {
        return argumentsOrder;
    }

    // Match in input order so the closing quote of one argument cannot open another one.
    // Each alternative captures the contents between one pair of surrounding format literals.
    Pattern quotedArgumentPattern(char quoteCharacter) {
        String quote = Pattern.quote(String.valueOf(quoteCharacter));
        String padding = "\\p{javaWhitespace}*";
        // Leave line terminators visible so the format's .* groups still reject multiline arguments.
        String value = padding + quote + "([^" + quote + "\\r\\n\\x85\\u2028\\u2029]*)" + quote + padding;
        StringJoiner alternatives = new StringJoiner("|");
        for (int i = 0; i + 1 < textParts.size(); i++) {
            String before = (i == 0 ? "^" : "") + Pattern.quote(textParts.get(i));
            String after = Pattern.quote(textParts.get(i + 1)) + (i + 2 == textParts.size() ? "$" : "");
            alternatives.add(before + value + "(?=" + after + ")");
        }
        return Pattern.compile(alternatives.toString());
    }

    // A space can itself be the separator. Check the literals immediately next to the quotes.
    boolean hasNoPadding(String line, int group, int start, int end) {
        String before = textParts.get(group - 1);
        String after = textParts.get(group);
        return (group > 1 || start == before.length())
                && line.startsWith(before, start - before.length())
                && line.startsWith(after, end)
                && (group < textParts.size() - 1 || end + after.length() == line.length());
    }

}
