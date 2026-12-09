package dinkplugin.util.text;

import lombok.experimental.UtilityClass;

import java.util.Locale;
import java.time.LocalDate;

@UtilityClass
public class ChatMarkupFormats {
    private static final String[] MONTHS = {
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };
    private static final LocalDate BASE_DATE = LocalDate.of(1970, 1, 1);
    private static final long[] POW10 = {
        1L, 10L, 100L, 1_000L, 10_000L, 100_000L, 1_000_000L, 10_000_000L,
        100_000_000L, 1_000_000_000L, 10_000_000_000L, 100_000_000_000L,
        1_000_000_000_000L, 10_000_000_000_000L, 100_000_000_000_000L,
        1_000_000_000_000_000L, 10_000_000_000_000_000L, 100_000_000_000_000_000L,
        1_000_000_000_000_000_000L
    };

    public static String format(Object value, String format) {
        if (value == null) {
            return "";
        }
        if (value instanceof Integer || value instanceof Long) {
            return format(((Number) value).longValue(), format);
        }
        if (value instanceof Number) {
            return formatFloatingPoint((Number) value, format);
        }
        return value.toString();
    }

    public static String format(int value, String format) {
        return format((long) value, format);
    }

    public static String format(long value, String format) {
        StringBuilder output = new StringBuilder(16);
        appendFormat(output, value, format);
        return output.toString();
    }

    /**
     * Appends {@code value} formatted per {@code format} to {@code output}. Integral values are
     * formatted with plain arithmetic, avoiding {@code String.format} and regexes on this hot path.
     */
    public static void appendFormat(StringBuilder output, long value, String format) {
        if (format.startsWith("scale_")) {
            appendScale(output, value, format);
        } else if (format.startsWith("spacer_")) {
            appendSpacer(output, value, format);
        } else if (format.startsWith("decimal_")) {
            appendDecimal(output, value, format, false);
        } else if (format.startsWith("percent_")) {
            appendDecimal(output, value, format, true);
        } else if (format.startsWith("zeropad_")) {
            appendZeropad(output, value, format);
        } else {
            switch (format) {
                case "spacer":
                    appendGrouped(output, value);
                    break;
                case "percent":
                    output.append(value).append('%');
                    break;
                case "date":
                    appendDate(output, value);
                    break;
                default:
                    output.append(value);
                    break;
            }
        }
    }

    private static void appendSpacer(StringBuilder output, long value, String format) {
        int end = specEnd(format);
        int decimals = clampDecimals(parseInt(format, 7, end, 0));
        if (decimals == 0) {
            appendGrouped(output, value);
            return;
        }
        long divisor = POW10[decimals];
        long abs = Math.abs(value);
        if (value < 0) {
            output.append('-');
        }
        appendGrouped(output, abs / divisor);
        appendFraction(output, abs % divisor, decimals, end == format.length());
    }

    private static void appendDecimal(StringBuilder output, long value, String format, boolean percent) {
        int end = specEnd(format);
        int decimals = clampDecimals(parseInt(format, 8, end, percent ? 0 : 2));
        long divisor = POW10[decimals];
        long abs = Math.abs(value);
        if (value < 0) {
            output.append('-');
        }
        output.append(abs / divisor);
        // Percent values never trim trailing zeros: the previous implementation trimmed with
        // the regex "0+$", which cannot match before the trailing '%'. Preserved for compatibility.
        appendFraction(output, abs % divisor, decimals, !percent && end == format.length());
        if (percent) {
            output.append('%');
        }
    }

    /**
     * Appends '.' followed by {@code fraction} zero-padded to {@code decimals} digits.
     */
    private static void appendFraction(StringBuilder output, long fraction, int decimals, boolean trimZeros) {
        char[] digits = new char[decimals];
        for (int i = decimals - 1; i >= 0; i--) {
            digits[i] = (char) ('0' + fraction % 10);
            fraction /= 10;
        }
        int len = decimals;
        if (trimZeros) {
            while (len > 0 && digits[len - 1] == '0') {
                len--;
            }
        }
        if (len > 0) {
            output.append('.').append(digits, 0, len);
        }
    }

    private static void appendZeropad(StringBuilder output, long value, String format) {
        int width = parseInt(format, 8, format.length(), 3);
        if (value < 0) {
            output.append(value);
            return;
        }
        String digits = Long.toString(value);
        for (int i = digits.length(); i < width; i++) {
            output.append('0');
        }
        output.append(digits);
    }

    private static void appendDate(StringBuilder output, long value) {
        if (value < 0 || value >= 364868) {
            output.append('-');
            return;
        }
        LocalDate date = BASE_DATE.plusDays(value + 11745);
        output.append(date.getDayOfMonth())
            .append('-')
            .append(MONTHS[date.getMonthValue() - 1])
            .append('-')
            .append(date.getYear());
    }

