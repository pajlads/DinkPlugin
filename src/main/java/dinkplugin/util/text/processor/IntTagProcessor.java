package dinkplugin.util.text.processor;

import dinkplugin.util.text.ChatMarkupFormats;
import dinkplugin.util.text.ExpansionContext;

import java.util.function.UnaryOperator;

public class IntTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("int");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion) {
        int eqIdx = tag.indexOf('=');
        if (eqIdx == -1) {
            int colonIdx = tag.indexOf(':');
            if (colonIdx == -1) {
                // full name like "int_0"
                int value = context.getInt(tag) != null ? context.getInt(tag) : -1;
                output.append(value);
            } else {
                String name = tag.substring(0, colonIdx); // full name like "int_0"
                String format = tag.substring(colonIdx + 1);
                int value = context.getInt(name) != null ? context.getInt(name) : -1;
                output.append(ChatMarkupFormats.format(value, format));
            }
        } else {
            String name = tag.substring(0, eqIdx); // full name like "int_0"
            String valueStr = tag.substring(eqIdx + 1);
            if (valueStr.equals("pronoun")) {
                context.setInt(name, context.getPronoun());
            } else {
                try {
                    context.setInt(name, Integer.parseInt(valueStr));
                } catch (NumberFormatException e) {
                    context.setInt(name, 0);
                }
            }
        }
    }
}
