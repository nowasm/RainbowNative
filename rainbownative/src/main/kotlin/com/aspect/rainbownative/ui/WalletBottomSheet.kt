package com.aspect.rainbownative.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aspect.rainbownative.R
import com.aspect.rainbownative.RainbowCallback
import com.aspect.rainbownative.RainbowNative
import com.aspect.rainbownative.core.DeepLinkDispatcher
import com.aspect.rainbownative.model.Account
import com.aspect.rainbownative.wallet.WalletDetector
import com.aspect.rainbownative.wallet.WalletInfo
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton

/**
 * Bottom sheet dialog for selecting and connecting to a wallet.
 * Displays available wallets with install status and handles the connection flow.
 */
class WalletBottomSheet : BottomSheetDialogFragment() {

    var connectCallback: RainbowCallback<Account>? = null

    private lateinit var rvWallets: RecyclerView
    private lateinit var layoutConnecting: LinearLayout
    private lateinit var tvConnecting: TextView
    private lateinit var tvConnectingHint: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnCancel: MaterialButton

    companion object {
        fun newInstance(): WalletBottomSheet {
            return WalletBottomSheet()
        }
    }

    override fun getTheme(): Int = R.style.RainbowBottomSheet

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.rainbow_bottom_sheet_wallet, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rvWallets = view.findViewById(R.id.rvWallets)
        layoutConnecting = view.findViewById(R.id.layoutConnecting)
        tvConnecting = view.findViewById(R.id.tvConnecting)
        tvConnectingHint = view.findViewById(R.id.tvConnectingHint)
        progressBar = view.findViewById(R.id.progressBar)
        btnCancel = view.findViewById(R.id.btnCancel)

        setupWalletList()

        btnCancel.setOnClickListener {
            showWalletList()
        }

        // Expand the sheet fully
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
    }

    private fun setupWalletList() {
        val context = requireContext()
        val walletsWithStatus = WalletDetector.getWalletsWithStatus(context)

        // Sort: installed wallets first
        val sorted = walletsWithStatus.sortedByDescending { it.second }

        val adapter = WalletListAdapter(sorted) { wallet, isInstalled ->
            if (isInstalled) {
                onWalletSelected(wallet)
            } else {
                DeepLinkDispatcher.openDownloadPage(context, wallet)
            }
        }

        rvWallets.layoutManager = LinearLayoutManager(context)
        rvWallets.adapter = adapter
    }

    private fun onWalletSelected(wallet: WalletInfo) {
        showConnectingState(wallet)

        val wrappedCallback = object : RainbowCallback<Account> {
            override fun onSuccess(result: Account) {
                activity?.runOnUiThread {
                    connectCallback?.onSuccess(result)
                    dismissAllowingStateLoss()
                }
            }

            override fun onError(error: String) {
                activity?.runOnUiThread {
                    connectCallback?.onError(error)
                    showWalletList()
                }
            }
        }

        RainbowNative.connect(wallet, wrappedCallback)
    }

    private fun showConnectingState(wallet: WalletInfo) {
        rvWallets.visibility = View.GONE
        layoutConnecting.visibility = View.VISIBLE
        tvConnecting.text = getString(R.string.rainbow_connecting_to, wallet.name)
        tvConnectingHint.text = getString(R.string.rainbow_open_wallet, wallet.name)
    }

    private fun showWalletList() {
        rvWallets.visibility = View.VISIBLE
        layoutConnecting.visibility = View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        connectCallback = null
    }
}
