package com.tdtu.studentmanagement.ui.students;

import android.app.Activity;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tdtu.studentmanagement.data.Certificate;
import com.tdtu.studentmanagement.databinding.DialogCertificateBinding;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.function.Consumer;

/** Dialog used to add a new certificate (existing = null) or edit an existing one. */
public final class CertificateDialog {

    private CertificateDialog() {
    }

    public static void show(Activity activity, Certificate existing, Consumer<Certificate> onSave) {
        DialogCertificateBinding d = DialogCertificateBinding.inflate(activity.getLayoutInflater());
        // Dates picked in the dialog, as ISO text. Arrays so the click listeners can change them.
        String[] issueIso = {existing == null ? "" : existing.getIssueDate()};
        String[] expiryIso = {existing == null ? "" : existing.getExpiryDate()};

        if (existing != null) {
            d.edtName.setText(existing.getName());
            d.edtIssuer.setText(existing.getIssuer());
            d.edtResult.setText(existing.getResult());
        }
        d.edtIssueDate.setText(DateUtil.isoToDisplay(issueIso[0]));
        d.edtExpiryDate.setText(DateUtil.isoToDisplay(expiryIso[0]));

        d.tilIssueDate.setEndIconOnClickListener(v -> d.edtIssueDate.performClick());
        d.tilExpiryDate.setEndIconOnClickListener(v -> d.edtExpiryDate.performClick());
        d.edtIssueDate.setOnClickListener(v -> DateUtil.pickDate(activity, issueIso[0], iso -> {
            issueIso[0] = iso;
            d.edtIssueDate.setText(DateUtil.isoToDisplay(iso));
        }));
        d.edtExpiryDate.setOnClickListener(v -> {
            String start = expiryIso[0].isEmpty() ? issueIso[0] : expiryIso[0];
            DateUtil.pickDate(activity, start, iso -> {
                expiryIso[0] = iso;
                d.edtExpiryDate.setText(DateUtil.isoToDisplay(iso));
                d.tilExpiryDate.setError(null);
            });
        });
        // Long press clears an optional date.
        d.edtExpiryDate.setOnLongClickListener(v -> {
            expiryIso[0] = "";
            d.edtExpiryDate.setText("");
            return true;
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(existing == null ? "Add certificate" : "Edit certificate")
                .setView(d.getRoot())
                .setPositiveButton("Save", null) // set below so the dialog stays open on errors
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            d.tilName.setError(null);
            d.tilExpiryDate.setError(null);
            String name = UiUtil.text(d.edtName).trim();
            if (name.isEmpty()) {
                d.tilName.setError("Certificate name is required");
                return;
            }
            if (!issueIso[0].isEmpty() && !expiryIso[0].isEmpty() && expiryIso[0].compareTo(issueIso[0]) < 0) {
                d.tilExpiryDate.setError("Expiry date must be after the issue date");
                return;
            }
            onSave.accept(new Certificate(
                    existing == null ? "" : existing.getId(),
                    name,
                    UiUtil.text(d.edtIssuer).trim(),
                    issueIso[0],
                    expiryIso[0],
                    UiUtil.text(d.edtResult).trim()
            ));
            dialog.dismiss();
        }));
        dialog.show();
    }
}
