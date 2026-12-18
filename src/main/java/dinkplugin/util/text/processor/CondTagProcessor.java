package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

import java.util.Objects;

public class CondTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("cond");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        // cond,<test>,<then>,<else>: expand the chosen branch. Fields split on every
        // unescaped comma, even inside nested tags.
        String[] fields = ExpansionUtil.splitArgs(tag);
        if (fields.length != 4) {
            return;
        }

        Boolean result = evaluateCondition(fields[1].trim(), context);
        recursiveExpansion.expand(Boolean.TRUE.equals(result) ? fields[2] : fields[3], output);
    }

    private Boolean evaluateCondition(String test, ExpansionContext context) {
        if (test.startsWith("bool")) {
            CmpSplit sides = splitCmp(test);
            if (!sides.hasOp) {
                return context.getBool(test);
            }
            Boolean x = context.getBool(sides.first.trim());
            Boolean y = context.getBool(sides.second.trim());
            switch (sides.op) {
                case "=":
                    return Objects.equals(x, y);
                case "!":
                    return !Objects.equals(x, y);
                default:
                    return null;
            }
        }

        if (test.startsWith("!")) {
            Boolean value = context.getBool(test.substring(1));
            return value == null ? null : !value;
        }

        if (test.startsWith("str")) {
            String value = context.getStr(test);
            return value != null && !value.isEmpty();
        }

        CmpSplit sides = splitCmp(test);
        if (!sides.hasOp) {
            return null;
        }
        // Left is a variable name only (never a literal); right also allows
        // max_int/max_long sentinels and int64 literals. Unset reads as -1.
        long x = operandValue(sides.first.trim(), context, false);
        long y = operandValue(sides.second.trim(), context, true);
        switch (sides.op) {
            case "=":
                return x == y;
            case "!":
                return x != y;
            case "<":
                return x < y;
            case "<=":
                return x <= y;
            case ">":
                return x > y;
            case ">=":
                return x >= y;
            default:
                return null;
        }
    }

    private static long operandValue(String name, ExpansionContext context, boolean literal) {
        if (literal && name.equals("max_int")) {
            return Integer.MAX_VALUE;
        }
        if (literal && name.equals("max_long")) {
            return Long.MAX_VALUE;
        }
        Integer intValue = context.getInt(name);
        if (intValue != null) {
            return intValue;
        }
        Long longValue = context.getLong(name);
        if (longValue != null) {
            return longValue;
        }
        if (literal) {
            Long parsed = ExpansionUtil.parseLongOrNull(name);
            if (parsed != null) {
                return parsed;
            }
        }
        return -1L;
    }

    /**
     * Splits on the first run of [{@code <>=!}]+. A trailing run with nothing
     * after it is not an operator, so {@code "bool_x="} is a single name.
     */
    private static final class CmpSplit {
        final String first;
        final String second;
        final String op;
        final boolean hasOp;

        CmpSplit(String first, String second, String op, boolean hasOp) {
            this.first = first;
            this.second = second;
            this.op = op;
            this.hasOp = hasOp;
        }
    }

    private static CmpSplit splitCmp(String s) {
        int sep = indexOfCmp(s, 0);
        if (sep < 0) {
            return new CmpSplit(s, "", "", false);
        }
        int end = skipCmp(s, sep);
        String second = s.substring(end);
        if (second.isEmpty()) {
            return new CmpSplit(s, "", "", false);
        }
        return new CmpSplit(s.substring(0, sep), second, s.substring(sep, end), true);
    }

    private static int indexOfCmp(String s, int from) {
        for (int i = from; i < s.length(); i++) {
            if (isCmp(s.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    private static int skipCmp(String s, int from) {
        int i = from;
        while (i < s.length() && isCmp(s.charAt(i))) {
            i++;
        }
        return i;
    }

    private static boolean isCmp(char ch) {
        return ch == '<' || ch == '>' || ch == '=' || ch == '!';
    }
}
