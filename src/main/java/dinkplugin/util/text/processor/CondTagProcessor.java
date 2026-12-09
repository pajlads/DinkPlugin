package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

import java.util.Objects;

public class CondTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("cond,");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        // tag format: "cond,expression,then,else"
        String[] args = ExpansionUtil.splitArgs(tag.substring(5)); // skip "cond," prefix
        if (args.length != 3) {
            return;
        }

        Boolean result = evaluateCondition(args[0].trim(), context);
        recursiveExpansion.expand(Boolean.TRUE.equals(result) ? args[1] : args[2], output);
    }

    private Boolean evaluateCondition(String expression, ExpansionContext context) {
        if (expression.startsWith("bool")) {
            int opStart = findOperator(expression, 0);
            if (opStart == -1) {
                return context.getBool(expression);
            }
            int opEnd = operatorEnd(expression, opStart);
            Boolean left = context.getBool(expression.substring(0, opStart).trim());
            Boolean right = context.getBool(expression.substring(opEnd).trim());
            switch (expression.substring(opStart, opEnd)) {
                case "=":
                    return Objects.equals(left, right);
                case "!":
                    return !Objects.equals(left, right);
                default:
                    return null;
            }
        }

        if (expression.startsWith("!")) {
            Boolean value = context.getBool(expression.substring(1));
            return value == null ? null : !value;
        }

        if (expression.startsWith("str")) {
            String value = context.getStr(expression);
            return value != null && !value.isEmpty();
        }

        int opStart = findOperator(expression, 0);
        if (opStart == -1) {
            return false;
        }
        int opEnd = operatorEnd(expression, opStart);
        if (findOperator(expression, opEnd) != -1) {
            // chained comparisons are not supported
            return false;
        }

        long left = getNumericValue(expression.substring(0, opStart).trim(), context);
        long right = getNumericValue(expression.substring(opEnd).trim(), context);

        switch (expression.substring(opStart, opEnd)) {
            case "=":
                return left == right;
            case "!":
                return left != right;
            case "<":
                return left < right;
            case "<=":
                return left <= right;
            case ">":
                return left > right;
            case ">=":
                return left >= right;
            default:
                return false;
        }
    }

    private long getNumericValue(String name, ExpansionContext context) {
        if (name.startsWith("int_")) {
            Integer val = context.getInt(name);
            return val != null ? val : -1;
        } else if (name.startsWith("long_")) {
            Long val = context.getLong(name);
            return val != null ? val : -1L;
        }
        try {
            return Long.parseLong(name);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    /**
     * Returns the index of the first valid comparison operator ({@code =}, {@code !}, {@code <},
     * {@code >}, {@code <=}, {@code >=}, {@code !=} or {@code ==}) at or after {@code from},
     * or {@code -1} if there is none. An operator run that is not valid (e.g. {@code >==})
     * does not match; scanning resumes one character later, mirroring the previous behavior.
     */
    private static int findOperator(String expression, int from) {
        for (int i = from; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (c != '<' && c != '>' && c != '=' && c != '!') {
                continue;
            }
            int end = operatorEnd(expression, i);
            if (isValidOperator(expression, i, end) && (i > 0 || c == '!')) {
                return i;
            }
        }
        return -1;
    }

    private static int operatorEnd(String expression, int start) {
        int end = start + 1;
        while (end < expression.length()) {
            char c = expression.charAt(end);
            if (c != '<' && c != '>' && c != '=') {
                break;
            }
            end++;
        }
        return end;
    }

    private static boolean isValidOperator(String expression, int start, int end) {
        int len = end - start;
        if (len == 1) {
            return true;
        }
        if (len != 2) {
            return false;
        }
        char first = expression.charAt(start);
        char second = expression.charAt(start + 1);
        return second == '=' && (first == '<' || first == '>' || first == '!' || first == '=');
    }
}
