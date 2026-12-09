package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionContext;

public class BoolTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("bool");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        int eqIdx = tag.indexOf('=');
        if (eqIdx == -1) {
            // full name like "bool_a"
            Boolean value = context.getBool(tag);
            output.append(value == null ? -1 : (value ? 1 : 0));
        } else {
            String name = tag.substring(0, eqIdx);
            context.setBool(name, parseBool(tag.substring(eqIdx + 1)));
        }
    }

    private static Boolean parseBool(String valueStr) {
        try {
            int parsed = Integer.parseInt(valueStr);
            if (parsed == 0) {
                return Boolean.FALSE;
            }
            if (parsed == 1) {
                return Boolean.TRUE;
            }
        } catch (NumberFormatException ignored) {
            // fall through: anything other than 0/1 is unset
        }
        return null;
    }
}
