package dinkplugin.util.text.processor;

import dinkplugin.util.text.ChatMarkupFormats;
import dinkplugin.util.text.ExpansionContext;
import dinkplugin.util.text.ExpansionUtil;

public class LongTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("long");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        // Split on '=' / ':'; without a format a long is plain (no grouping).
        ExpansionUtil.Split2 set = ExpansionUtil.split2(tag, '=');
        if (set.count != 1) {
            Long parsed = ExpansionUtil.parseLongOrNull(set.second);
            context.setLong(set.first, parsed != null ? parsed : 0L);
            return;
        }

        ExpansionUtil.Split2 get = ExpansionUtil.split2(tag, ':');
        Long stored = context.getLong(get.first);
        long value = stored != null ? stored : -1L;
        if (get.count == 1) {
            output.append(value);
        } else {
            ChatMarkupFormats.appendFormat(output, value, get.second);
        }
    }
}
