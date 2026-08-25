package com.thinking.orderapplication.ui.payment

import org.json.JSONObject

interface RazorpayCheckoutHost {
    fun launchRazorpay(options: JSONObject, onSuccess: (String, String, String) -> Unit, onFailure: (Int, String) -> Unit)
}
