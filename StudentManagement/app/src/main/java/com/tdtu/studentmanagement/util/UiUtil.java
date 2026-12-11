package com.tdtu.studentmanagement.util;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Build;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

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

    /** Coloured label for a role (admin / manager / employee). */
    public static void showRole(TextView view, String role) {
        view.setText(Roles.label(role));
        int color;
        if (Roles.ADMIN.equals(role)) {
            color = R.color.role_admin;
        } else if (Roles.MANAGER.equals(role)) {
            color = R.color.role_manager;
        } else {
            color = R.color.role_employee;
        }
        view.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), color)));
    }

    /** Coloured label for a status (Normal / Locked). */
    public static void showStatus(TextView view, String status) {
        view.setText(status);
        int color = UserStatus.LOCKED.equals(status) ? R.color.danger : R.color.success;
        view.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), color)));
    }
}
