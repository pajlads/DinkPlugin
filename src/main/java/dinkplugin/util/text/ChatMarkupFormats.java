package dinkplugin.util.text;

import lombok.experimental.UtilityClass;

import java.time.LocalDate;
import java.util.Locale;

@UtilityClass
public class ChatMarkupFormats {
    private static final String[] MONTHS = {
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };
    private static final LocalDate BASE_DATE = LocalDate.of(1970, 1, 1);

    // Clamp specs: values are int32/int64, so 18 is generous and bounds expansion.
    private static final int MAX_DECIMALS = 18;
    private static final int MAX_ZEROPAD_WIDTH = 18;

    private static final long[] SCALE_DIVISORS = {1_000L, 1_000_000L, 1_000_000_000L};
    private static final long[] SCALE_MIN_MAGNITUDES = {100L, 100_000L, 100_000_000L};
    private static final char[] SCALE_SUFFIXES = {'K', 'M', 'B'};

    /**
     * Appends {@code value} per {@code format} (lowercased): {@code spacer},
     * {@code percent}, {@code date}, {@code spacer_}/{@code decimal_}/{@code percent_}
     * with {@code <n>[_z]}, {@code scale_<width>[_<decimals>][_z]},
     * {@code zeropad_<width>}, or {@code time_UNIT_STYLE[_LARGEST[_ms]]} (see
     * {@link #appendTime}); anything else (including bare {@code time}) is plain.
     */
    public static void appendFormat(StringBuilder output, long value, String format) {
        format = format.toLowerCase(Locale.ROOT);
        if (format.equals("spacer")) {
            appendFixed(output, value, 0, true, true);
        } else if (format.equals("percent")) {
            appendFixed(output, value, 0, false, true);
            output.append('%');
        } else if (format.equals("date")) {
            appendDate(output, value);
        } else if (format.startsWith("time_")) {
            appendTime(output, value, format.substring("time_".length()));
        } else if (format.startsWith("spacer_") || format.startsWith("decimal_") || format.startsWith("percent_")) {
            // "<n>[_z]" after the prefix: n decimals (0 when empty/unparsable); _z keeps trailing zeros.
            String spec = format.substring(format.indexOf('_') + 1);
            boolean trimZeros = true;
            if (hasKeepZeros(spec)) {
                trimZeros = false;
                spec = spec.substring(0, spec.length() - 2);
            }
            Integer parsed = ExpansionUtil.parseIntOrNull(spec);
            int decimals = parsed != null ? clampInt(parsed, MAX_DECIMALS) : 0;
            appendFixed(output, value, decimals, format.startsWith("spacer_"), trimZeros);
            if (format.startsWith("percent_")) {
                output.append('%');
            }
        } else if (format.startsWith("scale_")) {
            appendScale(output, value, format);
        } else if (format.startsWith("zeropad_")) {
            Integer parsed = ExpansionUtil.parseIntOrNull(format.substring("zeropad_".length()));
            int width = parsed != null ? clampInt(parsed, MAX_ZEROPAD_WIDTH) : 0;
            if (value >= 0) {
                int nd = digitCountUnsigned(value);
                for (int k = nd; k < width; k++) {
                    output.append('0');
                }
            }
            output.append(value);
        } else {
            output.append(value);
        }
    }

    private static int clampInt(int value, int max) {
        return Math.max(0, Math.min(max, value));
    }

    /**
     * Whether {@code s} ends with the keep-zeros modifier {@code _z}.
     */
    private static boolean hasKeepZeros(String s) {
        int len = s.length();
        return len >= 2 && s.charAt(len - 2) == '_' && s.charAt(len - 1) == 'z';
    }

    /**
     * Appends the magnitude with {@code decimals} fraction digits, zero-padded on the
     * left so the fraction fits; grouped if {@code group}. Non-positive decimals
     * writes the plain (optionally grouped) integer.
     */
    private static void appendFixed(StringBuilder output, long value, int decimals, boolean group, boolean trimZeros) {
        decimals = clampInt(decimals, MAX_DECIMALS);
        boolean neg = value < 0;
        String digits = Long.toUnsignedString(neg ? -value : value);
        if (neg) {
            output.append('-');
        }
        if (decimals <= 0) {
            if (group) {
                appendGroupedDigits(output, digits);
            } else {
                output.append(digits);
            }
            return;
        }

        // View the magnitude as `pad` leading zeros followed by `digits`; the
        // integer part is the first intLen chars of that view, the fraction the rest.
        int pad = Math.max(0, decimals + 1 - digits.length());
        int intLen = digits.length() + pad - decimals;
        for (int i = 0; i < intLen; i++) {
            if (group && i > 0 && (intLen - i) % 3 == 0) {
                output.append(',');
            }
            output.append(paddedChar(digits, pad, i));
        }

        int fracLen = decimals;
        if (trimZeros) {
            while (fracLen > 0 && paddedChar(digits, pad, intLen + fracLen - 1) == '0') {
                fracLen--;
            }
        }
        if (fracLen > 0) {
            output.append('.');
            for (int i = 0; i < fracLen; i++) {
                output.append(paddedChar(digits, pad, intLen + i));
            }
        }
    }

