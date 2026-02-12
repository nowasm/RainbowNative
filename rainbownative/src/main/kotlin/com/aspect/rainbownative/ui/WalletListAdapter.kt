package com.aspect.rainbownative.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.aspect.rainbownative.R
import com.aspect.rainbownative.wallet.WalletInfo

/**
 * RecyclerView adapter for the wallet list in the bottom sheet.
 */
class WalletListAdapter(
    private val wallets: List<Pair<WalletInfo, Boolean>>,
    private val onWalletClick: (WalletInfo, Boolean) -> Unit
) : RecyclerView.Adapter<WalletListAdapter.WalletViewHolder>() {

    class WalletViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivWalletIcon)
        val tvName: TextView = view.findViewById(R.id.tvWalletName)
        val tvStatus: TextView = view.findViewById(R.id.tvWalletStatus)
        val tvAction: TextView = view.findViewById(R.id.tvAction)
        val ivArrow: ImageView = view.findViewById(R.id.ivArrow)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WalletViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.rainbow_item_wallet, parent, false)
        return WalletViewHolder(view)
    }

    override fun onBindViewHolder(holder: WalletViewHolder, position: Int) {
        val (wallet, isInstalled) = wallets[position]

        holder.ivIcon.setImageResource(wallet.iconRes)
        holder.tvName.text = wallet.name

        if (isInstalled) {
            holder.tvStatus.visibility = View.GONE
            holder.tvAction.visibility = View.GONE
            holder.ivArrow.visibility = View.VISIBLE
            holder.itemView.alpha = 1.0f
        } else {
            holder.tvStatus.visibility = View.VISIBLE
            holder.tvStatus.text = holder.itemView.context.getString(R.string.rainbow_not_installed)
            holder.tvAction.visibility = View.VISIBLE
            holder.tvAction.text = holder.itemView.context.getString(R.string.rainbow_install)
            holder.ivArrow.visibility = View.GONE
            holder.itemView.alpha = 0.7f
        }

        holder.itemView.setOnClickListener {
            onWalletClick(wallet, isInstalled)
        }
    }

    override fun getItemCount(): Int = wallets.size
}
