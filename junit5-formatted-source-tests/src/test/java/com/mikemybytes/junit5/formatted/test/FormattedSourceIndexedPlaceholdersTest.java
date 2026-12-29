package com.mikemybytes.junit5.formatted.test;

import com.mikemybytes.junit5.formatted.FormattedSource;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.params.ParameterizedTest;

import static org.assertj.core.api.Assertions.assertThat;

class FormattedSourceIndexedPlaceholdersTest {

    @ParameterizedTest(name = "{0} + {1} = {2}")
    @FormattedSource(format = "{0} + {1} = {2}", lines = {
            "1 + 2 = 3",
            "3 + 4 = 7"
    })
    void supportsSimpleFormat(int a, int b, int c) {
        assertThat(a + b).isEqualTo(c);
    }

    @ParameterizedTest(name = "{0} plus {1} is equal to {2}")
    @FormattedSource(format = "{0} + {1} = {2}", lines = {
            "1 + 2 = 3",
            "3 + 4 = 7"
    })
    void supportsSimpleFormatWithDisplayName(int a, int b, int c, TestInfo info) {
        assertThat(a + b).isEqualTo(c);
        assertThat(info.getDisplayName()).isEqualTo("%d plus %d is equal to %d".formatted(a, b, c));
    }

    @ParameterizedTest
    @FormattedSource(format = "{0} + {1} = {2}", textBlock = """
            1 + 2 = 3
            3 + 4 = 7
            """
    )
    void supportsSimpleTemplateViaTextBlock(int a, int b, int c) {
        assertThat(a + b).isEqualTo(c);
    }

    @ParameterizedTest(name = "{0} maps to {1} and gives {2}")
    @FormattedSource(format = "{0} maps to {1} and gives {2}", lines = {
            "'foo' maps to 'bar' and gives 'xyz'"
    })
    void supportsFullTextFormat(String a, String b, String c) {
        assertThat(a).isEqualTo("foo");
        assertThat(b).isEqualTo("bar");
        assertThat(c).isEqualTo("xyz");
    }

    @ParameterizedTest(name = "example: {0} maps to {1} and gives {2}")
    @FormattedSource(format = "example: {0} maps to {1} and gives {2}", lines = {
            "example: 'foo' maps to 'bar' and gives 'xyz'"
    })
    void supportsFullTextFormatStartingWithText(String a, String b, String c) {
        assertThat(a).isEqualTo("foo");
        assertThat(b).isEqualTo("bar");
        assertThat(c).isEqualTo("xyz");
    }

    @ParameterizedTest(name = "{0} maps to {1} and gives {2} (an example)")
    @FormattedSource(format = "{0} maps to {1} and gives {2} (an example)", lines = {
            "'foo' maps to 'bar' and gives 'xyz' (an example)"
    })
    void supportsFullTextFormatEndingWithText(String a, String b, String c) {
        assertThat(a).isEqualTo("foo");
        assertThat(b).isEqualTo("bar");
        assertThat(c).isEqualTo("xyz");
    }

    @ParameterizedTest
    @FormattedSource(format = "from {1} - {0} - {2} end", lines = "from 'a - b' - 'c - d' - 'e - f' end")
    void keepsSeparatorsInQuotedArgumentsInAnyOrder(String a, String b, String c) {
        assertThat(a).isEqualTo("c - d");
        assertThat(b).isEqualTo("a - b");
        assertThat(c).isEqualTo("e - f");
    }

    @ParameterizedTest
    @FormattedSource(format = "{0} - {1}", lines = "it's - Tom's - turn")
    void keepsApostrophesInUnquotedArguments(String a, String b) {
        assertThat(a).isEqualTo("it's - Tom's");
        assertThat(b).isEqualTo("turn");
    }

    @ParameterizedTest
    @FormattedSource(format = "{0} - {1}", lines = "a - read 'b - c' aloud")
    void treatsQuotesInsideAnUnquotedArgumentAsText(String a, String b) {
        assertThat(a).isEqualTo("a - read 'b");
        assertThat(b).isEqualTo("c' aloud");
    }

