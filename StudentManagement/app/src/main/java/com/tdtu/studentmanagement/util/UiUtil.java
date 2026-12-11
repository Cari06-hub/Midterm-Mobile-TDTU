package com.tdtu.studentmanagement.util;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.Roles;
import com.tdtu.studentmanagement.data.UserStatus;

import java.util.Locale;

/** Small helpers used by many screens. */
public final class UiUtil {

    private UiUtil() {
    }

    /** Shows a short toast. Does nothing when the screen is already closed (context is null). */
    public static void toast(Context context, String message) {
        if (context == null) return;
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    public static void visible(View view, boolean show) {
        view.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    /** Text of an input field, never null. */
    public static String text(TextView view) {
        CharSequence s = view.getText();
        return s == null ? "" : s.toString();
    }

    public static String deviceName() {
        return Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + ")";
    }

    public static String formatGpa(double gpa) {
        return String.format(Locale.US, "%.2f", gpa);
    }

    public static int color(Context context, @ColorRes int res) {
        return ContextCompat.getColor(context, res);
    }

    public static ColorStateList tint(Context context, @ColorRes int res) {
        return ColorStateList.valueOf(color(context, res));
    }

    /** Menu / dialog text in rose, for destructive actions ("Delete student", "Log out"). */
    public static CharSequence danger(Context context, String text) {
        SpannableString s = new SpannableString(text);
        s.setSpan(new ForegroundColorSpan(color(context, R.color.rose)), 0, s.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /** Shows a dialog whose confirm button is rose, for destructive actions ("Delete", "Log out"). */
    public static AlertDialog showDanger(MaterialAlertDialogBuilder builder) {
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(color(dialog.getContext(), R.color.rose));
        return dialog;
    }

    /** Soft badge for a role: Admin green, Manager mustard, Employee grey. */
    public static void showRole(TextView view, String role) {
        view.setText(Roles.label(role));
        int bg;
        int fg;
        if (Roles.ADMIN.equals(role)) {
            bg = R.color.brand_soft;
            fg = R.color.brand_deep;
        } else if (Roles.MANAGER.equals(role)) {
            bg = R.color.mustard_soft;
            fg = R.color.mustard_ink;
        } else {
            bg = R.color.border_divider;
            fg = R.color.text_secondary;
        }
        view.setBackgroundTintList(tint(view.getContext(), bg));
        view.setTextColor(color(view.getContext(), fg));
    }

    /** Soft badge for a status: Normal green, Locked rose. */
    public static void showStatus(TextView view, String status) {
        boolean locked = UserStatus.LOCKED.equals(status);
        view.setText(status);
        view.setBackgroundTintList(tint(view.getContext(), locked ? R.color.rose_soft : R.color.success_soft));
        view.setTextColor(color(view.getContext(), locked ? R.color.rose : R.color.success));
    }

    /**
     * Rows inside one white group: the first row gets the rounded top, the last one the rounded
     * bottom, and every row except the last shows its inset divider.
     */
    public static void groupShape(View row, View divider, boolean first, boolean last) {
        int bg;
        if (first && last) {
            bg = R.drawable.bg_group_single;
        } else if (first) {
            bg = R.drawable.bg_group_top;
        } else if (last) {
            bg = R.drawable.bg_group_bottom;
        } else {
            bg = R.drawable.bg_group_middle;
        }
        row.setBackgroundResource(bg);
        if (divider != null) visible(divider, !last);
    }
}
