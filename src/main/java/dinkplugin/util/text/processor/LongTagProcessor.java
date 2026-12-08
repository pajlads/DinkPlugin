package dinkplugin.util.text.processor;

import dinkplugin.util.text.ChatMarkupFormats;
import dinkplugin.util.text.ExpansionContext;

import java.util.function.UnaryOperator;

public class LongTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("long");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion) {
        int eqIdx = tag.indexOf('=');
        if (eqIdx == -1) {
            int colonIdx = tag.indexOf(':');
            if (colonIdx == -1) {
                // full name like "long_0"
                long value = context.getLong(tag) != null ? context.getLong(tag) : -1L;
                output.append(ChatMarkupFormats.format(value, "spacer"));
            } else {
                String name = tag.substring(0, colonIdx); // full name like "long_0"
                String format = tag.substring(colonIdx + 1);
                long value = context.getLong(name) != null ? context.getLong(name) : -1L;
                output.append(ChatMarkupFormats.format(value, format));
            }
        } else {
            String name = tag.substring(0, eqIdx);
            String valueStr = tag.substring(eqIdx + 1);
            try {
                context.setLong(name, Long.parseLong(valueStr));
            } catch (NumberFormatException e) {
                context.setLong(name, 0L);
            }
        }
    }
}
