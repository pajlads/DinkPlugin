package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

public class SwitchTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("switch");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        // Fields split on unescaped commas ("switch" is field 0); expand the chosen field.
        String[] fields = ExpansionUtil.splitArgs(tag);

        int selector = -1;
        if (fields.length >= 2) {
            selector = resolveSelector(fields[1], context);
        }
        String choice = selector >= 0 && selector < fields.length - 2
            ? fields[selector + 2]
            : fields[fields.length - 1];
        recursiveExpansion.expand(choice, output);
    }

    // Selector: pronoun, then an int or long variable (long truncated to int), then a bool; -1 if unset.
    private int resolveSelector(String selector, ExpansionContext context) {
        if (selector.equals("pronoun")) {
            return context.getPronoun();
        }
        Integer intVal = context.getInt(selector);
        if (intVal != null) {
            return intVal;
        }
        Long longVal = context.getLong(selector);
        if (longVal != null) {
            return longVal.intValue();
        }
        Boolean boolVal = context.getBool(selector);
        return boolVal == null ? -1 : (boolVal ? 1 : 0);
    }
}
