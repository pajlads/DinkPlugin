package dinkplugin.util.text.processor;

import dinkplugin.util.text.ExpansionContext;

import java.util.function.UnaryOperator;

public class TextTagProcessor implements TagProcessor {
    @Override
    public boolean accepts(String tag) {
        return tag.startsWith("col=") || tag.equals("/col")
            || tag.startsWith("u=") || tag.equals("u") || tag.equals("/u")
            || tag.startsWith("shad=") || tag.equals("shad") || tag.equals("/shad")
            || tag.startsWith("str=") || tag.equals("str") || tag.equals("/str")
            || tag.equals("br") || tag.equals("n")
            || tag.equals("lt") || tag.equals("gt") || tag.equals("at")
            || tag.equals("nbh") || tag.equals("nbsp") || tag.equals("shy")
            || tag.startsWith("img=");
    }

    @Override
    public void process(String tag, StringBuilder output, ExpansionContext context, UnaryOperator<String> recursiveExpansion) {
        output.append('<').append(tag).append('>');
    }
}
