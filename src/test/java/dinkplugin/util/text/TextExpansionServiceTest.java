package dinkplugin.util.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextExpansionServiceTest {
    private final ExpansionContext context = new ExpansionContext(2, "PlayerName");

    /**
     * Expands with a fresh context.
     */
    private static String expandFresh(String input, int pronoun) {
        return TextExpansionService.expandText(input, new ExpansionContext(pronoun, "Zezima"));
    }

    @Test
    void testSimpleText() {
        String input = "Plain text";
        String expected = "Plain text";
        assertEquals(expected, TextExpansionService.expandText(input, context));
    }

    @Test
    void testVariableDefinitionAndReference() {
        // Set variables first
        context.setInt("int_0", 12345);
        context.setLong("long_0", 987654321L);

        String input = "<int_0=12345><int_0:spacer>|<long_0=987654321><long_0>";
        // A long written without a format is plain; grouping needs an explicit :spacer.
        String expected = "12,345|987654321";
        assertEquals(expected, TextExpansionService.expandText(input, context));
    }

    @Test
    void testStringVariables() {
        context.setStr("str_a", "Hello World");
        String input = "<str_a>|<str_a:upper>";
        String expected = "Hello World|HELLO WORLD";
        assertEquals(expected, TextExpansionService.expandText(input, context));
    }

    @Test
    void testPronoun() {
        // Test with different pronouns
        for (int pronoun = 0; pronoun <= 2; pronoun++) {
            ExpansionContext ctx = new ExpansionContext(pronoun, "Player");
            String input = "<switch,pronoun,he,she,they>";
            String expected;
            switch (pronoun) {
                case 0:
                    expected = "he";
                    break;
                case 1:
                    expected = "she";
                    break;
                default:
                    expected = "they";
                    break;
            }
            assertEquals(expected, TextExpansionService.expandText(input, ctx));
        }
    }

    @Test
    void testConditional() {
        context.setInt("int_0", 5);
        String input = "<cond,int_0>=5,yes,no>";
        assertEquals("yes", TextExpansionService.expandText(input, context));

        context.setInt("int_0", 3);
        assertEquals("no", TextExpansionService.expandText(input, context));
    }

    @Test
    void testSwitch() {
        // Test switch with int selector
        context.setInt("int_0", 1);
        String input = "<switch,int_0,zero,one,two>";
        assertEquals("one", TextExpansionService.expandText(input, context));

        // Test switch out of range (should return last option)
        context.setInt("int_0", 5);
        assertEquals("two", TextExpansionService.expandText(input, context));
    }

    @Test
    void testTextPronoun() {
        for (int pronoun = 0; pronoun <= 2; pronoun++) {
            ExpansionContext ctx = new ExpansionContext(pronoun, "Player");
            String input = "<text_pronoun(he,she,they)>";
            String expected;
            switch (pronoun) {
                case 0:
                    expected = "he";
                    break;
                case 1:
                    expected = "she";
                    break;
                default:
                    expected = "they";
                    break;
            }
            assertEquals(expected, TextExpansionService.expandText(input, ctx));
        }
    }

    @Test
    void testFormatting() {
        context.setInt("int_0", 1234567);
        String input = "<int_0:spacer>|<int_0:scale_3>";
        assertEquals("1,234,567|1M", TextExpansionService.expandText(input, context));

        context.setInt("int_1", 999);
        String input2 = "<int_1:scale_3>|<int_0=1000><int_0:scale_3>";
        assertEquals("999|1K", TextExpansionService.expandText(input2, context));
    }

    @Test
    void testPercentFormatting() {
        context.setInt("int_0", 50);
        String input = "<int_0:percent>|<int_1=125><int_1:percent_1>";
        assertEquals("50%|12.5%", TextExpansionService.expandText(input, context));
    }

    @Test
    void testDateFormatting() {
        // Test with a valid date (days since 1970-01-01 with 11745 offset)
        context.setInt("int_0", 0); // 27-Feb-2002
        String input = "<int_0:date>";
        assertEquals("27-Feb-2002", TextExpansionService.expandText(input, context));

        context.setInt("int_0", 8780); // 13-Mar-2026
        assertEquals("13-Mar-2026", TextExpansionService.expandText(input, context));

        // Test with invalid date (should return "-")
        context.setInt("int_0", -1);
        assertEquals("-", TextExpansionService.expandText(input, context));
    }

    @Test
    void testTimeFormatting() {
        // time_UNIT_STYLE[_LARGEST[_ms]], mirroring Modern Chat's ChatMarkupFormats:
        // UNIT c=ticks (600ms), s=seconds, m=minutes, otherwise milliseconds;
        // STYLE n=clock (truncated; _ms adds hundredths), w/wm=words, clk=time of day.
        context.setInt("int_0", 3661); // 2196.6 seconds in ticks
        assertEquals("36:36|36:36.60|36 minutes, 36 seconds|36 minutes",
            TextExpansionService.expandText(
                "<int_0:time_c_n_h>|<int_0:time_c_n_h_ms>|<int_0:time_c_w_h>|<int_0:time_c_wm_h>", context));

        // LARGEST caps the clock: minutes with m, zero-padded hours above that with h.
        context.setInt("int_0", 6000);
        assertEquals("1:00:00|60:00|1:00:00.00",
            TextExpansionService.expandText("<int_0:time_c_n_h>|<int_0:time_c_n_m>|<int_0:time_c_n_h_ms>", context));

        // Other units (unknown units are milliseconds), formats are case-insensitive,
        // and bare "time" without a spec is the plain number.
        context.setInt("int_0", 3661);
        assertEquals("1:01:01|36:36|3661|0:03",
            TextExpansionService.expandText("<int_0:time_s_n_h>|<int_0:TIME_C_N_H>|<int_0:time>|<int_0:time_x_n_h>", context));

        // Days in clocks and words; dt caps words at two units.
        context.setInt("int_0", 90061);
        assertEquals("1:01:01:01|1 day, 1 hour, 1 minute, 1 second|1 day, 1 hour",
            TextExpansionService.expandText("<int_0:time_s_n_d>|<int_0:time_s_w_d>|<int_0:time_s_w_dt>", context));

        // Time of day, and the words special cases for tiny durations.
        context.setInt("int_0", 3661);
        assertEquals("00:36", TextExpansionService.expandText("<int_0:time_c_clk>", context));
        context.setInt("int_1", 3723);
        assertEquals("01:02", TextExpansionService.expandText("<int_1:time_s_clk>", context));
        context.setInt("int_0", 1);
        assertEquals("a moment", TextExpansionService.expandText("<int_0:time_c_w_h>", context));
        context.setInt("int_2", 1);
        assertEquals("a minute", TextExpansionService.expandText("<int_2:time_m_w_h>", context));

        // Zero is a valid clock; negative/unset ticks have no clock ("-").
        context.setInt("int_0", 0);
        assertEquals("0:00", TextExpansionService.expandText("<int_0:time_c_n_h>", context));
        context.setInt("int_0", -1);
        assertEquals("-|-", TextExpansionService.expandText("<int_0:time_c_n_h>|<int_9:time_c_n_h>", context));

        // Malformed specs print the plain number, like other malformed formats.
        context.setInt("int_0", 3661);
        assertEquals("3661|3661|3661|3661|0:00",
            TextExpansionService.expandText("<int_0:time_0>|<int_0:time_xyz>|<int_0:time_c_x_h>|<int_0:time_c_n_>|<int_0:time_c_n_x>", context));

        // Longs use the same grammar.
        context.setLong("long_0", 10000L);
        assertEquals("1:40:00.00", TextExpansionService.expandText("<long_0:time_c_n_h_ms>", context));
    }

    @Test
    void testZeropad() {
        context.setInt("int_0", 7);
        String input = "<int_0:zeropad_3>";
        assertEquals("007", TextExpansionService.expandText(input, context));

        context.setInt("int_1", -7);
        String input2 = "<int_1:zeropad_3>";
        assertEquals("-7", TextExpansionService.expandText(input2, context));
    }

    @Test
    void testDecimalFormatting() {
        context.setInt("int_0", 5);
        String input = "<int_0:decimal_2>";
        assertEquals("0.05", TextExpansionService.expandText(input, context));

        context.setInt("int_1", 1234);
        String input2 = "<int_1:decimal_2>|<int_1:decimal_2_z>";
        assertEquals("12.34|12.34", TextExpansionService.expandText(input2, context));
    }

    @Test
    void testSpacerWithDecimal() {
        context.setInt("int_0", -1234567);
        String input = "<int_0:spacer_1>";
        assertEquals("-123,456.7", TextExpansionService.expandText(input, context));
    }

    @Test
    void testPlayerName() {
        String input = "<str_name>|<str_name:lower>";
        String expected = "PlayerName|playername";
        assertEquals(expected, TextExpansionService.expandText(input, context));
    }

    @Test
    void testBooleanVariables() {
        context.setBool("bool_a", true);
        context.setBool("bool_b", false);
        context.setBool("bool_c", null); // Not set

        String input = "<bool_a><bool_b><bool_c>";
        assertEquals("10-1", TextExpansionService.expandText(input, context));
    }

    @Test
    void testComplexExample() {
        context.setInt("int_0", 5);
        context.setStr("str_a", "Hello @red@World <col=ff>x</col>");
        String input = "<int_0=5><cond,int_0>=3,<str_a:upper>,<str_a:lower>>";
        assertEquals("HELLO @red@WORLD <col=ff>X</col>", TextExpansionService.expandText(input, context));
    }

    @Test
    void testMalformedTag() {
        // An unparsable assignment value stores 0.
        assertEquals("0", TextExpansionService.expandText("<int_0=x><int_0>", context));
    }

    @Test
    void testScaleFormatting() {
        context.setInt("int_0", 1234567);
        String input = "<int_0:scale_3_1>";
        assertEquals("1.2M", TextExpansionService.expandText(input, context));

        context.setInt("int_1", 999);
        String input2 = "<int_1:scale_3>|<int_0=1000><int_0:scale_3>";
        assertEquals("999|1K", TextExpansionService.expandText(input2, context));
    }

    @Test
    void testNegativeNumbers() {
        context.setInt("int_0", -1234567);
        String input = "<int_0:spacer>|<int_0:decimal_2>";
        assertEquals("-1,234,567|-12345.67", TextExpansionService.expandText(input, context));
    }

    @Test
    void testPronounInSwitch() {
        // Test switch with pronoun selector
        for (int pronoun = 0; pronoun <= 2; pronoun++) {
            ExpansionContext ctx = new ExpansionContext(pronoun, "Player");
            String input = "<switch,pronoun,he,she,they>";
            String expected;
            switch (pronoun) {
                case 0:
                    expected = "he";
                    break;
                case 1:
                    expected = "she";
                    break;
                default:
                    expected = "they";
                    break;
            }
            assertEquals(expected, TextExpansionService.expandText(input, ctx));
        }
    }

    @Test
    void testCondWithBoolean() {
        context.setBool("bool_m", true);
        String input = "<cond,bool_m,yes,no>";
        assertEquals("yes", TextExpansionService.expandText(input, context));

        context.setBool("bool_m", false);
        assertEquals("no", TextExpansionService.expandText(input, context));
    }

    @Test
    void testCondWithString() {
        context.setStr("str_q", "abc");
        String input = "<cond,str_q,has,none>";
        assertEquals("has", TextExpansionService.expandText(input, context));

        context.setStr("str_r", null);
        String input2 = "<cond,str_r,has,none>";
        assertEquals("none", TextExpansionService.expandText(input2, context));
    }

    @Test
    void testCondWithNegation() {
        context.setBool("bool_x", true);
        String input = "<cond,!bool_x,a,b>";
        assertEquals("b", TextExpansionService.expandText(input, context));

        context.setBool("bool_y", false);
        String input2 = "<cond,!bool_y,a,b>";
        assertEquals("a", TextExpansionService.expandText(input2, context));
    }

    @Test
    void testCondWithComparison() {
        context.setInt("int_0", 3);
        context.setInt("int_1", 3);
        String input = "<cond,int_0=int_1,same,differ>";
        assertEquals("same", TextExpansionService.expandText(input, context));

        context.setInt("int_0", 2);
        assertEquals("differ", TextExpansionService.expandText(input, context));

        // Test >= comparison
        context.setInt("int_0", 5);
        context.setInt("int_1", 3);
        String input2 = "<cond,int_0>=int_1,ge,lt>";
        assertEquals("ge", TextExpansionService.expandText(input2, context));

        context.setInt("int_0", 2);
        assertEquals("lt", TextExpansionService.expandText(input2, context));

        // Test <= comparison
        context.setInt("int_0", 3);
        String input3 = "<cond,int_0<=5,le,gt>";
        assertEquals("le", TextExpansionService.expandText(input3, context));

        context.setInt("int_0", 6);
        assertEquals("gt", TextExpansionService.expandText(input3, context));

        // Test > comparison
        String input4 = "<cond,int_0>2,gt,le>";
        assertEquals("gt", TextExpansionService.expandText(input4, context));

        context.setInt("int_0", 2);
        assertEquals("le", TextExpansionService.expandText(input4, context));

        // Test < comparison
        String input5 = "<cond,int_0<5,lt,ge>";
        assertEquals("lt", TextExpansionService.expandText(input5, context));

        context.setInt("int_0", 5);
        assertEquals("ge", TextExpansionService.expandText(input5, context));
    }

    @Test
    void testUnsetStringPrintsNothing() {
        // Unset strings write nothing (str_name excepted).
        assertEquals("", TextExpansionService.expandText("<str_unset>", context));
        assertEquals("", TextExpansionService.expandText("<str_unset:upper>", context));
        assertEquals("", TextExpansionService.expandText("<str_unset:lower>", context));
        assertEquals("|", TextExpansionService.expandText("<str_unset>|", context));
    }

    @Test
    void testGenericSpacerFormats() {
        context.setInt("int_0", 1234567);

        // spacer_2 - 2 decimal places
        String input = "<int_0:spacer_2>";
        assertEquals("12,345.67", TextExpansionService.expandText(input, context));

        // spacer_3 - 3 decimal places
        String input2 = "<int_0:spacer_3>";
        assertEquals("1,234.567", TextExpansionService.expandText(input2, context));

        // spacer_2_z - keep trailing zeros
        context.setInt("int_1", 1234500);
        String input3 = "<int_1:spacer_2_z>";
        assertEquals("12,345.00", TextExpansionService.expandText(input3, context));

        // spacer_1_z - keep trailing zero
        context.setInt("int_2", 1234560);
        String input4 = "<int_2:spacer_1_z>";
        assertEquals("123,456.0", TextExpansionService.expandText(input4, context));
    }

    @Test
    void testGenericDecimalFormats() {
        context.setInt("int_0", 12345);

        // decimal_1 - 1 decimal place
        String input = "<int_0:decimal_1>";
        assertEquals("1234.5", TextExpansionService.expandText(input, context));

        // decimal_3 - 3 decimal places
        String input2 = "<int_0:decimal_3>";
        assertEquals("12.345", TextExpansionService.expandText(input2, context));

        // decimal_2_z - keep trailing zeros
        context.setInt("int_1", 123400);
        String input3 = "<int_1:decimal_2_z>";
        assertEquals("1234.00", TextExpansionService.expandText(input3, context));

        // decimal_3_z
        context.setInt("int_2", 1234500);
        String input4 = "<int_2:decimal_3_z>";
        assertEquals("1234.500", TextExpansionService.expandText(input4, context));
    }

    @Test
    void testGenericPercentFormats() {
        context.setInt("int_0", 5000);

        // percent_2: 2 decimals, trailing zeros trimmed
        String input = "<int_0:percent_2>";
        assertEquals("50%", TextExpansionService.expandText(input, context));

        // percent_3 - 3 decimal places, trimmed
        String input2 = "<int_0:percent_3>";
        assertEquals("5%", TextExpansionService.expandText(input2, context));

        // percent_2_z - keep trailing zeros
        context.setInt("int_1", 12500);
        String input3 = "<int_1:percent_2_z>";
        assertEquals("125.00%", TextExpansionService.expandText(input3, context));

        // percent_1_z
        context.setInt("int_2", 1250);
        String input4 = "<int_2:percent_1_z>";
        assertEquals("125.0%", TextExpansionService.expandText(input4, context));
    }

    @Test
    void testGenericZeropadFormats() {
        context.setInt("int_0", 7);

        // zeropad_1
        String input = "<int_0:zeropad_1>";
        assertEquals("7", TextExpansionService.expandText(input, context));

        // zeropad_2
        String input2 = "<int_0:zeropad_2>";
        assertEquals("07", TextExpansionService.expandText(input2, context));

        // zeropad_4
        String input3 = "<int_0:zeropad_4>";
        assertEquals("0007", TextExpansionService.expandText(input3, context));

        // zeropad_5
        String input4 = "<int_0:zeropad_5>";
        assertEquals("00007", TextExpansionService.expandText(input4, context));

        // Negative numbers should not be padded
        context.setInt("int_1", -7);
        String input5 = "<int_1:zeropad_3>";
        assertEquals("-7", TextExpansionService.expandText(input5, context));
    }

    @Test
    void testLongVariableFormats() {
        context.setLong("long_0", 12345678901L);

        // long with spacer
        String input = "<long_0:spacer>";
        assertEquals("12,345,678,901", TextExpansionService.expandText(input, context));

        // long with spacer_2
        String input2 = "<long_0:spacer_2>";
        assertEquals("123,456,789.01", TextExpansionService.expandText(input2, context));

        // long with decimal_2
        String input3 = "<long_0:decimal_2>";
        assertEquals("123456789.01", TextExpansionService.expandText(input3, context));

        // long with percent
        context.setLong("long_1", 5000L);
        String input4 = "<long_1:percent>";
        assertEquals("5000%", TextExpansionService.expandText(input4, context));

        // long with percent_2 (trimmed, like int)
        String input5 = "<long_1:percent_2>";
        assertEquals("50%", TextExpansionService.expandText(input5, context));

        // long with scale_3
        context.setLong("long_2", 1234567L);
        String input6 = "<long_2:scale_3>";
        assertEquals("1M", TextExpansionService.expandText(input6, context));

        // long with scale_3_1
        String input7 = "<long_2:scale_3_1>";
        assertEquals("1.2M", TextExpansionService.expandText(input7, context));

        // long with zeropad_3
        context.setLong("long_3", 7L);
        String input8 = "<long_3:zeropad_3>";
        assertEquals("007", TextExpansionService.expandText(input8, context));

        // long with date
        context.setLong("long_4", 0L);
        String input9 = "<long_4:date>";
        assertEquals("27-Feb-2002", TextExpansionService.expandText(input9, context));
    }

    @Test
    void testScaleFormatVariations() {
        context.setInt("int_0", 1234567);

        // scale_3_2 - 2 decimal places
        String input = "<int_0:scale_3_2>";
        assertEquals("1.23M", TextExpansionService.expandText(input, context));

        // scale_3_1_z - keep trailing zero
        context.setInt("int_1", 1200000);
        String input2 = "<int_1:scale_3_1_z>";
        assertEquals("1.2M", TextExpansionService.expandText(input2, context));

        // scale_6: fits in 6 digits, written plain (never grouped)
        context.setInt("int_2", 1234567890);
        String input3 = "<int_2:scale_6>";
        assertEquals("1234M", TextExpansionService.expandText(input3, context));

        // scale_6_1 - one decimal
        String input4 = "<int_2:scale_6_1>";
        assertEquals("1234.5M", TextExpansionService.expandText(input4, context));

        // scale_3_1 for billions - 1234567890 with width 3 uses B
        String input5 = "<int_2:scale_3_1>";
        assertEquals("1.2B", TextExpansionService.expandText(input5, context));
    }

    @Test
    void testTemplateCases() {
        // Template cases: input, pronoun, expected.
        Object[][] cases = {
            {"<int_0=0><int_1=223>Completed: <int_0:spacer>/<int_1:spacer>", 2, "Completed: 0/223"},
            {"<int_0=12345><int_1=1234567>Quest Points: <int_0:spacer>/<int_1:spacer>", 2, "Quest Points: 12,345/1,234,567"},
            {"Plain text", 2, "Plain text"},
            {"<col=ff0000>Red</col><br><u=ffffff>x</u><str>y</str><img=3>", 2, "<col=ff0000>Red</col><br><u=ffffff>x</u><str>y</str><img=3>"},
            {"<foo>bar<trans=50>", 2, "<foo>bar<trans=50>"},
            {"a\\<int_0>b", 2, "a\\<int_0>b"},
            {"abc<int_0=1", 2, "abc"},
            {"<int_9>|<int_9:spacer>", 2, "-1|-1"},
            {"<int_0=-1234567><int_0:spacer>", 2, "-1,234,567"},
            {"<int_0=1234><int_0:decimal_2>", 2, "12.34"},
            {"<int_0=1200><int_0:decimal_2>|<int_0:decimal_2_z>", 2, "12|12.00"},
            {"<int_0=5><int_0:decimal_2>", 2, "0.05"},
            {"<int_0=-1234567><int_0:spacer_1>", 2, "-123,456.7"},
            {"<int_0=7><int_0:zeropad_3>|<int_1=-7><int_1:zeropad_3>", 2, "007|-7"},
            {"<int_0=50><int_0:percent>|<int_1=125><int_1:percent_1>", 2, "50%|12.5%"},
            {"<int_0=1234567><int_0:scale_3_1>", 2, "1.2M"},
            {"<int_0=999><int_0:scale_3>|<int_1=1000><int_1:scale_3>", 2, "999|1K"},
            {"<int_0=0><int_0:date>|<int_1=8780><int_1:date>|<int_2=-1><int_2:date>", 2, "27-Feb-2002|13-Mar-2026|-"},
            {"<int_0=3661><int_0:time_c_n_h>|<int_0:time_c_n_h_ms>|<int_0:time_c_w_h>|<int_9:time_c_n_h>", 2, "36:36|36:36.60|36 minutes, 36 seconds|-"},
            {"<int_0=12><int_0:SPACER>|<int_0:nosuch>", 2, "12|12"},
            {"<int_0=x><int_0>|<int_1=pronoun><int_1>", 1, "0|1"},
            {"<long_0=12345678901><long_0>|<long_0:spacer>|<long_1>", 2, "12345678901|12,345,678,901|-1"},
            {"<long_0=322000000><long_0:spacer>|<long_1=-92422><long_1:spacer>", 2, "322,000,000|-92,422"},
            {"<bool_a=1><bool_b=0><bool_c=5><bool_a><bool_b><bool_c><bool_d>", 2, "10-1-1"},
            {"<str_a=\"Hello @red@World <col=ff>x</col>\"><str_a:upper>", 2, "HELLO @red@WORLD <col=ff>X</col>"},
            {"<str_name>|<str_name:lower>|<str_none>|", 2, "Zezima|zezima||"},
            {"<int_0=1><switch,int_0,zero,one,two>|<int_1=7><switch,int_1,zero,one,two>", 2, "one|two"},
            {"<bool_m=1><switch,bool_m,no,yes>|<switch,bool_x,no,yes,unset>", 2, "yes|unset"},
            {"<switch,pronoun,he,she,they>", 1, "she"},
            {"<int_0=0><switch,int_0,a\\,b,c>", 2, "a,b"},
            {"<int_0=5><cond,int_0>=5,yes,no>|<int_1=4><cond,int_1>=5,yes,no>", 2, "yes|no"},
            {"<int_0=3><int_1=3><cond,int_0=int_1,same,differ>", 2, "same"},
            {"<bool_m=1><cond,bool_m,<int_1=3>y<int_1>,n>", 2, "y3"},
            {"<cond,!bool_x,a,b>|<bool_y=0><cond,!bool_y,a,b>", 2, "b|a"},
            {"<bool_p=1><bool_q=1><cond,bool_p=bool_q,eq,ne>", 2, "eq"},
            {"<str_q=abc><cond,str_q,has,none>|<cond,str_r,has,none>", 2, "has|none"},
            {"<cond,int_0,only>", 2, ""},
            {"<text_pronoun(he,she,they)>|<text_pronoun(a,b)>", 0, "he|a"},
            {"<text_pronoun(he,she,they)>", -1, ""},
        };
        for (Object[] c : cases) {
            String input = (String) c[0];
            assertEquals(c[2], expandFresh(input, (Integer) c[1]), "input: " + input);
        }
    }

    @Test
    void testNestedTagsInCondBranch() {
        // The chosen branch is expanded; assignments there persist.
        assertEquals("y3|3", expandFresh("<bool_m=1><cond,bool_m,<int_1=3>y<int_1>,n>|<int_1>", 2));
        assertEquals("n|-1", expandFresh("<cond,bool_m,<int_1=3>y<int_1>,n>|<int_1>", 2));
        // Nested markup passes through as written.
        assertEquals("<col=ff>hi</col>", expandFresh("<bool_m=1><cond,bool_m,<col=ff>hi</col>,n>", 2));
    }

    @Test
    void testNestedTagsInSwitchChoice() {
        assertEquals("7", expandFresh("<int_0=0><switch,int_0,<int_1=7><int_1>,zero>", 2));
        assertEquals("7", expandFresh("<int_0=1><switch,int_0,zero,<int_1=7><int_1>>", 2));
        assertEquals("<col=ff>2</col>",
            expandFresh("<switch,pronoun,<col=ff><int_0=2><int_0:spacer></col>,x,y>", 0));
    }

    @Test
    void testNestedTagInStrAssignmentIsNotExpanded() {
        // Tags in a str value are stored as text, not expanded.
        assertEquals("<int_0=5>hi|-1", expandFresh("<str_a=<int_0=5>hi><str_a>|<int_0>", 2));
    }

    @Test
    void testNestedUnknownAndEscapedTags() {
        // The outer close accounts for nested opens.
        assertEquals("<foo<bar>>x", expandFresh("<foo<bar>>x", 2));
        assertEquals("<foo\\<bar>>", expandFresh("<foo\\<bar>>", 2));
    }

    @Test
    void testTextPronounAlternativeIsNotExpanded() {
        // text_pronoun writes its alternative as-is.
        assertEquals("<int_0=5>hi", expandFresh("<text_pronoun(<int_0=5>hi,x,y)>", 0));
    }

    @Test
    void testNestedCommasSplitBranchFields() {
        // Fields split on every unescaped comma, even in nested tags/quotes, so a
        // nested tag in a branch fragments it. Str assignments are not split.
        assertEquals("", expandFresh("<int_0=0><switch,int_0,<text_pronoun(he,she,they)>,other>", 2));
        assertEquals("", expandFresh("<bool_m=1><cond,bool_m,<text_pronoun(he,she,they)>,n>", 2));
        assertEquals("", expandFresh("<bool_m=1><bool_x=1><cond,bool_m,<cond,bool_x,a,b>,n>", 2));
        assertEquals("", expandFresh("<int_0=0><switch,int_0,<switch,int_1,a,b>,c>", 2));
        assertEquals("", expandFresh("<cond,bool_m,<switch,int_0,a,b>,n>", 2));
        assertEquals("\"a", expandFresh("<int_0=0><switch,int_0,\"a,b\",c>", 2));
        assertEquals("a,b", expandFresh("<str_a=\"a,b\"><str_a>", 2));
    }

    @Test
    void testUnclosedTagTruncatesRest() {
        assertEquals("abc", expandFresh("abc<int_0=1", 2));
        assertEquals("xztail", expandFresh("x<cond,int_0>5,y,z>tail<int_9=1", 2));
        assertEquals("a", expandFresh("a<cond>tail", 2));
        assertEquals("a", expandFresh("a<cond,x>tail", 2));
        // A cond with fewer than two commas is unclosed: truncate there.
        assertEquals("a,b", expandFresh("a,b<cond>tail", 2));
        assertEquals("a,b", expandFresh("a,b<cond,x>tail", 2));
        assertEquals("a,b", expandFresh("a,b<cond>x>tail", 2));
        // Two commas close the cond search, but 3 fields still select nothing.
        assertEquals("tail", expandFresh("<cond,int_0,only>tail", 2));
    }

    @Test
    void testEscapedCloseAngleDoesNotEndTag() {
        assertEquals("0", expandFresh("<int_0=1\\>2><int_0>", 2));
    }

    @Test
    void testSplit2AssignmentAndFormatSegments() {
        // '=' / ':' splits keep only the first two parts; the value/format is the second.
        assertEquals("12|99|1", expandFresh("<int_0=12=34><int_0>|<long_0=99=88><long_0>|<bool_b=1=0><bool_b>", 2));
        assertEquals("12.34", expandFresh("<int_0=1234><int_0:decimal_2:ignored>", 2));
        assertEquals("ABC", expandFresh("<str_a=abc><str_a:upper:ignored>", 2));
        // A trailing empty part drops out of the count, so "int_0=" reads, unset, as -1.
        assertEquals("-1-1", expandFresh("<int_0=><int_0>", 2));
        assertEquals("-1", expandFresh("<bool_x=>", 2));
    }

    @Test
    void testFormatCaseDefaultsAndScales() {
        // Formats are ASCII-lowercased before matching, _z included.
        assertEquals("12|1.2|12%", expandFresh("<int_0=12><int_0:SPACER>|<int_0:Spacer_1>|<int_0:PERCENT>", 2));
        assertEquals("1250.0%", expandFresh("<int_1=12500><int_1:percent_1_Z>", 2));
        // Empty/unparsable places are 0 decimals, not a fallback.
        assertEquals("1234|1234|1234%|1,234",
            expandFresh("<int_0=1234><int_0:decimal_>|<int_0:decimal_x>|<int_0:percent_>|<int_0:spacer_>", 2));
        assertEquals("7|7|7", expandFresh("<int_1=7><int_1:zeropad_>|<int_1:zeropad_x>|<int_1:zeropad_5x>", 2));
        // No scale suffix fits: the plain number, ungrouped.
        assertEquals("12345678", expandFresh("<int_0=12345678><int_0:scale_1>", 2));
        // Decimals clamp to 18.
        assertEquals("0." + "0".repeat(17) + "5", expandFresh("<int_0=5><int_0:decimal_20>", 2));
        // Long.MIN_VALUE formats via its unsigned magnitude.
        assertEquals("-9,223,372,036,854,775,808|-92,233,720,368,547,758.08",
            expandFresh("<long_0=-9223372036854775808><long_0:spacer>|<long_0:spacer_2>", 2));
    }

    @Test
    void testFormatSafetyCaps() {
        // Absurd decimal/width specs clamp instead of emitting that many digits.
        assertEquals("0." + "0".repeat(17) + "5",
            expandFresh("<int_0=5><int_0:decimal_2147483647>", 2));
        assertEquals("0".repeat(17) + "7", expandFresh("<int_0=7><int_0:zeropad_100>", 2));
        assertEquals("0".repeat(17) + "7", expandFresh("<int_0=7><int_0:zeropad_2147483647>", 2));
        // Scale decimals clamp to 18; digit-by-digit fraction stays exact.
        assertEquals("1.234567M", expandFresh("<int_0=1234567><int_0:scale_3_100>", 2));
        assertEquals("9223372036854775.8K",
            expandFresh("<long_0=9223372036854775807><long_0:scale_18_2>", 2));
    }

    @Test
    void testLongFormatSpecNotTruncated() {
        // Long formats are not truncated: a 69-char spec parses in full.
        String input = "<int_0=1234><int_0:decimal_" + "0".repeat(60) + "2>";
        assertEquals("12.34", expandFresh(input, 2));
    }

    @Test
    void testStrCaseConversionUnicode() {
        // Case conversion is Unicode-aware (e.g. Greek letters convert).
        context.setStr("str_a", "café αβγ");
        assertEquals("CAFÉ ΑΒΓ", TextExpansionService.expandText("<str_a:upper>", context));
        context.setStr("str_a", "CAFÉ ΑΒΓ");
        assertEquals("café αβγ", TextExpansionService.expandText("<str_a:lower>", context));
    }

    @Test
    void testExpansionSafetyLimits() {
        // Escaped commas: each level unquotes once, so the innermost switch is reached.
        String nested = "<switch,pronoun,leaf,other>";
        for (int i = 1; i < 10; i++) {
            nested = "<switch,pronoun," + nested.replace(",", "\\,") + ",other>";
        }
        assertEquals("leaf", expandFresh(nested, 0));

        String deep = "<switch,pronoun,leaf,other>";
        for (int i = 1; i < 200; i++) {
            deep = "<switch,pronoun," + deep.replace(",", "\\,") + ",other>";
        }
        // Too deep: the choice is dropped.
        assertEquals("", expandFresh(deep, 0));

        // Too much output: stops near the cap.
        context.setStr("str_a", "x".repeat(1000));
        String out = TextExpansionService.expandText("<str_a>".repeat(200), context);
        assertTrue(out.length() <= 101_000, "output length was " + out.length());
        assertTrue(out.startsWith("x"));
    }

    @Test
    void testMalformedInputsFailSoft() {
        // Malformed tags must not throw out of expandText.
        String[] inputs = {
            "<cond", "<cond,", "<cond,,", "<switch,,", "<str_a=", "<int_0:decimal_999999999999999999999>",
            "<long_0:zeropad_99999999999>", "<<<>>>", "<cond,=,a,b>", "<bool_=>", "<text_pronoun(",
            "<int_0=99999999999999999999999999><int_0>", "<str_a=\"unterminated><str_a>",
        };
        for (String input : inputs) {
            assertNotNull(expandFresh(input, 2), "input: " + input);
        }
    }

    @Test
    void testCondOperandQuirks() {
        // Left: int or long var lookup (-1 if absent, never a literal).
        // Right: int/long var, max_int/max_long, or an int64 literal.
        // Operator is the whole [<>=!]+ run.
        assertEquals("no", expandFresh("<cond,5=5,yes,no>", 2));
        assertEquals("yes", expandFresh("<long_0=5><cond,long_0=5,yes,no>", 2));
        assertEquals("no", expandFresh("<int_0=-1><long_0=5><cond,int_0=long_0,yes,no>", 2));
        assertEquals("yes", expandFresh("<int_0=3><intX=3><cond,int_0=intX,yes,no>", 2));
        assertEquals("yes", expandFresh("<cond,=bool_x,yes,no>", 2));
        assertEquals("no", expandFresh("<cond,bool_x=,yes,no>", 2));
        assertEquals("no", expandFresh("<int_0=-5><cond,int_0<,yes,no>", 2));
        assertEquals("eq", expandFresh("<bool_a=1><cond,bool_a!=bool_b,ne,eq>", 2));
        // Any tag starting with "cond" takes the cond close search and dispatch.
        assertEquals("a", expandFresh("<bool_m=1><condx,bool_m,a,b>", 2));
    }

    @Test
    void testCondLongAndMaxOperands() {
        // Script7180 & friends: max_int is the overflow sentinel for int counters.
        assertEquals("Lots", expandFresh("<int_0=2147483647><cond,int_0=max_int,Lots,<int_0:spacer>>", 2));
        assertEquals("small", expandFresh("<int_0=5><cond,int_0=max_int,Lots,small>", 2));
        assertEquals("Lots", expandFresh("<long_0=9223372036854775807><cond,long_0=max_long,Lots,small>", 2));
        // GE offers drawslot: a long left operand against a literal threshold.
        assertEquals("99,999|100K",
            expandFresh("<long_0=99999><cond,long_0<100000,<long_0:spacer>,<long_0:scale_3_1>>|<long_0=100000><cond,long_0<100000,<long_0:spacer>,<long_0:scale_3_1>>", 2));
        // Literals on the right are int64 now, and long vars work on the right too.
        assertEquals("yes", expandFresh("<long_0=3000000000><cond,long_0=3000000000,yes,no>", 2));
        assertEquals("yes", expandFresh("<long_0=12345678901><long_1=12345678901><cond,long_0=long_1,yes,no>", 2));
    }

    @Test
    void testSwitchSelectorQuirks() {
        // Selector: pronoun, int var, long var (truncated to int), else bool.
        assertEquals("zero", expandFresh("<long_0=0><switch,long_0,zero,one>", 2));
        assertEquals("one", expandFresh("<long_0=1><switch,long_0,zero,one>", 2));
        assertEquals("one", expandFresh("<long_0=4294967297><switch,long_0,zero,one>", 2));
        assertEquals("switch", expandFresh("<switch>", 2));
        assertEquals("pronoun", expandFresh("<switch,pronoun>", 2));
    }

    @Test
    void testStrNameAssignmentWinsOverPlayerName() {
        assertEquals("Bob", expandFresh("<str_name=Bob><str_name>", 2));
    }

    @Test
    void testStrAssignmentEscapes() {
        // Escapes unquote in assignments too.
        assertEquals("a,b", expandFresh("<str_a=a\\,b><str_a>", 2));
        assertEquals("a\"b", expandFresh("<str_a=\"a\\\"b\"><str_a>", 2));
    }

    @Test
    void testQuest() {
        assertEquals("PlayerName has completed a quest: King's Ransom",
            TextExpansionService.expandText(
                "<str_quest_name_0=King's Ransom><str_name> has completed a quest: <str_quest_name_0>",
                context
            )
        );
    }
}
