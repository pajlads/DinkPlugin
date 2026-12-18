package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionContext;

import java.util.function.UnaryOperator;

public interface TagProcessor {
    boolean accepts(String tag);

    void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion);
}
