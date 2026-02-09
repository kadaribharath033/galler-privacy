package com.example.privacygallary

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.privacygallary.data.AppDatabase
import com.example.privacygallary.data.CalendarEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val storageManager = MediaStorageManager(application)
    private val database = AppDatabase.getDatabase(application)
    private val calendarDao = database.calendarDao()
    
    // SharedPreferences for Password Persistence
    private val prefs = application.getSharedPreferences("secure_prefs", Context.MODE_PRIVATE)
    private val PASSWORD_KEY = "app_password"
    private val FAKE_PASSWORD_KEY = "fake_password"
    
    // Security State
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()
    
    private val _isDecoyMode = MutableStateFlow(false)
    val isDecoyMode: StateFlow<Boolean> = _isDecoyMode.asStateFlow()
    
    // Media & Events
    private val _mediaFiles = MutableStateFlow<List<File>>(emptyList())
    val mediaFiles: StateFlow<List<File>> = _mediaFiles.asStateFlow()
    
    val events = calendarDao.getAllEvents()
    
    private var failedAttempts = 0
    private var cameraHelper: com.example.privacygallary.util.CameraHelper? = null

    // Initialize CameraHelper need Activity Context/Lifecycle owner, so simpler to trigger callback?
    // Or just pass a callback to View.
    // Let's us a LiveData event or Flow for "Intruder" to trigger camera in UI.
    private val _triggerIntruderAlert = MutableStateFlow(false)
    val triggerIntruderAlert: StateFlow<Boolean> = _triggerIntruderAlert.asStateFlow()
    
    fun resetIntruderAlert() { _triggerIntruderAlert.value = false }

    fun checkEventTitleForUnlock(title: String): Boolean {
        val savedPassword = prefs.getString(PASSWORD_KEY, "2024") ?: "2024"
        val fakePassword = prefs.getString(FAKE_PASSWORD_KEY, "1111") ?: "1111"
        
        if (title == savedPassword) {
            _isUnlocked.value = true
            _isDecoyMode.value = false
            failedAttempts = 0
            return true
        } else if (title == fakePassword) {
            _isUnlocked.value = true
            _isDecoyMode.value = true
            failedAttempts = 0
            return true
        } else {
            failedAttempts++
            if (failedAttempts >= 3) {
                _triggerIntruderAlert.value = true
                failedAttempts = 0 // Reset or keep counting? Reset to trigger every 3.
            }
            return false
        }
    }
    
    // Change Password
    fun changePassword(newPassword: String) {
        prefs.edit().putString(PASSWORD_KEY, newPassword).apply()
    }
    
    fun verifyPassword(input: String): Boolean {
        val savedPassword = prefs.getString(PASSWORD_KEY, "2024") ?: "2024"
        return input == savedPassword
    }
    
    // Security Questions
    fun setSecurityQuestion(question: String, answer: String) {
        prefs.edit()
            .putString("sec_question", question)
            .putString("sec_answer", answer)
            .apply()
    }
    
    fun getSecurityQuestion(): String? {
        return prefs.getString("sec_question", null)
    }
    
    fun verifySecurityAnswer(answer: String): Boolean {
        val saved = prefs.getString("sec_answer", "")
        return saved.equals(answer, ignoreCase = true)
    }
    
    fun getPassword(): String {
        return prefs.getString(PASSWORD_KEY, "2024") ?: "2024"
    }
    
    fun lock() {
        _isUnlocked.value = false
    }

    fun addMedia(uri: Uri) {
        viewModelScope.launch {
            storageManager.saveMediaToInternalStorage(uri)
            loadMedia()
        }
    }

    private fun loadMedia() {
        viewModelScope.launch {
            if (_isDecoyMode.value) {
                _mediaFiles.value = emptyList<File>() // Or list of stock photos
            } else {
                _mediaFiles.value = storageManager.getHiddenMediaFiles().sortedByDescending { it.lastModified() }
            }
        }
    }
    
    // New: Delete Image
    fun deleteMedia(file: File) {
        viewModelScope.launch {
            if (file.exists()) {
                file.delete()
            }
            loadMedia()
        }
    }
    
    // New: Share Image
    fun shareMedia(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Image"))
    }
    
    // New: Add Calendar Event
    fun addEvent(date: LocalDate, title: String, description: String?, isReminder: Boolean = false) {
        viewModelScope.launch {
            calendarDao.insertEvent(CalendarEvent(date = date, title = title, description = description, isReminder = isReminder))
        }
    }
}

