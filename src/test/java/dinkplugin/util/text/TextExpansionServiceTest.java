package dinkplugin.util.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TextExpansionServiceTest {
    private final ExpansionContext context = new ExpansionContext(2, "PlayerName");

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
        String expected = "12,345|987,654,321";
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
        // Test with a valid date (days since 1970-01-01 with 11745 offset per reference)
        context.setInt("int_0", 0); // 27-Feb-2002 per reference
        String input = "<int_0:date>";
        assertEquals("27-Feb-2002", TextExpansionService.expandText(input, context));

        context.setInt("int_0", 8780); // 13-Mar-2026 per reference
        assertEquals("13-Mar-2026", TextExpansionService.expandText(input, context));

        // Test with invalid date (should return "-")
        context.setInt("int_0", -1);
        assertEquals("-", TextExpansionService.expandText(input, context));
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
        String input = "<int_0=x><int_0>";
        // Should handle gracefully and return original or best effort
        assertNotNull(TextExpansionService.expandText(input, context));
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
    void testUnsetStringPrintsNull() {
        // Unset string should print "null"
        String input = "<str_unset>";
        assertEquals("null", TextExpansionService.expandText(input, context));

        // Unset string with format should also print "null"
        String input2 = "<str_unset:upper>";
        assertEquals("null", TextExpansionService.expandText(input2, context));

        String input3 = "<str_unset:lower>";
        assertEquals("null", TextExpansionService.expandText(input3, context));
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

        // percent_2 - 2 decimal places
        String input = "<int_0:percent_2>";
        assertEquals("50.00%", TextExpansionService.expandText(input, context));

        // percent_3 - 3 decimal places
        String input2 = "<int_0:percent_3>";
        assertEquals("5.000%", TextExpansionService.expandText(input2, context));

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

        // long with percent_2
        String input5 = "<long_1:percent_2>";
        assertEquals("50.00%", TextExpansionService.expandText(input5, context));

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

        // scale_6 - 6 digits (millions) - 1234567890 has 10 digits, scale_6 uses M (1234 fits in 6 digits)
        context.setInt("int_2", 1234567890);
        String input3 = "<int_2:scale_6>";
        assertEquals("1,234M", TextExpansionService.expandText(input3, context));

        // scale_6_1 - one decimal
        String input4 = "<int_2:scale_6_1>";
        assertEquals("1234.5M", TextExpansionService.expandText(input4, context));

        // scale_3_1 for billions - 1234567890 with width 3 uses B
        String input5 = "<int_2:scale_3_1>";
        assertEquals("1.2B", TextExpansionService.expandText(input5, context));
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
