package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionContext;
import dinkplugin.util.text.ExpansionUtil;

public class BoolTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("bool");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        // Split on '='; anything other than 0/1 is null.
        ExpansionUtil.Split2 set = ExpansionUtil.split2(tag, '=');
        if (set.count != 1) {
            context.setBool(set.first, parseBool(set.second));
        } else {
            Boolean value = context.getBool(tag);
            output.append(value == null ? -1 : (value ? 1 : 0));
        }
    }

    private static Boolean parseBool(String valueStr) {
        Integer parsed = ExpansionUtil.parseIntOrNull(valueStr);
        if (parsed == null) {
            return null;
        }
        return parsed == 0 ? Boolean.FALSE : parsed == 1 ? Boolean.TRUE : null;
    }
}
