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

    public static String format(Object value, String format) {
        if (value == null || value.toString().isEmpty()) {
            return "";
        }

        // Parse format like "scale_3", "scale_3_1", "scale_3_1_z"
        if (format.startsWith("scale_")) {
            return formatScale(value, format.substring(6));
        }

        // spacer_N and spacer_N_z
        if (format.startsWith("spacer_")) {
            return formatSpacer(value, format.substring(7));
        }

        // decimal_N and decimal_N_z
        if (format.startsWith("decimal_")) {
            return formatDecimal(value, format.substring(8));
        }

        // percent_N and percent_N_z
        if (format.startsWith("percent_")) {
            return formatPercent(value, format.substring(8));
        }

        // zeropad_N
        if (format.startsWith("zeropad_")) {
            return formatZeropad(value, format.substring(8));
        }

        switch (format) {
            case "spacer":
                return formatWithCommas(value);
            case "percent":
                double num = ((Number) value).doubleValue();
                return String.format(Locale.ROOT, "%.0f%%", num);
            case "date":
                long days;
                if (value instanceof Integer) {
                    days = (Integer) value;
                } else if (value instanceof Long) {
                    days = (Long) value;
                } else {
                    return "-";
                }
                if (days >= 0 && days < 364868) {
                    LocalDate baseDate = LocalDate.of(1970, 1, 1);
                    LocalDate targetDate = baseDate.plusDays(days + 11745);

                    int day = targetDate.getDayOfMonth();
                    String month = MONTHS[targetDate.getMonthValue() - 1];
                    int year = targetDate.getYear();

                    return String.format(Locale.ROOT, "%d-%s-%d", day, month, year);
                }
                return "-";
            default:
                break;
        }

        return value.toString();
    }

    public static String format(int value, String format) {
        return format((Object) value, format);
    }

    public static String format(long value, String format) {
        return format((Object) value, format);
    }

    private static String formatSpacer(Object value, String spec) {
        boolean trimZeros = true;
        if (spec.endsWith("_z")) {
            trimZeros = false;
            spec = spec.substring(0, spec.length() - 2);
        }

        int decimals = 0;
        try {
            decimals = Integer.parseInt(spec);
        } catch (NumberFormatException ignored) {}

        long v = ((Number) value).longValue();
        boolean neg = v < 0;
        long a = neg ? -v : v;

        if (decimals <= 0) {
            String formatted = formatWithCommas(a);
            return neg ? "-" + formatted : formatted;
        }

        // Scale the value by 10^decimals to get the fractional part
        long divisor = 1;
        for (int i = 0; i < decimals; i++) {
            divisor *= 10;
        }

        long intPart = a / divisor;
        long fracPart = a % divisor;

        String intStr = formatWithCommas(intPart);
        String fracStr = String.format(Locale.ROOT, "%0" + decimals + "d", fracPart);

        if (trimZeros) {
            fracStr = fracStr.replaceAll("0+$", "");
        }

        String result = intStr;
        if (!fracStr.isEmpty()) {
            result += "." + fracStr;
        }

        return neg ? "-" + result : result;
    }

    private static String formatDecimal(Object value, String spec) {
        boolean trimZeros = true;
        if (spec.endsWith("_z")) {
            trimZeros = false;
            spec = spec.substring(0, spec.length() - 2);
        }

        int decimals = 2;
        try {
            decimals = Integer.parseInt(spec);
        } catch (NumberFormatException ignored) {}

        double num = ((Number) value).doubleValue();
        double result = num / Math.pow(10, decimals);

        String formatStr = "%." + decimals + "f";
        String formatted = String.format(Locale.ROOT, formatStr, result);

        if (trimZeros) {
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return formatted;
    }

    private static String formatPercent(Object value, String spec) {
        boolean trimZeros = true;
        if (spec.endsWith("_z")) {
            trimZeros = false;
            spec = spec.substring(0, spec.length() - 2);
        }

        int decimals = 0;
        try {
            decimals = Integer.parseInt(spec);
        } catch (NumberFormatException ignored) {}

        double num = ((Number) value).doubleValue();
        double result = num / Math.pow(10, decimals);

        String formatStr = "%." + decimals + "f%%";
        String formatted = String.format(Locale.ROOT, formatStr, result);

        if (trimZeros) {
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return formatted;
    }

    private static String formatZeropad(Object value, String spec) {
        int width = 3;
        try {
            width = Integer.parseInt(spec);
        } catch (NumberFormatException ignored) {}

        if (value instanceof Integer) {
            int num = (Integer) value;
            if (num >= 0) {
                return String.format(Locale.ROOT, "%0" + width + "d", num);
            } else {
                return Integer.toString(num);
            }
        } else if (value instanceof Long) {
            long num = (Long) value;
            if (num >= 0) {
                return String.format(Locale.ROOT, "%0" + width + "d", num);
            } else {
                return Long.toString(num);
            }
        }
        return value.toString();
    }

    private static String formatScale(Object value, String spec) {
        boolean trimZeros = true;
        if (spec.endsWith("_z")) {
            trimZeros = false;
            spec = spec.substring(0, spec.length() - 2);
        }

        int width = 0;
        int decimals = 0;

        String[] parts = spec.split("_");
        if (parts.length >= 1) {
            try {
                width = Integer.parseInt(parts[0]);
            } catch (NumberFormatException ignored) {}
        }
        if (parts.length >= 2) {
            try {
                decimals = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ignored) {}
        }

        long v = ((Number) value).longValue();
        boolean neg = v < 0;
        long a = neg ? -v : v;

        int digits = digitCount(a);

        if (digits > width) {
            if (a >= 100) {
                if (digitCount(a / 1000) <= width) {
                    return formatScaled(v, 1000, "K", decimals, trimZeros, neg);
                } else if (a >= 100000) {
                    if (digitCount(a / 1000000) <= width) {
                        return formatScaled(v, 1000000, "M", decimals, trimZeros, neg);
                    } else if (a >= 100000000 && digitCount(a / 1000000000) <= width) {
                        return formatScaled(v, 1000000000, "B", decimals, trimZeros, neg);
                    }
                }
            }
        }

        if (neg) {
            return "-" + formatWithCommas(a);
        }
        return formatWithCommas(a);
    }

    private static int digitCount(long a) {
        if (a == 0) return 1;
        return (int) Math.floor(Math.log10(a)) + 1;
    }

    private static String formatScaled(long v, long div, String suffix, int decimals, boolean trimZeros, boolean neg) {
        long scaled = v / div;
        if (decimals > 0) {
            long frac = Math.abs(v % div);
            for (int i = 0; i < decimals; i++) {
                frac *= 10;
            }
            frac /= div;

            String result = String.format(Locale.ROOT, "%d", Math.abs(scaled));
            if (frac > 0 || !trimZeros) {
                String fracStr = String.format(Locale.ROOT, "%0" + decimals + "d", frac);
                if (trimZeros) {
                    fracStr = fracStr.replaceAll("0+$", "");
                }
                if (!fracStr.isEmpty()) {
                    result += "." + fracStr;
                }
            }
            if (neg) {
                result = "-" + result;
            }
            return result + suffix;
        } else {
            if (neg) {
                return "-" + formatWithCommas(Math.abs(scaled)) + suffix;
            }
            return formatWithCommas(scaled) + suffix;
        }
    }

    private static String formatWithCommas(Object number) {
        if (number instanceof Integer) {
            int n = (Integer) number;
            return String.format(Locale.ROOT, "%,d", n);
        } else if (number instanceof Long) {
            long n = (Long) number;
            return String.format(Locale.ROOT, "%,d", n);
        } else if (number instanceof Double) {
            double n = (Double) number;
            return String.format(Locale.ROOT, "%,f", n).replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return number.toString();
    }

}
