package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionContext;

import java.util.function.UnaryOperator;

public class BoolTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("bool");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion) {
        int eqIdx = tag.indexOf('=');
        if (eqIdx == -1) {
            // full name like "bool_a"
            Boolean value = context.getBool(tag);
            output.append(value == null ? -1 : (value ? 1 : 0));
        } else {
            String name = tag.substring(0, eqIdx);
            String valueStr = tag.substring(eqIdx + 1);
            try {
                int parsed = Integer.parseInt(valueStr);
                if (parsed == 0) {
                    context.setBool(name, false);
                } else if (parsed == 1) {
                    context.setBool(name, true);
                } else {
                    context.setBool(name, null);
                }
            } catch (NumberFormatException e) {
                context.setBool(name, null);
            }
        }
    }
}
