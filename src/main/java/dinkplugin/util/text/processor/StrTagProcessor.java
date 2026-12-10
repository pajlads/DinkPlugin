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
        // Assignment: first '=' with the rest unquoted. Read: split on ':'; unset writes nothing.
        int eqIdx = tag.indexOf('=');
        if (eqIdx != -1) {
            String name = tag.substring(0, eqIdx);
            context.setStr(name, ExpansionUtil.unquote(tag.substring(eqIdx + 1)));
            return;
        }

        ExpansionUtil.Split2 get = ExpansionUtil.split2(tag, ':');
        String value = context.getStr(get.first);
        if (value == null) {
            return;
        }
        if (get.count != 1) {
            if (get.second.equalsIgnoreCase("lower")) {
                output.append(ExpansionUtil.changeCase(value, true));
                return;
            }
            if (get.second.equalsIgnoreCase("upper")) {
                output.append(ExpansionUtil.changeCase(value, false));
                return;
            }
        }
        output.append(value);
    }
}
