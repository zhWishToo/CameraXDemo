package com.example.myapplication

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.myapplication.databinding.FragmentSecondBinding

class SecondFragment : Fragment() {

    private var _binding: FragmentSecondBinding? = null
    private val binding get() = _binding!!

    private var imageUri: Uri? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var webViewInitialized = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSecondBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        imageUri = arguments?.getString("imageUri")?.toUri()
        imageUri?.let { binding.imageQuestion.setImageURI(it) }


        binding.buttonOpenWeb.setOnClickListener {
            findNavController().navigate(
                R.id.action_SecondFragment_to_WebFragment,
                bundleOf("imageUri" to imageUri?.toString())
            )
        }
    }

    private fun shareToDoubao(uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "请帮我解答这道物理题，谢谢！")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // 如果知道豆包 App 包名，可指定 setPackage("com.xx.doubao")
        }
        startActivity(Intent.createChooser(intent, "发送到豆包解答"))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}