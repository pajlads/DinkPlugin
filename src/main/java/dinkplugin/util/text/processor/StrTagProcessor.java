package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

import java.util.function.UnaryOperator;

public class StrTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("str");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion) {
        int eqIdx = tag.indexOf('=');
        if (eqIdx == -1) {
            int colonIdx = tag.indexOf(':');
            if (colonIdx == -1) {
                // full name like "str_a"
                String value = context.getStr(tag);
                output.append(value != null ? value : "null");
            } else {
                String name = tag.substring(0, colonIdx); // full name like "str_a"
                String format = tag.substring(colonIdx + 1).toLowerCase();
                String value = context.getStr(name);
                if (value != null) {
                    if (format.equals("lower")) {
                        output.append(ExpansionUtil.changeCase(value, true));
                    } else if (format.equals("upper")) {
                        output.append(ExpansionUtil.changeCase(value, false));
                    } else {
                        output.append(value);
                    }
                } else {
                    output.append("null");
                }
            }
        } else {
            String name = tag.substring(0, eqIdx);
            String value = ExpansionUtil.unquote(tag.substring(eqIdx + 1));
            context.setStr(name, value);
        }
    }
}
