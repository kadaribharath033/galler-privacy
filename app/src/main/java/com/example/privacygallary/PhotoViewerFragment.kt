package com.example.privacygallary

import android.os.Bundle
import android.transition.TransitionInflater
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs
import coil.load
import com.example.privacygallary.databinding.FragmentPhotoViewerBinding
import java.io.File

class PhotoViewerFragment : Fragment() {

    private var _binding: FragmentPhotoViewerBinding? = null
    private val binding get() = _binding!!
    // Using SafeArgs would be better but keeping it simple for now or assuming args
    // actually, let's use arguments manually since SafeArgs plugin check might be needed.
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedElementEnterTransition = TransitionInflater.from(context).inflateTransition(android.R.transition.move)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPhotoViewerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val imagePath = arguments?.getString("image_path")
        if (imagePath != null) {
            binding.fullScreenImage.load(File(imagePath))
        }
        
        binding.root.setOnClickListener {
            // Toggle visibility of system bars or just back
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