    private static char paddedChar(String digits, int pad, int idx) {
        return idx < pad ? '0' : digits.charAt(idx - pad);
    }

    /**
     * Appends unsigned {@code digits} with thousands separators, e.g. {@code 1,234,567}.
     */
    private static void appendGroupedDigits(StringBuilder output, String digits) {
        int len = digits.length();
        int first = Math.min(len, len % 3 == 0 ? 3 : len % 3);
        output.append(digits, 0, first);
        for (int i = first; i < len; i += 3) {
            output.append(',');
            output.append(digits, i, Math.min(i + 3, len));
        }
    }

    /**
     * Appends a duration per {@code time_UNIT_STYLE[_LARGEST[_ms]]}, mirroring Modern Chat's
     * {@code ChatMarkupFormats}: UNIT is {@code c} (ticks, 600ms each), {@code s}, {@code m}, or
     * anything else (milliseconds); STYLE is {@code clk} (time of day "HH:MM"), {@code n} (clock,
     * truncated, with {@code _ms} adding hundredths), {@code w}/{@code wm} (words), or anything
     * else (plain number); LARGEST is {@code d}/{@code h}/{@code m} ({@code dt}/{@code ht} cap
     * words at two units). Malformed specs (missing style, or missing largest for a non-{@code clk}
     * style) print the plain number rather than throwing, as with the other formats here.
     */
    private static void appendTime(StringBuilder output, long value, String spec) {
        int unitEnd = spec.indexOf('_');
        if (unitEnd < 0) {
            output.append(value);
            return;
        }
        String unit = spec.substring(0, unitEnd);
        String rest = spec.substring(unitEnd + 1);
        int styleEnd = rest.indexOf('_');
        String style = styleEnd < 0 ? rest : rest.substring(0, styleEnd);

        long millis;
        switch (unit) {
            case "c":
                millis = value * 600L;
                break;
            case "s":
                millis = value * 1000L;
                break;
            case "m":
                millis = value * 60_000L;
                break;
            default:
                millis = value;
                break;
        }

        if (style.equals("clk")) {
            appendClockOfDay(output, millis);
            return;
        }
        if (styleEnd < 0) {
            output.append(value);
            return;
        }

        String largestAndRest = rest.substring(styleEnd + 1);
        int largestEnd = largestAndRest.indexOf('_');
        String largest = largestEnd < 0 ? largestAndRest : largestAndRest.substring(0, largestEnd);
        if (largest.isEmpty()) {
            output.append(value);
            return;
        }
        boolean showMillis = largestEnd >= 0 && tokenEquals(largestAndRest, largestEnd + 1, "ms");
        boolean twoUnits = false;
        if (largest.equals("dt")) {
            largest = "d";
            twoUnits = true;
        } else if (largest.equals("ht")) {
            largest = "h";
            twoUnits = true;
        }

        if (style.equals("w")) {
            if ((unit.equals("s") || unit.equals("c")) && millis < 2000L) {
                output.append("a moment");
                return;
            }
            if (unit.equals("m") && millis <= 60_000L) {
                output.append("a minute");
                return;
            }
        }

        long millisPart = millis % 1000L;
        long totalSeconds = millis / 1000L;
        long totalMinutes = totalSeconds / 60L;
        long totalHours = totalMinutes / 60L;
        long days = 0;
        long hours = 0;
        long minutes = 0;
        long seconds = 0;
        switch (largest) {
            case "m":
                minutes = totalMinutes;
                seconds = totalSeconds % 60L;
                break;
            case "h":
                hours = totalHours;
                minutes = totalMinutes % 60L;
                seconds = totalSeconds % 60L;
                break;
            case "d":
                days = totalHours / 24L;
                hours = totalHours % 24L;
                minutes = totalMinutes % 60L;
                seconds = totalSeconds % 60L;
                break;
            default:
                break;
        }

        switch (style) {
            case "n":
                appendClock(output, largest, days, hours, minutes, seconds, millisPart, showMillis);
                break;
            case "w":
                appendWords(output, largest, days, hours, minutes, seconds, false, twoUnits);
                break;
            case "wm":
                appendWords(output, largest, days, hours, minutes, seconds, true, twoUnits);
                break;
            default:
                output.append(value);
                break;
        }
    }

    // Whether the token of {@code s} starting at {@code from} (to the next '_' or the end) equals {@code token}.
    private static boolean tokenEquals(String s, int from, String token) {
        int end = s.indexOf('_', from);
        if (end < 0) {
            end = s.length();
        }
        return end - from == token.length() && s.regionMatches(from, token, 0, token.length());
    }

