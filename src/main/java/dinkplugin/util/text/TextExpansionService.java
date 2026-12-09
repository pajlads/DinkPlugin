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
        // Bound recursion/output so crafted text cannot hang, overflow, or over-allocate.
        private static final int MAX_DEPTH = 100;
        private static final int MAX_OUTPUT_LENGTH = 100_000;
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
            expand(text, output, 0);
        }

        private void expand(String text, StringBuilder output, int depth) {
            if (depth > MAX_DEPTH) {
                // Too deep: drop this choice.
                return;
            }
            int last = 0;
            int open;
            while ((open = findUnescaped(text, last, '<')) != -1) {
                output.append(text, last, open);
                if (output.length() > MAX_OUTPUT_LENGTH) {
                    return;
                }
                int close = findClose(text, open + 1);
                if (close == -1) {
                    // An unclosed tag ends the text there.
                    return;
                }
                processTag(text.substring(open + 1, close), output, depth);
                if (output.length() > MAX_OUTPUT_LENGTH) {
                    return;
                }
                last = close + 1;
            }
            output.append(text, last, text.length());
        }

        private void processTag(String tag, StringBuilder output, int depth) {
            for (TagProcessor processor : PROCESSORS) {
                if (processor.accepts(tag)) {
                    processor.process(tag, output, context, (text, out) -> expand(text, out, depth + 1));
                    return;
                }
            }
            output.append('<').append(tag).append('>');
        }

        private static int findUnescaped(String text, int from, char ch) {
            for (int i = text.indexOf(ch, from); i != -1; i = text.indexOf(ch, i + 1)) {
                if (i == 0 || text.charAt(i - 1) != '\\') {
                    return i;
                }
            }
            return -1;
        }

        private static int findClose(String text, int from) {
            // Cond: find '>' only after the second comma (the test may contain '>').
            // Fewer than two commas means the tag is unclosed.
            if (text.regionMatches(from, "cond", 0, 4)) {
                int firstComma = text.indexOf(',', from);
                int secondComma = firstComma == -1 ? -1 : text.indexOf(',', firstComma + 1);
                if (secondComma == -1) {
                    return -1;
                }
                return findCloseFrom(text, secondComma + 1);
            }
            return findCloseFrom(text, from);
        }

        private static int findCloseFrom(String text, int from) {
            // Single pass over unescaped '<' / '>': nested opens raise the depth,
            // the close that brings it back to zero ends the tag.
            int depth = 1;
            for (int i = from; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '<' && (i == 0 || text.charAt(i - 1) != '\\')) {
                    depth++;
                } else if (c == '>' && (i == 0 || text.charAt(i - 1) != '\\') && --depth == 0) {
                    return i;
                }
            }
            return -1;
        }
    }
}