    @ParameterizedTest
    @FormattedSource(format = "{0},{1}={2}", lines = {"'a,','=b'=c", "'a,'  ,   '=b'=c"})
    void distinguishesTheClosingQuoteFromTheNextOpeningQuote(String a, String b, String c) {
        assertThat(a).isEqualTo("a,");
        assertThat(b).isEqualTo("=b");
        assertThat(c).isEqualTo("c");
    }

    @ParameterizedTest
    @FormattedSource(format = "{0},{1}={2}", lines = "'a,'  ,   '=b'=c", ignoreLeadingAndTrailingWhitespace = false)
    void keepsPaddedQuotesWhenTrimmingIsDisabled(String a, String b, String c) {
        assertThat(a).isEqualTo("'a,'  ");
        assertThat(b).isEqualTo("   '=b'");
        assertThat(c).isEqualTo("c");
    }

    @ParameterizedTest(name = "appending {0} to {1} gives {2}")
    @FormattedSource(format = "appending {0} to {1} gives {2}", quoteCharacter = '"', textBlock = """
            appending "foo" to "bar" gives "foobar"
            """)
    void supportsCustomQuoteCharacter(String a, String b, String c) {
        assertThat(a).isEqualTo("foo");
        assertThat(b).isEqualTo("bar");
        assertThat(c).isEqualTo("foobar");
    }

    @ParameterizedTest(name = "is {0} empty?")
    @FormattedSource(format = "is {0} empty?", textBlock = """
            is '' empty?
            """)
    void supportsEmptyQuotedArguments(String argument) {
        assertThat(argument).isEmpty();
    }

    @ParameterizedTest(name = "{0} - {1}")
    @FormattedSource(format = "{0} - {1}", textBlock = """

            a - b

            c - d
               \s
            """)
    void ignoresBlankLinesInTextBlock(String a, String b) {
        assertThat(a).isIn("a", "c");
        assertThat(b).isIn("b", "d");
    }

    @ParameterizedTest(name = "start {0} -> {1} => {2} > {3} end")
    @FormattedSource(format = "start {0} -> {1} => {2} > {3} end", textBlock = """
            start a  ->      'b'      =>  c >   '   d ' end
            """)
    void trimsLeadingAndTrailingWhitespacesWhenEnabled(String a, String b, String c, String d) {
        assertThat(a).isEqualTo("a");
        assertThat(b).isEqualTo("b");
        assertThat(c).isEqualTo("c");
        assertThat(d).isEqualTo("   d ");
    }

    @ParameterizedTest(name = "start {0} -> {1} => {2} > {3} end")
    @FormattedSource(format = "start {0} -> {1} => {2} > {3} end",
            ignoreLeadingAndTrailingWhitespace = false, textBlock = """
            start a  ->      'b'      =>  c >   '   d ' end
            """)
    void doesNotTrimLeadingAndTrailingWhitespacesWhenDisabled(String a, String b, String c, String d) {
        assertThat(a).isEqualTo("a ");
        assertThat(b).isEqualTo("     'b'     ");
        assertThat(c).isEqualTo(" c");
        assertThat(d).isEqualTo("  '   d '");
    }

    @ParameterizedTest(name = "this is null: {0} and this {1} is not!")
    @FormattedSource(
            format = "this is null: {0} and this {1} is not!",
            lines = {"this is null:  and this '' is not!"})
    void recognizesEmptyUnquotedValueAsNull(String a, String b) {
        assertThat(a).isNull();
        assertThat(b).isEmpty();
    }

    @ParameterizedTest(name = "a: {0}, b: {1}, c: {2}, d: {3}")
    @FormattedSource(format = "a: {0}, b: {1}, c: {2}, d: {3}",
            nullValues = {"N/A", "null"},
            textBlock = """
            a: N/A, b: 'N/A', c: null, d: 'null'
            """)
    void supportsCustomNullValues(String a, String b, String c, String d) {
        assertThat(a).isNull();
        assertThat(b).isNull();
        assertThat(c).isNull();
        assertThat(d).isNull();
    }

    @ParameterizedTest
    @FormattedSource(emptyValue = "EMPTY", format = "a: {0}", lines = {"a: ''"})
    void supportsCustomEmptyValue(String a) {
        assertThat(a).isEqualTo("EMPTY");
    }

}
