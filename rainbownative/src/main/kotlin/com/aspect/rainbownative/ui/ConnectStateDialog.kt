package com.aspect.rainbownative.ui

import android.app.AlertDialog
import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.aspect.rainbownative.R

/**
 * Simple dialog to show connection state (connecting/error).
 * Used as an alternative when BottomSheet is not available
 * (e.g., when activity is not a FragmentActivity).
 */
class ConnectStateDialog(private val context: Context) {

    private var dialog: AlertDialog? = null

    fun showConnecting(walletName: String) {
        dismiss()

        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 48, 64, 48)
        }

        val progressBar = ProgressBar(context).apply {
            isIndeterminate = true
        }
        layout.addView(progressBar)

        val textView = TextView(context).apply {
            text = context.getString(R.string.rainbow_connecting_to, walletName)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        layout.addView(textView)

        val hint = TextView(context).apply {
            text = context.getString(R.string.rainbow_open_wallet, walletName)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 0)
            alpha = 0.7f
        }
        layout.addView(hint)

        dialog = AlertDialog.Builder(context)
            .setView(layout)
            .setCancelable(true)
            .setNegativeButton(R.string.rainbow_cancel) { d, _ -> d.dismiss() }
            .create()

        dialog?.show()
    }

    fun showError(message: String) {
        dismiss()

        dialog = AlertDialog.Builder(context)
            .setTitle(R.string.rainbow_error_title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok) { d, _ -> d.dismiss() }
            .create()

        dialog?.show()
    }

    fun dismiss() {
        dialog?.dismiss()
        dialog = null
    }
}
