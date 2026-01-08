package com.example.myapplication

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.camera_lib.CameraActivity
import com.example.camera_lib.CameraUtils
import com.example.myapplication.databinding.FragmentFirstBinding
import com.yalantis.ucrop.UCrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

class FirstFragment : Fragment() {

    private var _binding: FragmentFirstBinding? = null
    private val binding get() = _binding!!

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(context, "权限已授予，请再次点击拍照", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show()
        }
    }

    private val startCustomCameraResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val photoUriString = result.data?.getStringExtra(CameraActivity.EXTRA_PHOTO_URI)
            photoUriString?.let { uriString ->
                val uri = Uri.parse(uriString)
                if (binding.switchCrop.isChecked) {
                    startCrop(uri)
                } else {
                    processAndCompressImage(uri)
                }
            }
        }
    }

    private val startCropResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val resultUri = UCrop.getOutput(result.data!!)
            resultUri?.let {
                processAndCompressImage(it)
            }
        }
    }

    private fun startCrop(uri: Uri) {
        val destinationUri = Uri.fromFile(File(requireContext().cacheDir, "cropped_${UUID.randomUUID()}.jpg"))
        val uCrop = UCrop.of(uri, destinationUri)
            .withOptions(UCrop.Options().apply {
                setFreeStyleCropEnabled(true)
                setToolbarTitle("裁剪照片")
            })
        startCropResult.launch(uCrop.getIntent(requireContext()))
    }

    private fun processAndCompressImage(originalUri: Uri) {
        lifecycleScope.launch {
            val originalSize = CameraUtils.getFileSize(requireContext(), originalUri)
            val compressedFile = withContext(Dispatchers.IO) {
                CameraUtils.compressImage(requireContext(), originalUri)
            }
            compressedFile?.let { file ->
                val compressedSize = file.length()
                val sizeText = String.format(
                    Locale.getDefault(),
                    "压缩前: %.2f MB | 压缩后: %.2f MB",
                    originalSize.toDouble() / (1024 * 1024),
                    compressedSize.toDouble() / (1024 * 1024)
                )
                binding.textImageSize.text = sizeText
                binding.textSavePath.text = "保存路径: ${file.absolutePath}"
                Glide.with(this@FirstFragment).load(file).into(binding.imagePreview)
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _binding = FragmentFirstBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.buttonFrontCamera.setOnClickListener { 
            checkPermissionAndLaunch { openCustomCamera(CameraSelector.LENS_FACING_FRONT) }
        }
        binding.buttonBackCamera.setOnClickListener { 
            checkPermissionAndLaunch { openCustomCamera(CameraSelector.LENS_FACING_BACK) }
        }
    }

    private fun checkPermissionAndLaunch(onGranted: () -> Unit) {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            onGranted()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openCustomCamera(lensFacing: Int) {
        val useViewPort = binding.toggleGroupCrop.checkedButtonId == R.id.btn_mode_wysiwyg
        val intent = Intent(requireContext(), CameraActivity::class.java).apply {
            putExtra(CameraActivity.EXTRA_LENS_FACING, lensFacing)
            putExtra(CameraActivity.EXTRA_USE_VIEW_PORT, useViewPort)
        }
        startCustomCameraResult.launch(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
