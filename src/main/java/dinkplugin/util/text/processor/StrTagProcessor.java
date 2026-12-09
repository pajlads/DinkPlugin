package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

public class StrTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("str");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        int eqIdx = tag.indexOf('=');
        if (eqIdx != -1) {
            // assignment, e.g. "str_a=Hello"
            String name = tag.substring(0, eqIdx);
            context.setStr(name, ExpansionUtil.unquote(tag.substring(eqIdx + 1)));
            return;
        }

        int colonIdx = tag.indexOf(':');
        String name = colonIdx == -1 ? tag : tag.substring(0, colonIdx);
        String value = context.getStr(name);
        if (value == null) {
            output.append("null");
            return;
        }
        if (colonIdx != -1) {
            String format = tag.substring(colonIdx + 1);
            if (format.equalsIgnoreCase("lower")) {
                output.append(ExpansionUtil.changeCase(value, true));
                return;
            }
            if (format.equalsIgnoreCase("upper")) {
                output.append(ExpansionUtil.changeCase(value, false));
                return;
            }
        }
        output.append(value);
    }
}
