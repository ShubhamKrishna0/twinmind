@file:Suppress("DEPRECATION")

package com.voicerecording.app.service

import android.content.Context
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.os.Build
import androidx.annotation.RequiresApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class PhoneState {
    IDLE,
    RINGING,
    OFF_HOOK
}

@Suppress("DEPRECATION")
@Singleton
class PhoneStateMonitor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    
    private val _phoneState = MutableStateFlow(PhoneState.IDLE)
    val phoneState: StateFlow<PhoneState> = _phoneState.asStateFlow()
    
    private var phoneStateListener: PhoneStateListener? = null
    private var telephonyCallback: TelephonyCallback? = null
    
    fun startMonitoring() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            startMonitoringModern()
        } else {
            startMonitoringLegacy()
        }
    }
    
    @RequiresApi(Build.VERSION_CODES.S)
    private fun startMonitoringModern() {
        telephonyCallback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) {
                handleCallStateChange(state)
            }
        }
        telephonyManager.registerTelephonyCallback(
            context.mainExecutor,
            telephonyCallback!!
        )
    }
    
    @Suppress("DEPRECATION")
    private fun startMonitoringLegacy() {
        phoneStateListener = object : PhoneStateListener() {
            @Deprecated("Legacy callback for API < 31")
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                handleCallStateChange(state)
            }
        }
        telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_CALL_STATE)
    }
    
    private fun handleCallStateChange(state: Int) {
        _phoneState.value = when (state) {
            TelephonyManager.CALL_STATE_IDLE -> PhoneState.IDLE
            TelephonyManager.CALL_STATE_RINGING -> PhoneState.RINGING
            TelephonyManager.CALL_STATE_OFFHOOK -> PhoneState.OFF_HOOK
            else -> PhoneState.IDLE
        }
    }
    
    fun stopMonitoring() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            telephonyCallback?.let {
                telephonyManager.unregisterTelephonyCallback(it)
            }
        } else {
            @Suppress("DEPRECATION")
            phoneStateListener?.let {
                telephonyManager.listen(it, PhoneStateListener.LISTEN_NONE)
            }
        }
    }
}
