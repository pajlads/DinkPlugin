package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionUtil;
import dinkplugin.util.text.ExpansionContext;

import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextPronounTagProcessor implements TagProcessor {
    private static final Pattern TEXT_PRONOUN_PATTERN = Pattern.compile("^text_pronoun\\((.*)\\)$");

    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("text_pronoun(");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion) {
        Matcher matcher = TEXT_PRONOUN_PATTERN.matcher(tag);
        if (!matcher.find()) {
            return;
        }
        if (context.getPronoun() < 0 || context.getPronoun() > 2) {
            return;
        }
        String[] options = ExpansionUtil.splitArgs(matcher.group(1));
        if (context.getPronoun() < options.length) {
            output.append(options[context.getPronoun()]);
        }
    }
}
