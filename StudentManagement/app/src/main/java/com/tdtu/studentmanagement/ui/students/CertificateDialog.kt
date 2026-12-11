package com.tdtu.studentmanagement.ui.students

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tdtu.studentmanagement.data.Certificate
import com.tdtu.studentmanagement.databinding.DialogCertificateBinding
import com.tdtu.studentmanagement.util.DateUtil

/** Dialog used to add a new certificate or edit an existing one. */
object CertificateDialog {

    fun show(activity: Activity, existing: Certificate?, onSave: (Certificate) -> Unit) {
        val d = DialogCertificateBinding.inflate(activity.layoutInflater)
        var issueIso = existing?.issueDate.orEmpty()
        var expiryIso = existing?.expiryDate.orEmpty()

        existing?.let {
            d.edtName.setText(it.name)
            d.edtIssuer.setText(it.issuer)
            d.edtResult.setText(it.result)
        }
        d.edtIssueDate.setText(DateUtil.isoToDisplay(issueIso))
        d.edtExpiryDate.setText(DateUtil.isoToDisplay(expiryIso))

        d.edtIssueDate.setOnClickListener {
            DateUtil.pickDate(activity, issueIso) { iso ->
                issueIso = iso
                d.edtIssueDate.setText(DateUtil.isoToDisplay(iso))
            }
        }
        d.edtExpiryDate.setOnClickListener {
            DateUtil.pickDate(activity, expiryIso.ifEmpty { issueIso }) { iso ->
                expiryIso = iso
                d.edtExpiryDate.setText(DateUtil.isoToDisplay(iso))
                d.tilExpiryDate.error = null
            }
        }
        // Long press clears an optional date.
        d.edtExpiryDate.setOnLongClickListener {
            expiryIso = ""
            d.edtExpiryDate.setText("")
            true
        }

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(if (existing == null) "Add certificate" else "Edit certificate")
            .setView(d.root)
            .setPositiveButton("Save", null) // set below so the dialog stays open on errors
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                d.tilName.error = null
                d.tilExpiryDate.error = null
                val name = d.edtName.text.toString().trim()
                if (name.isEmpty()) {
                    d.tilName.error = "Certificate name is required"
                    return@setOnClickListener
                }
                if (issueIso.isNotEmpty() && expiryIso.isNotEmpty() && expiryIso < issueIso) {
                    d.tilExpiryDate.error = "Expiry date must be after the issue date"
                    return@setOnClickListener
                }
                onSave(
                    Certificate(
                        id = existing?.id.orEmpty(),
                        name = name,
                        issuer = d.edtIssuer.text.toString().trim(),
                        issueDate = issueIso,
                        expiryDate = expiryIso,
                        result = d.edtResult.text.toString().trim()
                    )
                )
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}