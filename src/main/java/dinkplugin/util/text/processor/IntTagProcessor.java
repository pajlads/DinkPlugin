package dinkplugin.util.text.processor;

import dinkplugin.util.text.ChatMarkupFormats;
import dinkplugin.util.text.ExpansionContext;
import dinkplugin.util.text.ExpansionUtil;

public class IntTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("int");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        // Split on '=' / ':' (first two parts). "int_0=" is a read, not an assignment.
        ExpansionUtil.Split2 set = ExpansionUtil.split2(tag, '=');
        if (set.count != 1) {
            context.setInt(set.first, "pronoun".equals(set.second) ? context.getPronoun() : parseValue(set.second));
            return;
        }

        ExpansionUtil.Split2 get = ExpansionUtil.split2(tag, ':');
        Integer stored = context.getInt(get.first);
        int value = stored != null ? stored : -1;
        if (get.count == 1) {
            output.append(value);
        } else {
            ChatMarkupFormats.appendFormat(output, value, get.second);
        }
    }

    private static int parseValue(String valueStr) {
        Integer parsed = ExpansionUtil.parseIntOrNull(valueStr);
        return parsed != null ? parsed : 0;
    }
}
