package dinkplugin.util.text;

import lombok.experimental.UtilityClass;
import net.runelite.api.ChatMessageType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@UtilityClass
public class ExpansionUtil {

    public static final Set<ChatMessageType> NON_EXPANDABLE = Collections.unmodifiableSet(EnumSet.of(
        ChatMessageType.PUBLICCHAT, ChatMessageType.PRIVATECHAT, ChatMessageType.PRIVATECHATOUT,
        ChatMessageType.FRIENDSCHAT, ChatMessageType.AUTOTYPER, ChatMessageType.SPAM,
        ChatMessageType.CLAN_CHAT, ChatMessageType.CLAN_GUEST_CHAT, ChatMessageType.CLAN_GIM_CHAT
    ));

    /**
     * Splits comma-separated tag arguments, honoring double quotes and
     * backslash-escaped commas/quotes. Returned arguments are unquoted.
     */
    public static String[] splitArgs(String text) {
        List<String> args = new ArrayList<>();
        int start = 0;
        boolean inQuote = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' && (i == 0 || text.charAt(i - 1) != '\\')) {
                inQuote = !inQuote;
            } else if (c == ',' && !inQuote && (i == 0 || text.charAt(i - 1) != '\\')) {
                args.add(splitArg(text, start, i));
                start = i + 1;
            }
        }
        args.add(splitArg(text, start, text.length()));
        return args.toArray(new String[0]);
    }

    private static String splitArg(String text, int start, int end) {
        return unquote(text.substring(start, end).replace("\\,", ","));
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
