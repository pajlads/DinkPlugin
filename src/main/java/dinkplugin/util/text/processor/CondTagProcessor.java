package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

public class CondTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("cond");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion) {
        // tag format: "cond,expression,then,else"
        // skip "cond," prefix
        String argsText = tag.substring(5); // "cond,".length() = 5
        String[] args = ExpansionUtil.splitArgs(argsText);
        if (args.length != 3) {
            return;
        }

        Boolean result = evaluateCondition(args[0].trim(), context);
        String choice = Boolean.TRUE.equals(result) ? args[1] : args[2];
        output.append(recursiveExpansion.apply(choice));
    }

    private Boolean evaluateCondition(String expression, ExpansionContext context) {
        if (expression.startsWith("bool")) {
            String[] sides = splitComparison(expression);
            if (sides.length == 1) {
                return context.getBool(expression);
            }
            Boolean left = context.getBool(sides[0].trim());
            Boolean right = context.getBool(sides[1].trim());
            String op = getOperator(expression, sides);
            if ("=".equals(op)) {
                return Objects.equals(left, right);
            }
            if ("!".equals(op)) {
                return !Objects.equals(left, right);
            }
            return null;
        }

        if (expression.startsWith("!")) {
            Boolean value = context.getBool(expression.substring(1));
            return value == null ? null : !value;
        }

        if (expression.startsWith("str")) {
            String value = context.getStr(expression);
            return value != null && !value.isEmpty();
        }

        String[] sides = splitComparison(expression);
        if (sides.length != 2) {
            return false;
        }

        String leftName = sides[0].trim();
        String rightName = sides[1].trim();
        String op = getOperator(expression, sides);

        long left = getNumericValue(leftName, context);
        long right = getNumericValue(rightName, context);

        switch (op) {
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

    private String[] splitComparison(String expression) {
        List<String> parts = new ArrayList<>();
        int start = 0;

        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (c == '<' || c == '>' || c == '=' || c == '!') {
                StringBuilder op = new StringBuilder(String.valueOf(c));
                int j = i + 1;
                while (j < expression.length()
                    && (expression.charAt(j) == '<' || expression.charAt(j) == '>' || expression.charAt(j) == '=')) {
                    op.append(expression.charAt(j));
                    j++;
                }
                String opStr = op.toString();
                // Split on multi-char operators (>=, <=, !=, ==) OR single-char operators (=, <, >, !)
                // but only if they form a valid comparison operator
                boolean isMultiChar = opStr.equals(">=") || opStr.equals("<=") || opStr.equals("!=") || opStr.equals("==");
                boolean isSingleChar = opStr.equals("=") || opStr.equals("<") || opStr.equals(">") || opStr.equals("!");
                if (isMultiChar || (isSingleChar && (i > start || opStr.equals("!")))) {
                    parts.add(expression.substring(start, i));
                    start = j;
                    i = j - 1;
                }
            }
        }
        parts.add(expression.substring(start));
        return parts.toArray(new String[0]);
    }

    private String getOperator(String expression, String[] sides) {
        if (sides.length < 2) {
            return "";
        }
        int opStart = sides[0].length();
        int opEnd = expression.length() - sides[1].length();
        String op = expression.substring(opStart, opEnd);
        // Handle multi-character operators
        if (op.equals(">=") || op.equals("<=") || op.equals("!=") || op.equals("==")) {
            return op;
        }
        // For single char operators, return the last char (in case of stray chars)
        return op.substring(op.length() - 1);
    }
}
