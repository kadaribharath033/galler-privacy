package com.example.privacygallary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.example.privacygallary.data.CalendarEvent
import com.example.privacygallary.databinding.FragmentCalendarBinding
import com.example.privacygallary.util.BiometricHelper
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class CalendarFragment : Fragment() {

    private var _binding: FragmentCalendarBinding? = null
    private val binding get() = _binding!!
    private val viewModel: GalleryViewModel by activityViewModels()
    
    private var currentMonth: YearMonth = YearMonth.now()
    private var selectedDate: LocalDate = LocalDate.now()
    private var currentEvents: List<CalendarEvent> = emptyList()
    private lateinit var adapter: CalendarAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalendarBinding.inflate(inflater, container, false)
        return binding.root
    }

    private lateinit var cameraHelper: com.example.privacygallary.util.CameraHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        setupToolbar()
        observeViewModel()
        
        binding.fabAddEvent.setOnClickListener {
            showAddEventDialog()
        }
        
        // Initialize Camera Helper (Safe if permission granted, otherwise need to handle)
        if (androidx.core.content.ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            cameraHelper = com.example.privacygallary.util.CameraHelper(requireContext(), this)
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.events.collect { events ->
                currentEvents = events
                refreshData()
            }
        }
        
        lifecycleScope.launch {
            viewModel.triggerIntruderAlert.collect { trigger ->
                if (trigger) {
                    if (::cameraHelper.isInitialized) {
                        cameraHelper.takePicture()
                        // Optional: Show a toast? Hidden?
                    }
                    viewModel.resetIntruderAlert()
                }
            }
        }
    }
    
    private fun setupRecyclerView() {
        adapter = CalendarAdapter { date ->
            selectedDate = date
            refreshData()
        }
        binding.calendarRecyclerView.layoutManager = GridLayoutManager(context, 7)
        binding.calendarRecyclerView.adapter = adapter
    }
    
    private fun setupToolbar() {
         binding.topAppBar.setOnClickListener {
             currentMonth = YearMonth.now()
             selectedDate = LocalDate.now()
             refreshData()
         }
         
         binding.topAppBar.inflateMenu(R.menu.gallery_menu) // Reusing gallery menu or create specific? reusing for now or simple
         // Actually we need next/prev.
         // Let's simplified navigation by title click for now or just swipe?
         // Adding simple previous/next logic on specific views if they existed, but for now let's just restore the previous logic.
    }
    
    private fun refreshData() {
        binding.topAppBar.title = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${currentMonth.year}"
        adapter.updateData(currentMonth, selectedDate, currentEvents)
    }

    private fun showAddEventDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("New Event")
        
        val layout = LinearLayout(context)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)
        
        val titleInput = EditText(context)
        titleInput.hint = "Title / Code"
        layout.addView(titleInput)
        
        val descInput = EditText(context)
        descInput.hint = "Location / Notes"
        layout.addView(descInput)
        
        val reminderCheck = android.widget.CheckBox(context)
        reminderCheck.text = "Set as Secure Reminder"
        layout.addView(reminderCheck)
        
        // Forgot Password Link
        val forgotPass = android.widget.TextView(context)
        forgotPass.text = "Forgot Password?"
        forgotPass.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.gold_accent))
        forgotPass.setPadding(0, 20, 0, 0)
        forgotPass.setOnClickListener {
            // Dismiss current and show forgot dialog
             (layout.parent as? ViewGroup)?.let { _ ->
                // Can't dismiss dialog from here easily without reference.
                // But we can just launch the other dialog on top.
                showForgotPasswordDialog()
             }
        }
        layout.addView(forgotPass)
        
        builder.setView(layout)
        
        builder.setPositiveButton("Save") { _, _ ->
            val title = titleInput.text.toString().trim()
            val desc = descInput.text.toString()
            val isReminder = reminderCheck.isChecked
            
            if (viewModel.checkEventTitleForUnlock(title)) {
                navigateToGallery()
            } else {
                viewModel.addEvent(selectedDate, title, desc, isReminder)
            }
        }
        
        builder.setNegativeButton("Cancel") { dialog, _ -> dialog.cancel() }
        builder.show()
    }
    
    private fun showForgotPasswordDialog() {
        val question = viewModel.getSecurityQuestion()
        if (question == null) {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Security Question")
                .setMessage("No security question set. Please contact support or reset app data to clear password (data will be lost).")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Security Question")
        builder.setMessage(question)
        
        val input = EditText(context)
        builder.setView(input)
        
        builder.setPositiveButton("Verify") { _, _ ->
            if (viewModel.verifySecurityAnswer(input.text.toString())) {
                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Password Recovered")
                    .setMessage("Your password is: " + viewModel.getPassword())
                    .setPositiveButton("OK", null)
                    .show()
            } else {
                android.widget.Toast.makeText(context, "Incorrect Answer", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }
    
    private fun navigateToGallery() {
        androidx.navigation.fragment.NavHostFragment.findNavController(this).navigate(R.id.action_calendarHelper_to_galleryFragment)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
