package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SubscriptionState(
    val isSubscribed: Boolean = true,
    val isTrialActive: Boolean = false,
    val trialDaysLeft: Int = 0,
    val subscriptionDaysLeft: Int = 365,
    val expiryDateFormatted: String = "আজীবন ফ্রি অ্যাক্সেস",
    val statusMessageBn: String = "⭐ টাইপিং মাস্টার সবার জন্য ১০০% ফ্রি ও আনলক করা",
    val activeTrxId: String? = null,
    val senderPhone: String? = null,
    val paymentMethod: String? = null
)

class SubscriptionManager private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _subscriptionState = MutableStateFlow(calculateCurrentState())
    val subscriptionState: StateFlow<SubscriptionState> = _subscriptionState.asStateFlow()

    init {
        refreshState()
    }

    fun refreshState() {
        _subscriptionState.value = calculateCurrentState()
    }

    fun canAccessApp(): Boolean {
        return true
    }

    private fun calculateCurrentState(): SubscriptionState {
        return SubscriptionState(
            isSubscribed = true,
            isTrialActive = false,
            trialDaysLeft = 0,
            subscriptionDaysLeft = 365,
            expiryDateFormatted = "আজীবন ফ্রি অ্যাক্সেস",
            statusMessageBn = "⭐ টাইপিং মাস্টার সবার জন্য ১০০% ফ্রি ও আনলক করা"
        )
    }

    companion object {
        const val PREFS_NAME = "typing_master_subscription_prefs"

        @Volatile
        private var instance: SubscriptionManager? = null

        fun getInstance(context: Context): SubscriptionManager {
            return instance ?: synchronized(this) {
                instance ?: SubscriptionManager(context).also { instance = it }
            }
        }
    }
}
