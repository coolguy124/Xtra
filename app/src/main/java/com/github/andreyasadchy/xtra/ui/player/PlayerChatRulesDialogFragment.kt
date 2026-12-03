package com.github.andreyasadchy.xtra.ui.player

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.target
import coil3.request.transformations
import coil3.transform.CircleCropTransformation
import com.github.andreyasadchy.xtra.databinding.DialogPlayerChatRulesBinding

class PlayerChatRulesDialogFragment : DialogFragment() {

    companion object {
        private const val CHANNEL_LOGIN = "channel_login"
        private const val CHANNEL_IMAGE = "channel_image"

        fun newInstance(channelLogin: String, channelImage: String?) = PlayerChatRulesDialogFragment().apply {
            arguments = Bundle().apply {
                putString(CHANNEL_LOGIN, channelLogin)
                putString(CHANNEL_IMAGE, channelImage)
            }
        }
    }

    private var _binding: DialogPlayerChatRulesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = DialogPlayerChatRulesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val channelLogin = arguments?.getString(CHANNEL_LOGIN).orEmpty()
        binding.chatRulesChannel.text = channelLogin
        binding.chatRulesAvatarFallback.text = channelLogin.firstOrNull()?.uppercaseChar()?.toString()
        arguments?.getString(CHANNEL_IMAGE)?.takeIf(String::isNotBlank)?.let { imageUrl ->
            requireContext().imageLoader.enqueue(
                ImageRequest.Builder(requireContext())
                    .data(imageUrl)
                    .crossfade(true)
                    .transformations(CircleCropTransformation())
                    .target(binding.chatRulesAvatar)
                    .build(),
            )
        }
        binding.chatRulesDone.setOnClickListener { dismiss() }
        binding.chatRulesClose.setOnClickListener { dismiss() }
        binding.chatRulesRetry.setOnClickListener {
            (parentFragment as? Media3PlayerFragment)?.retryChatRules()
        }
        (parentFragment as? Media3PlayerFragment)?.renderChatRulesDialog()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val density = resources.displayMetrics.density
            val horizontalMargin = (32 * density).toInt()
            val maxWidth = (420 * density).toInt()
            val width = minOf(maxWidth, resources.displayMetrics.widthPixels - horizontalMargin)
                .coerceAtLeast(1)
            setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.55f)
        }
    }

    internal fun render(
        rules: List<String>,
        isLoading: Boolean,
        hasError: Boolean,
        isLoaded: Boolean,
    ) {
        val currentBinding = _binding ?: return
        currentBinding.chatRulesLoading.isVisible = isLoading
        currentBinding.chatRulesError.isVisible = hasError
        currentBinding.chatRulesEmpty.isVisible = isLoaded && rules.isEmpty()
        currentBinding.chatRulesList.isVisible = isLoaded && rules.isNotEmpty()
        currentBinding.chatRulesList.text = rules.joinToString(separator = "\n")
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
