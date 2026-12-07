package dinkplugin.util.text;

import lombok.experimental.UtilityClass;

import java.util.ArrayList;
import java.util.List;

@UtilityClass
public class ExpansionUtil {

    public static String[] splitArgs(String text) {
        List<String> args = new ArrayList<>();
        int start = 0;
        boolean inQuote = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' && (i == 0 || text.charAt(i - 1) != '\\')) {
                inQuote = !inQuote;
            } else if (c == ',' && !inQuote && (i == 0 || text.charAt(i - 1) != '\\')) {
                args.add(unquote(text.substring(start, i).replace("\\,", ",")));
                start = i + 1;
            }
        }
        args.add(unquote(text.substring(start).replace("\\,", ",")));
        return args.toArray(new String[0]);
    }

    public static String unquote(String value) {
        if (value.startsWith("\"")) {
            if (value.length() == 1) {
                return "";
            } else if (value.endsWith("\"") && !value.endsWith("\\\"")) {
                value = value.substring(1, value.length() - 1);
            }
        }
        return value.replace("\\\"", "\"");
    }

    public static String changeCase(String text, boolean lower) {
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '<' || c == '@') {
                char endChar = c == '<' ? '>' : '@';
                int end = text.indexOf(endChar, i + 1);
                if (end != -1) {
                    out.append(text, i, end + 1);
                    i = end + 1;
                    continue;
                }
            }
            out.append(lower ? Character.toLowerCase(c) : Character.toUpperCase(c));
            i++;
        }
        return out.toString();
    }

}
