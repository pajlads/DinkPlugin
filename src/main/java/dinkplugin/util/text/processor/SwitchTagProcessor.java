package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

import java.util.function.UnaryOperator;

public class SwitchTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("switch");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion) {
        // tag format: "switch,selector,choice0,choice1,..."
        // skip "switch," prefix
        String argsText = tag.substring(7); // "switch,".length() = 7
        String[] args = ExpansionUtil.splitArgs(argsText);
        if (args.length < 2) {
            output.append('<').append(tag).append('>');
            return;
        }

        String selector = args[0];
        int index = resolveSelector(selector, context);

        String choice;
        if (index >= 0 && index < args.length - 1) {
            choice = args[1 + index];
        } else {
            choice = args[args.length - 1];
        }

        output.append(recursiveExpansion.apply(choice));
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
