package com.example.mytranslationapp

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mytranslationapp.databinding.ActivityMainBinding
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupSpinners()
        setupListeners()
    }

    private fun setupSpinners() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            LanguageItem.LANGUAGES,
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        binding.spinnerSourceLanguage.adapter = adapter
        binding.spinnerTargetLanguage.adapter = adapter

        // Default: Index 0 (Traditional Chinese) -> Index 1 (English)
        if (LanguageItem.LANGUAGES.size > 1) {
            binding.spinnerSourceLanguage.setSelection(0)
            binding.spinnerTargetLanguage.setSelection(1)
        }
    }

    private fun setupListeners() {
        // Swap Languages & Text
        binding.btnSwapLanguage.setOnClickListener {
            val sourcePos = binding.spinnerSourceLanguage.selectedItemPosition
            val targetPos = binding.spinnerTargetLanguage.selectedItemPosition

            binding.spinnerSourceLanguage.setSelection(targetPos)
            binding.spinnerTargetLanguage.setSelection(sourcePos)

            val sourceText = binding.editSourceText.text.toString()
            val resultText = binding.textTranslatedResult.text.toString()
            val defaultResult = getString(R.string.result_default)

            if ((resultText != defaultResult) && resultText.isNotBlank()) {
                binding.editSourceText.setText(resultText)
                binding.textTranslatedResult.text = sourceText.ifBlank { defaultResult }
            } else if (sourceText.isNotBlank()) {
                binding.editSourceText.setText("")
                binding.textTranslatedResult.text = sourceText
            }
        }

        // Clear Button
        binding.btnClear.setOnClickListener {
            binding.editSourceText.setText("")
            binding.textTranslatedResult.text = getString(R.string.result_default)
            binding.textStatus.text = ""
        }

        // Copy Button
        binding.btnCopy.setOnClickListener {
            val resultText = binding.textTranslatedResult.text.toString()
            val defaultResult = getString(R.string.result_default)

            if ((resultText.isBlank()) || (resultText == defaultResult)) {
                Toast.makeText(this, "目前沒有翻譯結果可供複製", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Translated Text", resultText)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "已複製翻譯結果", Toast.LENGTH_SHORT).show()
        }

        // Translate Button
        binding.btnTranslate.setOnClickListener {
            performTranslation()
        }
    }

    private fun performTranslation() {
        val sourceText = binding.editSourceText.text.toString().trim()
        if (sourceText.isEmpty()) {
            Toast.makeText(this, "請先輸入要翻譯的文字", Toast.LENGTH_SHORT).show()
            return
        }

        val sourceLangItem = binding.spinnerSourceLanguage.selectedItem as? LanguageItem
        val targetLangItem = binding.spinnerTargetLanguage.selectedItem as? LanguageItem

        if ((sourceLangItem == null) || (targetLangItem == null)) return

        if (sourceLangItem.languageCode == targetLangItem.languageCode) {
            Toast.makeText(this, "來源語言與目標語言相同，請選擇不同語言。", Toast.LENGTH_SHORT).show()
            return
        }

        showLoading(isLoading = true, statusMessage = "正在準備翻譯模型…")

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLangItem.languageCode)
            .setTargetLanguage(targetLangItem.languageCode)
            .build()

        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder()
            .requireWifi()
            .build()

        binding.textStatus.text = "正在下載語言模型…"
        translator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) {
                    translator.close()
                    return@addOnSuccessListener
                }
                binding.textStatus.text = "正在翻譯…"
                translator.translate(sourceText)
                    .addOnSuccessListener { translatedText ->
                        if (isFinishing || isDestroyed) {
                            translator.close()
                            return@addOnSuccessListener
                        }
                        binding.textTranslatedResult.text = translatedText
                        showLoading(isLoading = false, statusMessage = "")
                        translator.close()
                    }
                    .addOnFailureListener { _ ->
                        if (isFinishing || isDestroyed) {
                            translator.close()
                            return@addOnFailureListener
                        }
                        binding.textTranslatedResult.text = "翻譯失敗"
                        Toast.makeText(this, "翻譯失敗，請稍後再試。", Toast.LENGTH_SHORT).show()
                        showLoading(isLoading = false, statusMessage = "")
                        translator.close()
                    }
            }
            .addOnFailureListener { _ ->
                if (isFinishing || isDestroyed) {
                    translator.close()
                    return@addOnFailureListener
                }
                Toast.makeText(this, "語言模型下載失敗，請確認網路連線後重試。", Toast.LENGTH_SHORT).show()
                showLoading(isLoading = false, statusMessage = "")
                translator.close()
            }
    }

    private fun showLoading(isLoading: Boolean, statusMessage: String) {
        binding.btnTranslate.isEnabled = !isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.textStatus.text = statusMessage
    }
}
