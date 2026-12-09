package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

public class SwitchTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("switch,");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        // tag format: "switch,selector,choice0,choice1,..."
        String[] args = ExpansionUtil.splitArgs(tag.substring(7)); // skip "switch," prefix
        if (args.length < 2) {
            output.append('<').append(tag).append('>');
            return;
        }

        int index = resolveSelector(args[0], context);
        String choice = index >= 0 && index < args.length - 1 ? args[1 + index] : args[args.length - 1];
        recursiveExpansion.expand(choice, output);
    }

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
        if (boolVal != null) {
            return boolVal ? 1 : 0;
        }
        return -1;
    }
}
