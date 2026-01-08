package com.example.myapplication

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.FragmentWebBinding

class WebFragment : Fragment() {

    private var _binding: FragmentWebBinding? = null
    private val binding get() = _binding!!

    private var imageUri: Uri? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWebBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        imageUri = arguments?.getString("imageUri")?.toUri()
        initWebView()
        binding.webView.loadUrl("https://www.doubao.com/chat")
    }

    private fun initWebView() {
        val settings = binding.webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.userAgentString = settings.userAgentString + " DoubaoWebView/1.0"
        CookieManager.getInstance().setAcceptThirdPartyCookies(binding.webView, true)

        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                binding.webProgress.visibility = View.GONE
            }

            @Suppress("DEPRECATION")
            override fun onReceivedError(
                view: WebView?,
                errorCode: Int,
                description: String?,
                failingUrl: String?
            ) {
                Toast.makeText(requireContext(), "网页加载失败", Toast.LENGTH_SHORT).show()
            }
        }
        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                binding.webProgress.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
                binding.webProgress.progress = newProgress
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                this@WebFragment.filePathCallback?.onReceiveValue(null)
                this@WebFragment.filePathCallback = filePathCallback
                // 尝试直接把当前题图传给网页的文件选择
                imageUri?.let { uri ->
                    filePathCallback?.onReceiveValue(arrayOf(uri))
                    this@WebFragment.filePathCallback = null
                    return true
                }
                // 如果没有图片可用，允许网页继续弹系统选择
                return false
            }
        }
    }

    override fun onDestroyView() {
        binding.webView.destroy()
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        _binding = null
        super.onDestroyView()
    }
}

