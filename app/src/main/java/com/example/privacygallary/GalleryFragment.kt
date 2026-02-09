package com.example.privacygallary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.privacygallary.databinding.FragmentGalleryBinding
import com.example.privacygallary.util.BiometricHelper
import kotlinx.coroutines.launch
import androidx.navigation.fragment.findNavController
import kotlinx.coroutines.flow.collect

class GalleryFragment : Fragment() {

    private var _binding: FragmentGalleryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: GalleryViewModel by activityViewModels()
    private lateinit var adapter: GalleryAdapter
    private lateinit var biometricHelper: BiometricHelper

    private val photoPickerLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.addMedia(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGalleryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        biometricHelper = BiometricHelper(requireContext())
        setupRecyclerView()
        setupToolbar()
        observeViewModel()
        
        binding.fabAddPhoto.setOnClickListener {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    private fun setupRecyclerView() {
        adapter = GalleryAdapter { path, sharedView ->
            val extras = androidx.navigation.fragment.FragmentNavigatorExtras(
                sharedView to "shared_image"
            )
            val bundle = Bundle().apply { putString("image_path", path) }
            androidx.navigation.fragment.NavHostFragment.findNavController(this).navigate(
                R.id.action_galleryFragment_to_photoViewerFragment,
                bundle,
                null, 
                extras
            )
        }
        binding.galleryRecyclerView.layoutManager = GridLayoutManager(context, 3)
        // Add post-transition listener
        postponeEnterTransition()
        binding.galleryRecyclerView.viewTreeObserver.addOnPreDrawListener {
            startPostponedEnterTransition()
            true
        }
        binding.galleryRecyclerView.adapter = adapter
    }
    
    private fun setupToolbar() {
        binding.galleryToolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_settings -> {
                    authenticateAndShowSettings()
                    true
                }
                else -> false
            }
        }
    }
    
    private fun authenticateAndShowSettings() {
        if (biometricHelper.isBiometricAvailable()) {
            biometricHelper.authenticate(
                activity = requireActivity() as androidx.fragment.app.FragmentActivity,
                onSuccess = { showSettingsDialog() },
                onFailure = { 
                    Toast.makeText(context, "Authentication Failed", Toast.LENGTH_SHORT).show()
                }
            )
        } else {
             // Fallback if hardware not present, or just show dialog if secure? 
             // Requirement says "Enforce Biometric/Device", meaning if fails, don't show.
             Toast.makeText(context, "Security Required", Toast.LENGTH_SHORT).show()
        }
    }



    // ...

    private fun showSettingsDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Settings")
        
        val layout = LinearLayout(context)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)
        
        // Define dialog variable first (deferred assignment)
        var dialog: AlertDialog? = null
        
        // Theme Selection
        val themeLabel = android.widget.TextView(context)
        themeLabel.text = "Select Theme"
        themeLabel.setTypeface(null, android.graphics.Typeface.BOLD)
        layout.addView(themeLabel)
        
        val themeGroup = android.widget.RadioGroup(context)
        val themes = com.example.privacygallary.util.ThemeHelper.ThemeMode.values()
        themes.forEach { theme ->
             val radioButton = android.widget.RadioButton(context)
             radioButton.text = theme.name.replace("_", " ")
             radioButton.isChecked = theme == com.example.privacygallary.util.ThemeHelper.getTheme(requireContext())
             radioButton.setOnCheckedChangeListener { _, isChecked ->
                 if (isChecked) {
                     com.example.privacygallary.util.ThemeHelper.saveTheme(requireContext(), theme)
                     requireActivity().recreate() 
                 }
             }
             themeGroup.addView(radioButton)
        }
        layout.addView(themeGroup)
        
        // Spacer
        val spacer = android.view.View(context)
        spacer.layoutParams = android.widget.LinearLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, 
            30
        )
        layout.addView(spacer)

        // Set Security Question Button
        val setSecQuestionBtn = Button(context)
        setSecQuestionBtn.text = "Set Security Question"
        setSecQuestionBtn.setOnClickListener {
            dialog?.dismiss()
            showSetSecurityQuestionDialog()
        }
        layout.addView(setSecQuestionBtn)

        // Change Password Button
        val changePassBtn = Button(context)
        changePassBtn.text = "Change Password"
        changePassBtn.setOnClickListener {
            dialog?.dismiss()
            showChangePasswordDialogInput()
        }
        layout.addView(changePassBtn)
        
        builder.setView(layout)
        builder.setNegativeButton("Close") { d, _ -> d.dismiss() }
        
        dialog = builder.create()
        dialog.show()
    }
    
    private fun showSetSecurityQuestionDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Set Security Question")
        
        val layout = LinearLayout(context)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)
        
        val questionInput = EditText(context)
        questionInput.hint = "Question (e.g., Pet's Name)"
        val savedQ = viewModel.getSecurityQuestion()
        if (savedQ != null) questionInput.setText(savedQ)
        layout.addView(questionInput)
        
        val answerInput = EditText(context)
        answerInput.hint = "Answer"
        layout.addView(answerInput)
        
        builder.setView(layout)
        
        builder.setPositiveButton("Save") { _, _ ->
             val q = questionInput.text.toString()
             val a = answerInput.text.toString()
             if (q.isNotEmpty() && a.isNotEmpty()) {
                 viewModel.setSecurityQuestion(q, a)
                 Toast.makeText(context, "Security Question Saved", Toast.LENGTH_SHORT).show()
             } else {
                 Toast.makeText(context, "Fields cannot be empty", Toast.LENGTH_SHORT).show()
             }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }
    
    private fun showChangePasswordDialogInput() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Change Password")
        
        val layout = LinearLayout(context)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)
        
        val oldPass = EditText(context)
        oldPass.hint = "Current Password"
        layout.addView(oldPass)
        
        val newPass = EditText(context)
        newPass.hint = "New Password"
        layout.addView(newPass)
        
        val confirmPass = EditText(context)
        confirmPass.hint = "Confirm New Password"
        layout.addView(confirmPass)
        
        builder.setView(layout)
        
        builder.setPositiveButton("Change", null)
        builder.setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
        
        val dialog = builder.create()
        dialog.show()
        
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val old = oldPass.text.toString()
            val new = newPass.text.toString()
            val confirm = confirmPass.text.toString()
            
            if (viewModel.verifyPassword(old)) {
                if (new == confirm) {
                    if (new.isNotEmpty()) {
                        viewModel.changePassword(new)
                        Toast.makeText(context, "Password Changed", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                    } else {
                        newPass.error = "Cannot be empty"
                    }
                } else {
                    confirmPass.error = "Passwords do not match"
                }
            } else {
                oldPass.error = "Incorrect Password"
            }
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.mediaFiles.collect { files ->
                adapter.submitList(files)
                if (files.isEmpty()) {
                    binding.emptyStateLayout.visibility = View.VISIBLE
                    binding.galleryRecyclerView.visibility = View.GONE
                } else {
                    binding.emptyStateLayout.visibility = View.GONE
                    binding.galleryRecyclerView.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
