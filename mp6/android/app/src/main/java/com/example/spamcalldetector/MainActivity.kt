package com.example.spamcalldetector

import android.app.role.RoleManager
import android.content.res.ColorStateList
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.os.SystemClock
import android.util.Log
import android.view.HapticFeedbackConstants
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.spamcalldetector.assistant.AssistantScreeningActivity
import com.example.spamcalldetector.assistant.AssistantScreeningViewModel
import com.example.spamcalldetector.data.CallMetadataStore
import com.example.spamcalldetector.databinding.ActivityMainBinding
import com.example.spamcalldetector.network.NetworkModule
import com.example.spamcalldetector.network.PredictRequest
import com.example.spamcalldetector.screening.ContactLookup
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var metadataStore: CallMetadataStore
    private var isManualPredictionLoading = false

    private val contactsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            renderState()
        }

    private val roleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            renderState()
        }

    private val audioPickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { analyzeAudio(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        metadataStore = CallMetadataStore(this)

        binding.enableScreeningButton.setDebouncedClickListener("enable_screening", haptic = true) {
            requestScreeningRole()
        }
        binding.openSettingsButton.setDebouncedClickListener("open_settings") {
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }
        binding.reportSpamButton.setDebouncedClickListener("report_spam", haptic = true) {
            val number = metadataStore.getLastScreenedNumber()
            if (number != null) {
                metadataStore.incrementReportCount(number)
                renderState()
            }
        }
        binding.allowNumberButton.setDebouncedClickListener("mark_safe", haptic = true) {
            val number = metadataStore.getLastScreenedNumber()
            if (number != null) {
                metadataStore.clearReportCount(number)
                renderState()
            }
        }
        binding.openAssistantScreeningButton.setDebouncedClickListener("open_assistant_screening") {
            openAssistantScreening()
        }
        binding.testPredictionButton.setDebouncedClickListener("test_prediction", haptic = true) {
            runManualPrediction()
        }
        binding.debugToolsToggleButton.setDebouncedClickListener("toggle_debug_tools") {
            toggleDebugTools()
        }
        binding.manualNumberInput.doAfterTextChanged {
            updateManualPredictionButtonState()
        }
        binding.analyzeAudioButton.setOnClickListener {
            audioPickerLauncher.launch("audio/*")
        }

        ensureContactsPermission()
        renderState()
    }

    override fun onResume() {
        super.onResume()
        renderState()
    }

    private fun ensureContactsPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.READ_CONTACTS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            contactsPermissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
        }
    }

    private fun requestScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (!roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                return
            }
            if (!roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
            }
        } else {
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }
    }

    private fun renderState() {
        val latestResult = metadataStore.getLastResult()
        val lastScreenedNumber = metadataStore.getLastScreenedNumber()
        val lastNumber = lastScreenedNumber ?: getString(R.string.no_call_screened)
        val reportCount = metadataStore.getReportCount(lastScreenedNumber)
        val assistantReview = lastScreenedNumber?.let { metadataStore.getAssistantReview(it) }
        val protectionEnabled = isCallScreeningRoleHeld()
        val isSpam = latestResult?.startsWith("SPAM") == true
        val statusColor = if (protectionEnabled) "#15803D" else "#6B7280"
        val protectionTint = ColorStateList.valueOf(Color.parseColor(statusColor))

        binding.latestNumberValue.text = lastNumber
        if (!isManualPredictionLoading) {
            binding.latestPredictionValue.text = latestResult ?: getString(R.string.waiting_for_live_screening)
        }
        binding.assistantReviewValue.text =
            assistantReview?.let {
                "${it.verdict.uppercase()} ${(it.confidence * 100).toInt()}% - ${
                    it.actionTaken ?: getString(R.string.no_action_saved)
                }"
            } ?: getString(R.string.no_assistant_review)
        binding.reportCountValue.text = reportCount.toString()
        binding.roleStatusValue.text =
            if (protectionEnabled) getString(R.string.protection_on) else getString(R.string.protection_off)
        binding.protectionCaption.text =
            if (protectionEnabled) {
                getString(R.string.protection_caption_on)
            } else {
                getString(R.string.protection_caption_off)
            }
        binding.protectionIcon.backgroundTintList = protectionTint
        binding.protectionIcon.imageTintList = ColorStateList.valueOf(Color.WHITE)
        binding.enableScreeningButton.visibility = if (protectionEnabled) View.GONE else View.VISIBLE
        binding.recentStatusBadge.text =
            when {
                latestResult == null -> getString(R.string.no_result_yet)
                isSpam -> getString(R.string.spam_status)
                else -> getString(R.string.safe_status)
            }
        binding.recentStatusBadge.backgroundTintList = ColorStateList.valueOf(
            Color.parseColor(
                when {
                    latestResult == null -> "#CBD5E1"
                    isSpam -> "#FCA5A5"
                    else -> "#86EFAC"
                },
            ),
        )
        binding.reportSpamButton.isEnabled = latestResult != null
        binding.allowNumberButton.isEnabled = latestResult != null
        binding.debugToolsToggleButton.text =
            if (binding.debugToolsContent.visibility == View.VISIBLE) getString(R.string.hide_testing_tools)
            else getString(R.string.show_testing_tools)
        updateManualPredictionButtonState()
    }

    private fun openAssistantScreening() {
        val intent = Intent(this, AssistantScreeningActivity::class.java)
        metadataStore.getLastScreenedNumber()?.let { lastNumber ->
            intent.putExtra(AssistantScreeningViewModel.EXTRA_PHONE_NUMBER, lastNumber)
        }
        startActivity(intent)
    }

    private fun runManualPrediction() {
        val phoneNumber = binding.manualNumberInput.text?.toString()?.trim().orEmpty()
        if (phoneNumber.isBlank()) {
            Toast.makeText(this, getString(R.string.enter_phone_first), Toast.LENGTH_SHORT).show()
            return
        }

        val recentCallCount = metadataStore.getRecentCallCount(phoneNumber) + 1
        val userReportCount = metadataStore.getReportCount(phoneNumber)
        val inContacts = ContactLookup.isInContacts(this, phoneNumber)
        val lastSeenDays = metadataStore.getLastSeenDays(phoneNumber)

        setManualPredictionLoading(true)
        binding.latestPredictionValue.text = getString(R.string.checking_backend)

        lifecycleScope.launch {
            runCatching {
                NetworkModule.api.predict(
                    PredictRequest(
                        phone_number = phoneNumber,
                        recent_call_count = recentCallCount,
                        user_report_count = userReportCount,
                        in_contacts = inContacts,
                        last_seen_days = lastSeenDays,
                    ),
                )
            }.onSuccess { response ->
                metadataStore.incrementRecentCallCount(phoneNumber)
                metadataStore.setLastSeenNow(phoneNumber)
                val summary =
                    "${response.label.uppercase()} ${(response.confidence * 100).toInt()}% (${response.model_name})"
                metadataStore.saveLastResult(phoneNumber, summary)
                setManualPredictionLoading(false)
                renderState()
            }.onFailure { error ->
                setManualPredictionLoading(false)
                binding.latestPredictionValue.text = getString(
                    R.string.backend_error,
                    error.message ?: getString(R.string.unknown_error),
                )
            }
        }
    }

    private fun toggleDebugTools() {
        binding.debugToolsContent.visibility =
            if (binding.debugToolsContent.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        renderState()
    }

    private fun analyzeAudio(uri: Uri) {
        val file = copyUriToTempFile(uri) ?: return
        val requestFile = file.asRequestBody("audio/*".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

        binding.latestPredictionValue.text = "Analyzing audio features..."

        lifecycleScope.launch {
            runCatching {
                NetworkModule.api.predictAudio(body)
            }.onSuccess { response ->
                val phoneNumber = metadataStore.getLastScreenedNumber() ?: "Unknown"
                val summary =
                    "AUDIO: ${response.label.uppercase()} ${(response.confidence * 100).toInt()}% (${response.model_name})"
                metadataStore.saveLastResult(phoneNumber, summary)
                renderState()
                file.delete()
            }.onFailure { error ->
                binding.latestPredictionValue.text = "Audio error: ${error.message ?: "Unknown error"}"
                file.delete()
            }
        }
    }

    private fun copyUriToTempFile(uri: Uri): File? {
        return try {
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val tempFile = File(cacheDir, "temp_audio_${System.currentTimeMillis()}.wav")
            val outputStream = FileOutputStream(tempFile)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()
            tempFile
        } catch (e: Exception) {
            null
        }
    }

    private fun isCallScreeningRoleHeld(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return false
        }
        val roleManager = getSystemService(Context.ROLE_SERVICE) as RoleManager
        return roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    private fun setManualPredictionLoading(isLoading: Boolean) {
        isManualPredictionLoading = isLoading
        binding.testPredictionButton.text = if (isLoading) "" else getString(R.string.test_prediction)
        binding.testPredictionButton.icon =
            if (isLoading) null else ContextCompat.getDrawable(this, R.drawable.ic_send)
        binding.testPredictionProgress.visibility = if (isLoading) View.VISIBLE else View.GONE
        updateManualPredictionButtonState()
    }

    private fun updateManualPredictionButtonState() {
        val hasPhoneNumber = !binding.manualNumberInput.text?.toString()?.trim().isNullOrBlank()
        binding.testPredictionButton.isEnabled = hasPhoneNumber && !isManualPredictionLoading
    }

    private fun View.setDebouncedClickListener(
        analyticsName: String,
        haptic: Boolean = false,
        debounceMillis: Long = 700L,
        onClick: (View) -> Unit,
    ) {
        var lastClickAt = 0L
        setOnClickListener { clickedView ->
            val now = SystemClock.elapsedRealtime()
            if (now - lastClickAt < debounceMillis) {
                return@setOnClickListener
            }
            lastClickAt = now
            if (haptic) {
                clickedView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
            trackButtonClick(analyticsName)
            onClick(clickedView)
        }
    }

    private fun trackButtonClick(name: String) {
        Log.d("ButtonAnalytics", "button_click=$name")
    }
}
