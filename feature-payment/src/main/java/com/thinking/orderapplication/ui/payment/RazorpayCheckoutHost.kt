package com.thinking.orderapplication.ui.payment

import org.json.JSONObject
import com.thinking.orderapplication.domain.auth.SessionGeneration

interface RazorpayCheckoutHost {
    fun launchRazorpay(options: JSONObject, generation: SessionGeneration, onSuccess: (String, String, String) -> Unit, onFailure: (Int, String) -> Unit)
}
