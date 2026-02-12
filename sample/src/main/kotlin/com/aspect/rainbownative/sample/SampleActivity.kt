package com.aspect.rainbownative.sample

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.aspect.rainbownative.RainbowCallback
import com.aspect.rainbownative.RainbowConfig
import com.aspect.rainbownative.RainbowNative
import com.aspect.rainbownative.model.Account
import com.aspect.rainbownative.model.Chain
import com.google.android.material.button.MaterialButton

/**
 * Sample activity demonstrating RainbowNative SDK usage.
 * Replace "YOUR_PROJECT_ID" with your Reown project ID from https://cloud.reown.com
 */
class SampleActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvAddress: TextView
    private lateinit var tvLog: TextView
    private lateinit var btnConnect: MaterialButton
    private lateinit var btnDisconnect: MaterialButton
    private lateinit var btnSign: MaterialButton
    private lateinit var btnSendTx: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sample)

        tvStatus = findViewById(R.id.tvStatus)
        tvAddress = findViewById(R.id.tvAddress)
        tvLog = findViewById(R.id.tvLog)
        btnConnect = findViewById(R.id.btnConnect)
        btnDisconnect = findViewById(R.id.btnDisconnect)
        btnSign = findViewById(R.id.btnSign)
        btnSendTx = findViewById(R.id.btnSendTx)

        initSDK()
        setupButtons()
    }

    private fun initSDK() {
        log("Initializing RainbowNative...")

        val config = RainbowConfig(
            projectId = "d8adf2ef65af22cc1199b7fd10471275", // Replace with your Reown project ID
            appName = "RainbowNative Sample",
            appDescription = "Sample app for RainbowNative SDK",
            appUrl = "https://github.com/aspect/rainbownative",
            chains = listOf(Chain.ETHEREUM, Chain.BSC, Chain.POLYGON)
        )

        RainbowNative.init(this, config, object : RainbowCallback<Boolean> {
            override fun onSuccess(result: Boolean) {
                log("SDK initialized successfully")
                updateUI()
            }

            override fun onError(error: String) {
                log("SDK init error: $error")
            }
        })

        // Listen for account changes
        RainbowNative.onAccountChanged = { account ->
            runOnUiThread {
                log("Account changed: ${account?.shortAddress ?: "null"}")
                updateUI()
            }
        }

        RainbowNative.onDisconnected = {
            runOnUiThread {
                log("Wallet disconnected")
                updateUI()
            }
        }

        RainbowNative.onError = { error ->
            runOnUiThread {
                log("Error: $error")
            }
        }
    }

    private fun setupButtons() {
        btnConnect.setOnClickListener {
            log("Opening wallet selector...")
            RainbowNative.showWalletSelector(object : RainbowCallback<Account> {
                override fun onSuccess(result: Account) {
                    runOnUiThread {
                        log("Connected: ${result.shortAddress} (chain ${result.chainId})")
                        updateUI()
                    }
                }

                override fun onError(error: String) {
                    runOnUiThread {
                        log("Connect error: $error")
                        Toast.makeText(this@SampleActivity, error, Toast.LENGTH_SHORT).show()
                    }
                }
            })
        }

        btnDisconnect.setOnClickListener {
            log("Disconnecting...")
            RainbowNative.disconnect(object : RainbowCallback<Boolean> {
                override fun onSuccess(result: Boolean) {
                    runOnUiThread {
                        log("Disconnected")
                        updateUI()
                    }
                }

                override fun onError(error: String) {
                    runOnUiThread {
                        log("Disconnect error: $error")
                    }
                }
            })
        }

        btnSign.setOnClickListener {
            log("Requesting signature...")
            RainbowNative.signMessage("Hello from RainbowNative!", object : RainbowCallback<String> {
                override fun onSuccess(result: String) {
                    runOnUiThread {
                        log("Signature: ${result.take(20)}...")
                    }
                }

                override fun onError(error: String) {
                    runOnUiThread {
                        log("Sign error: $error")
                    }
                }
            })
        }

        btnSendTx.setOnClickListener {
            log("Sending test transaction...")
            // Send 0 ETH to self (test transaction)
            val account = RainbowNative.getAccount()
            if (account != null) {
                RainbowNative.sendTransaction(
                    to = account.address,
                    value = "0x0",
                    data = "0x",
                    callback = object : RainbowCallback<String> {
                        override fun onSuccess(result: String) {
                            runOnUiThread {
                                log("Tx hash: ${result.take(20)}...")
                            }
                        }

                        override fun onError(error: String) {
                            runOnUiThread {
                                log("Tx error: $error")
                            }
                        }
                    }
                )
            }
        }
    }

    private fun updateUI() {
        val account = RainbowNative.getAccount()
        val connected = account != null

        btnConnect.isEnabled = !connected
        btnDisconnect.isEnabled = connected
        btnSign.isEnabled = connected
        btnSendTx.isEnabled = connected

        if (connected) {
            tvStatus.text = "Connected to ${account!!.walletId}"
            tvStatus.setTextColor(0xFF00C853.toInt())
            tvAddress.text = account.address
            btnConnect.text = "Connected"
        } else {
            tvStatus.text = "Not connected"
            tvStatus.setTextColor(0xFF6C757D.toInt())
            tvAddress.text = ""
            btnConnect.text = "Connect Wallet"
        }
    }

    private fun log(message: String) {
        runOnUiThread {
            val current = tvLog.text.toString()
            val timestamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                .format(java.util.Date())
            tvLog.text = "$current[$timestamp] $message\n"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Don't destroy RainbowNative here - it's a singleton
        // Only call RainbowNative.destroy() when the app truly exits
    }
}
