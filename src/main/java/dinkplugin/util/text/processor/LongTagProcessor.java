package dinkplugin.util.text.processor;

import dinkplugin.util.text.ChatMarkupFormats;
import dinkplugin.util.text.ExpansionContext;

public class LongTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("long");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        int eqIdx = tag.indexOf('=');
        if (eqIdx != -1) {
            // assignment, e.g. "long_0=987654321"
            String name = tag.substring(0, eqIdx);
            try {
                context.setLong(name, Long.parseLong(tag.substring(eqIdx + 1)));
            } catch (NumberFormatException e) {
                context.setLong(name, 0L);
            }
            return;
        }

        int colonIdx = tag.indexOf(':');
        String name = colonIdx == -1 ? tag : tag.substring(0, colonIdx);
        Long stored = context.getLong(name);
        long value = stored != null ? stored : -1L;
        if (colonIdx == -1) {
            ChatMarkupFormats.appendFormat(output, value, "spacer");
        } else {
            ChatMarkupFormats.appendFormat(output, value, tag.substring(colonIdx + 1));
        }
    }
}
