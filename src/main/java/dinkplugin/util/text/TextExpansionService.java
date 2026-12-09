package dinkplugin.util.text;

import dinkplugin.util.text.processor.BoolTagProcessor;
import dinkplugin.util.text.processor.CondTagProcessor;
import dinkplugin.util.text.processor.IntTagProcessor;
import dinkplugin.util.text.processor.LongTagProcessor;
import dinkplugin.util.text.processor.StrTagProcessor;
import dinkplugin.util.text.processor.SwitchTagProcessor;
import dinkplugin.util.text.processor.TagProcessor;
import dinkplugin.util.text.processor.TextPronounTagProcessor;
import dinkplugin.util.text.processor.TextTagProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public class TextExpansionService {

    /**
     * Expands the game text with all supported tags and formatting.
     */
    public static String expandText(String input, ExpansionContext context) {
        if (input == null || !input.contains("<")) {
            return input;
        }

        try {
            StringBuilder output = new StringBuilder(input.length());
            new Expander(context).expand(input, output);
            return output.toString();
        } catch (Exception e) {
            log.warn("Error expanding text: {}", input, e);
            return input;
        }
    }

    @RequiredArgsConstructor
    private static class Expander implements TagProcessor.RecursiveExpander {
        private static final List<TagProcessor> PROCESSORS = List.of(
            new TextTagProcessor(),
            new IntTagProcessor(),
            new LongTagProcessor(),
            new StrTagProcessor(),
            new BoolTagProcessor(),
            new SwitchTagProcessor(),
            new CondTagProcessor(),
            new TextPronounTagProcessor()
        );

        private final ExpansionContext context;

        @Override
        public void expand(String text, StringBuilder output) {
            int last = 0;
            int open;
            while ((open = findOpen(text, last)) != -1) {
                int close = findClose(text, open + 1);
                if (close == -1) {
                    break;
                }
                output.append(text, last, open);
                processTag(text.substring(open + 1, close), output);
                last = close + 1;
            }
            output.append(text, last, text.length());
        }

        private void processTag(String tag, StringBuilder output) {
            for (TagProcessor processor : PROCESSORS) {
                if (processor.accepts(tag)) {
                    processor.process(tag, output, context, this);
                    return;
                }
            }
            output.append('<').append(tag).append('>');
        }

        private static int findOpen(String text, int from) {
            for (int i = text.indexOf('<', from); i != -1; i = text.indexOf('<', i + 1)) {
                if (i == 0 || text.charAt(i - 1) != '\\') {
                    return i;
                }
            }
            return -1;
        }

        private static int findClose(String text, int from) {
            // For cond tags, find the second comma first, then find the closing bracket from there
            // (the condition itself may contain a '>' comparison that is not a closing bracket).
            if (text.regionMatches(from, "cond,", 0, 5)) {
                int firstComma = text.indexOf(',', from);
                int secondComma = text.indexOf(',', firstComma + 1);
                if (secondComma != -1) {
                    return findCloseFrom(text, secondComma + 1);
                }
            }
            return findCloseFrom(text, from);
        }

        private static int findCloseFrom(String text, int from) {
            int depth = 1;
            int pos = from;
            while (depth > 0) {
                int open = findOpen(text, pos);
                int close = text.indexOf('>', pos);
                if (close == -1) {
                    return -1;
                }
                if (open != -1 && open < close) {
                    pos = open + 1;
                    depth++;
                } else {
                    pos = close + 1;
                    depth--;
                }
            }
            return pos - 1;
        }
    }
}
