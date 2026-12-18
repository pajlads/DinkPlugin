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
     * First two parts from splitting on a separator. {@code count} is 2 when a
     * separator is followed by anything, else 1, e.g. {@code "int_0="} has
     * count 1, so it is a read, not an assignment.
     */
    public static final class Split2 {
        public final String first;
        public final String second;
        public final int count;

        private Split2(String first, String second, int count) {
            this.first = first;
            this.second = second;
            this.count = count;
        }
    }

    public static Split2 split2(String s, char ch) {
        int sep = s.indexOf(ch);
        if (sep < 0) {
            return new Split2(s, "", 1);
        }
        String rest = s.substring(sep + 1);
        int sep2 = rest.indexOf(ch);
        String second = sep2 < 0 ? rest : rest.substring(0, sep2);
        return new Split2(s.substring(0, sep), second, rest.isEmpty() ? 1 : 2);
    }

    /**
     * Splits on commas not preceded by a backslash, keeping empty parts and unquoting
     * each. Quotes and nested tags get no special treatment.
     */
    public static String[] splitArgs(String text) {
        List<String> args = new ArrayList<>();
        int start = 0;

        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == ',' && (i == 0 || text.charAt(i - 1) != '\\')) {
                args.add(unquote(text.substring(start, i)));
                start = i + 1;
            }
        }
        args.add(unquote(text.substring(start)));
        return args.toArray(new String[0]);
    }

    /**
     * Strips surrounding quotes (unless the closing quote is escaped), then unescapes
     * {@code \"} to a quote and {@code \,} to a comma.
     */
    public static String unquote(String value) {
        String s = value;
        if (!s.isEmpty() && s.charAt(0) == '"') {
            if (s.length() == 1) {
                return "";
            }
            if (s.charAt(s.length() - 1) == '"' && s.charAt(s.length() - 2) != '\\') {
                s = s.substring(1, s.length() - 1);
            }
        }
        return s.replace("\\,", ",").replace("\\\"", "\"");
    }

    public static Integer parseIntOrNull(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Long parseLongOrNull(String s) {
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Case-changes text outside {@code <...>} tags and {@code @...@} codes, using
     * Unicode case mapping.
     */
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
