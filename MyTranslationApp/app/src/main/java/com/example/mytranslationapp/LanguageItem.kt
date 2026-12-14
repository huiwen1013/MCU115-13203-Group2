package com.example.mytranslationapp

import com.google.mlkit.nl.translate.TranslateLanguage

data class LanguageItem(
    val displayName: String,
    val languageCode: String,
) {
    override fun toString(): String = displayName

    companion object {
        val LANGUAGES = listOf(
            LanguageItem("繁體中文 (Traditional Chinese)", TranslateLanguage.CHINESE),
            LanguageItem("英文 (English)", TranslateLanguage.ENGLISH),
            LanguageItem("日文 (Japanese)", TranslateLanguage.JAPANESE),
            LanguageItem("韓文 (Korean)", TranslateLanguage.KOREAN),
            LanguageItem("法文 (French)", TranslateLanguage.FRENCH),
            LanguageItem("德文 (German)", TranslateLanguage.GERMAN),
            LanguageItem("西班牙文 (Spanish)", TranslateLanguage.SPANISH),
            LanguageItem("俄文 (Russian)", TranslateLanguage.RUSSIAN),
            LanguageItem("泰文 (Thai)", TranslateLanguage.THAI),
            LanguageItem("越南文 (Vietnamese)", TranslateLanguage.VIETNAMESE),
            LanguageItem("阿拉伯文 (Arabic)", TranslateLanguage.ARABIC),
            LanguageItem("葡萄牙文 (Portuguese)", TranslateLanguage.PORTUGUESE),
            LanguageItem("義大利文 (Italian)", TranslateLanguage.ITALIAN),
            LanguageItem("荷蘭文 (Dutch)", TranslateLanguage.DUTCH),
            LanguageItem("印尼文 (Indonesian)", TranslateLanguage.INDONESIAN),
        )
    }
}