    private static void appendClockOfDay(StringBuilder output, long millis) {
        long minuteOfDay = millis / 60_000L % 1440L;
        if (minuteOfDay < 0) {
            minuteOfDay += 1440L;
        }
        appendPad2(output, minuteOfDay / 60L);
        output.append(':');
        appendPad2(output, minuteOfDay % 60L);
    }

    private static void appendClock(StringBuilder output, String largest, long days, long hours, long minutes, long seconds, long millisPart, boolean showMillis) {
        if (days < 0 || hours < 0 || minutes < 0 || seconds < 0 || millisPart < 0) {
            output.append('-');
            return;
        }
        boolean started = false;
        if (largest.equals("d") && days > 0) {
            output.append(days);
            started = true;
        }
        if (largest.equals("d") || largest.equals("h")) {
            if (started) {
                output.append(':');
                appendPad2(output, hours);
            } else if (hours > 0) {
                output.append(hours);
                started = true;
            }
        }
        if (started) {
            output.append(':');
            appendPad2(output, minutes);
        } else {
            output.append(minutes);
        }
        output.append(':');
        appendPad2(output, seconds);
        if (showMillis) {
            output.append('.');
            appendPad2(output, millisPart / 10L);
        }
    }

    private static void appendWords(StringBuilder output, String largest, long days, long hours, long minutes, long seconds, boolean skipSeconds, boolean twoUnits) {
        int emitted = 0;
        int limit = twoUnits ? 2 : Integer.MAX_VALUE;
        if (largest.equals("d")) {
            emitted = appendUnit(output, emitted, limit, days, "day", "days");
        }
        if (largest.equals("d") || largest.equals("h")) {
            emitted = appendUnit(output, emitted, limit, hours, "hour", "hours");
        }
        emitted = appendUnit(output, emitted, limit, minutes, "minute", "minutes");
        if (!skipSeconds) {
            emitted = appendUnit(output, emitted, limit, seconds, "second", "seconds");
        }
        if (emitted == 0) {
            output.append("0 minutes");
        }
    }

    private static int appendUnit(StringBuilder output, int emitted, int limit, long count, String singular, String plural) {
        if (count <= 0 || emitted >= limit) {
            return emitted;
        }
        if (emitted > 0) {
            output.append(", ");
        }
        output.append(count).append(' ').append(count == 1L ? singular : plural);
        return emitted + 1;
    }

    private static void appendPad2(StringBuilder output, long value) {
        if (value >= 0 && value < 10) {
            output.append('0');
        }
        output.append(value);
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

    /**
     * Parses {@code "<width>[_<decimals>][_z]"} and delegates to appendScaled.
     */
    private static void appendScale(StringBuilder output, long value, String format) {
        String rest = format.substring("scale_".length());
        boolean trimZeros = true;
        if (hasKeepZeros(rest)) {
            trimZeros = false;
            rest = rest.substring(0, rest.length() - 2);
        }
        ExpansionUtil.Split2 split = ExpansionUtil.split2(rest, '_');
        Integer parsedWidth = ExpansionUtil.parseIntOrNull(split.first);
        int width = parsedWidth != null ? parsedWidth : 0;
        int decimals = 0;
        if (split.count > 1) {
            Integer parsed = ExpansionUtil.parseIntOrNull(split.second);
            if (parsed != null) {
                decimals = clampInt(parsed, MAX_DECIMALS);
            }
        }
        appendScaled(output, value, width, decimals, trimZeros);
    }

    /**
     * Appends {@code value} scaled with K/M/B when its digit count exceeds {@code width}
     * and the scaled value fits, else plain. The fraction is built digit-by-digit from
     * the remainder to avoid overflow.
     */
    private static void appendScaled(StringBuilder output, long value, int width, int decimals, boolean trimZeros) {
        long mag = value < 0 ? -value : value;
        long div = 0;
        char suffix = 0;

        if (digitCountUnsigned(mag) > width) {
            for (int i = 0; i < SCALE_DIVISORS.length; i++) {
                if (Long.compareUnsigned(mag, SCALE_MIN_MAGNITUDES[i]) >= 0
                    && digitCountUnsigned(Long.divideUnsigned(mag, SCALE_DIVISORS[i])) <= width) {
                    div = SCALE_DIVISORS[i];
                    suffix = SCALE_SUFFIXES[i];
                    break;
                }
            }
        }
        if (div == 0) {
            output.append(value);
            return;
        }

        decimals = clampInt(decimals, MAX_DECIMALS);
        if (value < 0) {
            output.append('-');
        }
        output.append(Long.toUnsignedString(Long.divideUnsigned(mag, div)));
        if (decimals > 0) {
            long remainder = Long.remainderUnsigned(mag, div);
            char[] digits = new char[decimals];
            for (int i = 0; i < decimals; i++) {
                remainder *= 10;
                digits[i] = (char) ('0' + remainder / div);
                remainder %= div;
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

    private static int digitCountUnsigned(long value) {
        int digits = 1;
        while (Long.compareUnsigned(value, 10) >= 0) {
            value = Long.divideUnsigned(value, 10);
            digits++;
        }
        return digits;
    }
}
