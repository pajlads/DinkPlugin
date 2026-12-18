package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

public class TextPronounTagProcessor implements TagProcessor {
    private static final String PREFIX = "text_pronoun(";

    @Override
    public boolean accepts(String tag) {
        return tag.startsWith(PREFIX);
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion) {
        if (!tag.endsWith(")")) {
            return;
        }
        final int pronoun = context.getPronoun();
        if (pronoun < 0 || pronoun > 2) {
            return;
        }
        String[] options = ExpansionUtil.splitArgs(tag.substring(PREFIX.length(), tag.length() - 1));
        if (pronoun < options.length) {
            output.append(options[pronoun]);
        }
    }
}
