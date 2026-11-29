package com.sufyan.otpassist

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var otpInput: EditText
    private lateinit var serviceStatusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        otpInput = findViewById(R.id.otpInput)
        serviceStatusText = findViewById(R.id.serviceStatusText)
        val enableServiceButton = findViewById<Button>(R.id.enableServiceButton)
        val readyButton = findViewById<Button>(R.id.readyButton)

        enableServiceButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        readyButton.setOnClickListener {
            val otp = otpInput.text.toString().trim()
            if (otp.isEmpty()) {
                Toast.makeText(this, "Type the OTP first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!isAccessibilityServiceEnabled()) {
                Toast.makeText(this, "Enable the Accessibility Service first (step 1)", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            OtpAccessibilityService.pendingOtp = otp
            Toast.makeText(this, "Ready. Switch to your banking app now.", Toast.LENGTH_SHORT).show()
            moveTaskToBack(true)
        }
    }

    override fun onResume() {
        super.onResume()
        serviceStatusText.text = if (isAccessibilityServiceEnabled()) {
            "Accessibility Service: ENABLED"
        } else {
            "Accessibility Service: NOT enabled — tap step 1"
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponent = ComponentName(this, OtpAccessibilityService::class.java)
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(
            android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        for (info in enabledServices) {
            val enabledComponent = ComponentName.unflattenFromString(info.id)
            if (enabledComponent != null && enabledComponent == expectedComponent) {
                return true
            }
        }
        // Fallback check via the settings string, in case the manager list is empty on this OEM.
        val enabledServicesSetting = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServicesSetting)
        while (colonSplitter.hasNext()) {
            val componentName = ComponentName.unflattenFromString(colonSplitter.next())
            if (componentName != null && componentName == expectedComponent) {
                return true
            }
        }
        return false
    }
}
