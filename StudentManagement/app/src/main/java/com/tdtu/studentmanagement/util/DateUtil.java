package com.tdtu.studentmanagement.util;

import android.app.DatePickerDialog;
import android.content.Context;

import com.google.firebase.Timestamp;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.function.Consumer;

/** Dates are stored as ISO "yyyy-MM-dd" and shown as "dd/MM/yyyy". */
public final class DateUtil {

    private static final String ISO = "yyyy-MM-dd";
    private static final String DISPLAY = "dd/MM/yyyy";
    private static final String[] IMPORT_PATTERNS =
            {ISO, "dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd", "MM/dd/yyyy"};

    private DateUtil() {
    }

    private static SimpleDateFormat fmt(String pattern) {
        SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.US);
        format.setLenient(false);
        return format;
    }

    public static String todayIso() {
        return fmt(ISO).format(new Date());
    }

    public static String isoToDisplay(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "";
        try {
            Date date = fmt(ISO).parse(iso);
            return date == null ? iso : fmt(DISPLAY).format(date);
        } catch (ParseException e) {
            return iso;
        }
    }

    /** Whole years between an ISO date and today, or -1 when the date is empty or invalid. */
    public static int age(String iso) {
        if (iso == null || iso.trim().isEmpty()) return -1;
        try {
            Date date = fmt(ISO).parse(iso);
            if (date == null) return -1;
            Calendar birth = Calendar.getInstance();
            birth.setTime(date);
            Calendar today = Calendar.getInstance();
            int years = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR);
            if (today.get(Calendar.DAY_OF_YEAR) < birth.get(Calendar.DAY_OF_YEAR)) years--;
            return Math.max(years, -1);
        } catch (ParseException e) {
            return -1;
        }
    }

    /** "2023-06-10" -> {"JUN", "2023"} for the certificate date block; null when empty. */
    public static String[] monthYear(String iso) {
        if (iso == null || iso.trim().isEmpty()) return null;
        try {
            Date date = fmt(ISO).parse(iso);
            if (date == null) return null;
            return new String[]{
                    new SimpleDateFormat("MMM", Locale.US).format(date).toUpperCase(Locale.US),
                    new SimpleDateFormat("yyyy", Locale.US).format(date)};
        } catch (ParseException e) {
            return null;
        }
    }

    /** Day header of the login history: "Today", "Yesterday", or the weekday name. */
    public static String dayLabel(Date date) {
        Calendar day = Calendar.getInstance();
        day.setTime(date);
        Calendar today = Calendar.getInstance();
        if (sameDay(day, today)) return "Today";
        today.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(day, today)) return "Yesterday";
        return new SimpleDateFormat("EEEE", Locale.US).format(date);
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    public static String formatDate(Date date) {
        return fmt(DISPLAY).format(date);
    }

    public static String formatTime(Date date) {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(date);
    }

    public static String formatTimestamp(Timestamp ts) {
        if (ts == null) return "—";
        return new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(ts.toDate());
    }

    /**
     * Parses a date coming from an imported file. Accepts yyyy-MM-dd, dd/MM/yyyy, dd-MM-yyyy,
     * MM/dd/yyyy and Excel serial numbers (e.g. 38000). Returns "" for an empty cell, null if invalid.
     */
    public static String parseFlexible(String raw) {
        String s = raw.trim();
        if (s.isEmpty()) return "";

        Double serial = null;
        try {
            serial = Double.parseDouble(s);
        } catch (NumberFormatException ignored) {
        }
        if (serial != null) {
            if (serial >= 1000.0 && serial <= 100000.0) {
                long millis = (long) ((serial - 25569) * 86_400_000L);
                SimpleDateFormat utc = new SimpleDateFormat(ISO, Locale.US);
                utc.setTimeZone(TimeZone.getTimeZone("UTC"));
                return utc.format(new Date(millis));
            }
            return null;
        }

        for (String pattern : IMPORT_PATTERNS) {
            try {
                Date date = fmt(pattern).parse(s);
                if (date != null) return fmt(ISO).format(date);
            } catch (ParseException ignored) {
            }
        }
        return null;
    }

    /** Shows a date picker and returns the picked date as ISO. */
    public static void pickDate(Context context, String currentIso, Consumer<String> onPicked) {
        Calendar cal = Calendar.getInstance();
        if (currentIso != null && !currentIso.trim().isEmpty()) {
            try {
                Date date = fmt(ISO).parse(currentIso);
                if (date != null) cal.setTime(date);
            } catch (ParseException ignored) {
            }
        }
        new DatePickerDialog(
                context,
                (view, year, month, day) ->
                        onPicked.accept(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)),
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        ).show();
    }
}
