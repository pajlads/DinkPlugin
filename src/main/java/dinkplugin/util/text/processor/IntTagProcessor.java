package dinkplugin.util.text.processor;

import dinkplugin.util.text.ChatMarkupFormats;
import dinkplugin.util.text.ExpansionContext;

public class IntTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("int");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        int eqIdx = tag.indexOf('=');
        if (eqIdx != -1) {
            // assignment, e.g. "int_0=12345"
            String name = tag.substring(0, eqIdx);
            String valueStr = tag.substring(eqIdx + 1);
            context.setInt(name, "pronoun".equals(valueStr) ? context.getPronoun() : parseValue(valueStr));
            return;
        }

        int colonIdx = tag.indexOf(':');
        String name = colonIdx == -1 ? tag : tag.substring(0, colonIdx);
        Integer stored = context.getInt(name);
        int value = stored != null ? stored : -1;
        if (colonIdx == -1) {
            output.append(value);
        } else {
            ChatMarkupFormats.appendFormat(output, value, tag.substring(colonIdx + 1));
        }
    }

    private static int parseValue(String valueStr) {
        try {
            return Integer.parseInt(valueStr);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
