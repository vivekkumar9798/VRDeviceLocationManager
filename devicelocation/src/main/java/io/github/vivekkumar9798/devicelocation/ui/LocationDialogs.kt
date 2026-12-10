package io.github.vivekkumar9798.devicelocation.ui

import android.app.Activity
import android.app.AlertDialog
import androidx.annotation.StringRes
import io.github.vivekkumar9798.devicelocation.R
import io.github.vivekkumar9798.devicelocation.config.DialogText

internal object LocationDialogs {

    fun showRationale(activity: Activity, text: DialogText, onContinue: () -> Unit, onCancel: () -> Unit) {
        show(
            activity,
            text,
            R.string.vrdl_rationale_title,
            R.string.vrdl_rationale_message,
            R.string.vrdl_rationale_positive,
            R.string.vrdl_rationale_negative,
            onContinue,
            onCancel,
        )
    }

    fun showOpenSettings(activity: Activity, text: DialogText, onOpenSettings: () -> Unit) {
        show(
            activity,
            text,
            R.string.vrdl_settings_title,
            R.string.vrdl_settings_message,
            R.string.vrdl_settings_positive,
            R.string.vrdl_settings_negative,
            onOpenSettings,
            {},
        )
    }

    fun showEnableLocation(activity: Activity, onOpenSettings: () -> Unit) {
        show(
            activity,
            DialogText(),
            R.string.vrdl_enable_location_title,
            R.string.vrdl_enable_location_message,
            R.string.vrdl_enable_location_positive,
            R.string.vrdl_settings_negative,
            onOpenSettings,
            {},
        )
    }

    private fun show(
        activity: Activity,
        text: DialogText,
        @StringRes title: Int,
        @StringRes message: Int,
        @StringRes positive: Int,
        @StringRes negative: Int,
        onPositive: () -> Unit,
        onNegative: () -> Unit,
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onNegative()
            return
        }
        var handled = false
        AlertDialog.Builder(activity)
            .setTitle(text.title ?: activity.getString(title))
            .setMessage(text.message ?: activity.getString(message))
            .setPositiveButton(text.positiveButton ?: activity.getString(positive)) { _, _ ->
                handled = true
                onPositive()
            }
            .setNegativeButton(text.negativeButton ?: activity.getString(negative)) { _, _ ->
                handled = true
                onNegative()
            }
            .setOnDismissListener { if (!handled) onNegative() }
            .show()
    }
}
