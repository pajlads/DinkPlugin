package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionContext;

public interface TagProcessor {
    boolean accepts(String tag);

    void process(String tag, StringBuilder output, ExpansionContext context, RecursiveExpander recursiveExpansion);

    /**
     * Expands nested tags in a text fragment, appending the result directly to {@code output}.
     */
    @FunctionalInterface
    interface RecursiveExpander {
        void expand(String text, StringBuilder output);
    }
}