    private static void appendScale(StringBuilder output, long value, String format) {
        int end = specEnd(format);
        boolean trimZeros = end == format.length();

        int width;
        int decimals;
        int sep = format.indexOf('_', 6);
        if (sep == -1 || sep >= end) {
            width = parseInt(format, 6, end, 0);
            decimals = 0;
        } else {
            width = parseInt(format, 6, sep, 0);
            decimals = clampDecimals(parseInt(format, sep + 1, end, 0));
        }

        long abs = Math.abs(value);
        if (digitCount(abs) > width) {
            if (abs >= 100 && digitCount(abs / 1_000) <= width) {
                appendScaled(output, value, 1_000, 'K', decimals, trimZeros);
                return;
            }
            if (abs >= 100_000 && digitCount(abs / 1_000_000) <= width) {
                appendScaled(output, value, 1_000_000, 'M', decimals, trimZeros);
                return;
            }
            if (abs >= 100_000_000 && digitCount(abs / 1_000_000_000L) <= width) {
                appendScaled(output, value, 1_000_000_000L, 'B', decimals, trimZeros);
                return;
            }
        }
        appendGrouped(output, value);
    }

    private static void appendScaled(StringBuilder output, long value, long divisor, char suffix, int decimals, boolean trimZeros) {
        if (value < 0) {
            output.append('-');
        }
        long scaled = Math.abs(value / divisor);
        if (decimals <= 0) {
            appendGrouped(output, scaled);
        } else {
            output.append(scaled);
            // Extract fractional digits one at a time to avoid overflow-prone scaling arithmetic.
            long remainder = Math.abs(value % divisor);
            char[] digits = new char[decimals];
            for (int i = 0; i < decimals; i++) {
                remainder *= 10;
                digits[i] = (char) ('0' + remainder / divisor);
                remainder %= divisor;
            }
            int len = decimals;
            if (trimZeros) {
                while (len > 0 && digits[len - 1] == '0') {
                    len--;
                }
            }
            if (len > 0) {
                output.append('.').append(digits, 0, len);
            }
        }
        output.append(suffix);
    }

    /**
     * Appends {@code value} with thousands separators, e.g. {@code 1,234,567}.
     */
    private static void appendGrouped(StringBuilder output, long value) {
        String digits = Long.toString(value);
        int len = digits.length();
        int start = digits.charAt(0) == '-' ? 1 : 0;
        if (start == 1) {
            output.append('-');
        }
        for (int i = start; i < len; i++) {
            if (i > start && (len - i) % 3 == 0) {
                output.append(',');
            }
            output.append(digits.charAt(i));
        }
    }

    private static int digitCount(long value) {
        int digits = 1;
        while (value >= 10) {
            value /= 10;
            digits++;
        }
        return digits;
    }

    /**
     * Index just past the numeric spec, excluding a trailing {@code _z} (keep-zeros) modifier.
     */
    private static int specEnd(String format) {
        int len = format.length();
        return len >= 2 && format.charAt(len - 2) == '_' && format.charAt(len - 1) == 'z' ? len - 2 : len;
    }

    private static int parseInt(String format, int start, int end, int fallback) {
        if (start >= end) {
            return fallback;
        }
        int i = start;
        boolean negative = false;
        char first = format.charAt(i);
        if (first == '-' || first == '+') {
            negative = first == '-';
            i++;
            if (i >= end) {
                return fallback;
            }
        }
        long result = 0;
        for (; i < end; i++) {
            char c = format.charAt(i);
            if (c < '0' || c > '9') {
                return fallback;
            }
            result = result * 10 + (c - '0');
            if (result > Integer.MAX_VALUE) {
                return fallback;
            }
        }
        return negative ? (int) -result : (int) result;
    }

    private static int clampDecimals(int decimals) {
        return Math.max(0, Math.min(18, decimals));
    }

    // Non-integral values never occur in the int/long tag processors; retain the legacy
    // floating-point behaviour for them (including truncation via longValue() for scale/spacer_N).
    private static String formatFloatingPoint(Number value, String format) {
        if (format.startsWith("scale_") || format.startsWith("spacer_")) {
            return format(value.longValue(), format);
        }
        if (format.startsWith("decimal_")) {
            int end = specEnd(format);
            int decimals = parseInt(format, 8, end, 2);
            String formatted = String.format(Locale.ROOT, "%." + decimals + "f", value.doubleValue() / Math.pow(10, decimals));
            return end == format.length() ? trimTrailingZeros(formatted) : formatted;
        }
        if (format.startsWith("percent_")) {
            int decimals = parseInt(format, 8, specEnd(format), 0);
            return String.format(Locale.ROOT, "%." + decimals + "f%%", value.doubleValue() / Math.pow(10, decimals));
        }
        switch (format) {
            case "spacer":
                return trimTrailingZeros(String.format(Locale.ROOT, "%,f", value.doubleValue()));
            case "percent":
                return String.format(Locale.ROOT, "%.0f%%", value.doubleValue());
            case "date":
                return "-";
            default:
                return value.toString();
        }
    }

    private static String trimTrailingZeros(String text) {
        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == '0') {
            end--;
        }
        if (end > 0 && text.charAt(end - 1) == '.') {
            end--;
        }
        return end == text.length() ? text : text.substring(0, end);
    }
}
