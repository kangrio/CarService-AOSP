package com.kangrio.carserver.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.google.protobuf.CodedInputStream
import com.kangrio.carserver.datastore.SettingsStore
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal object NavigationSpeech {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var textToSpeech: TextToSpeech? = null
    private var testTextToSpeech: TextToSpeech? = null
    private var isReady = false
    private var pendingText: String? = null
    private var applicationContext: Context? = null
    private var speechLocale = Locale.getDefault()
    private var activeEngineChoice: String? = null
    private var availableEngines: List<String> = emptyList()
    private val attemptedEngines = mutableSetOf<String>()

    fun getInstalledSpeechEngines(context: Context): List<Pair<String, String>> = try {
        context.packageManager.queryIntentServices(
            Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE),
            PackageManager.MATCH_ALL
        ).mapNotNull { resolveInfo ->
            val serviceInfo = resolveInfo.serviceInfo ?: return@mapNotNull null
            val packageName = serviceInfo.packageName
            val label = serviceInfo.applicationInfo.loadLabel(context.packageManager).toString()
            packageName to "$label ($packageName)"
        }.distinctBy { it.first }
    } catch (e: Exception) {
        LogUtils.w(TAG, "Could not enumerate installed text-to-speech engines", e)
        emptyList()
    }

    fun testSpeech(
        context: Context,
        languageCode: String,
        enginePackageName: String?,
        ratePercent: Int,
        onStatus: (message: String, isChecking: Boolean) -> Unit
    ) {
        stopTestSpeech()
        onStatus("Checking text-to-speech engine...", true)
        val locale = if (languageCode == "system") Locale.getDefault() else Locale.forLanguageTag(languageCode)
        try {
            val listener = TextToSpeech.OnInitListener { status ->
                mainHandler.post {
                    val engine = testTextToSpeech ?: return@post
                    if (status != TextToSpeech.SUCCESS) {
                        onStatus(
                            "TTS initialization failed (status $status). Check that a speech engine is installed and enabled.",
                            false
                        )
                        return@post
                    }

                    val languageStatus = engine.setLanguage(locale)
                    val engineName = enginePackageName ?: engine.defaultEngine ?: "Unknown engine"
                    if (languageStatus < TextToSpeech.LANG_AVAILABLE) {
                        val availableLanguages = engine.availableLanguages
                            ?.map { it.getDisplayName(Locale.getDefault()) }
                            ?.distinct()
                            ?.sorted()
                            ?.take(8)
                            .orEmpty()
                        val availableSummary = availableLanguages.takeIf { it.isNotEmpty() }
                            ?.joinToString() ?: "none reported"
                        onStatus(
                            "Engine: $engineName. Language ${locale.toLanguageTag()} is unavailable. Available voices include: $availableSummary.",
                            false
                        )
                        return@post
                    }

                    engine.setSpeechRate(ratePercent.coerceIn(50, 200) / 100f)
                    val utteranceId = "app-settings-speech-test-${System.currentTimeMillis()}"
                    onStatus("Engine: $engineName. Language available; queuing test speech.", false)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { onStatus("Engine: $engineName. Test speech started.", false) }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post { onStatus("Engine: $engineName. Test speech completed.", false) }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post { onStatus("Engine: $engineName. Test speech playback failed.", false) }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post {
                                onStatus("Engine: $engineName. Test speech failed (error $errorCode).", false)
                            }
                        }
                    })
                    val result = engine.speak(
                        speechTestPhrase(locale.language),
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        utteranceId
                    )
                    if (result != TextToSpeech.SUCCESS) {
                        onStatus(
                            "Engine: $engineName. Language is available, but test speech could not be queued (status $result).",
                            false
                        )
                    }
                }
            }
            testTextToSpeech = if (enginePackageName == null) {
                TextToSpeech(context.applicationContext, listener)
            } else {
                TextToSpeech(context.applicationContext, listener, enginePackageName)
            }
        } catch (e: Exception) {
            testTextToSpeech?.shutdown()
            testTextToSpeech = null
            onStatus("Could not create a text-to-speech engine: ${e.javaClass.simpleName}.", false)
        }
    }

    fun stopTestSpeech() {
        testTextToSpeech?.stop()
        testTextToSpeech?.shutdown()
        testTextToSpeech = null
    }

    private fun speechTestPhrase(languageCode: String): String = when (languageCode) {
        "th" -> "ทดสอบระบบอ่านข้อความนำทาง"
        "zh" -> "导航语音测试"
        "ja" -> "ナビゲーション音声のテストです"
        "ko" -> "내비게이션 음성 테스트입니다"
        "fr" -> "Ceci est un test vocal de navigation."
        "de" -> "Dies ist ein Test der Navigationsansage."
        "es" -> "Esta es una prueba de voz de navegación."
        "it" -> "Questa è una prova vocale di navigazione."
        "pt" -> "Este é um teste de voz de navegação."
        "ru" -> "Это проверка голосовой навигации."
        "in" -> "Ini adalah tes suara navigasi."
        "vi" -> "Đây là bài kiểm tra giọng nói dẫn đường."
        else -> "This is a navigation speech test."
    }

    fun speakWhenNavigationStarts(context: Context, state: ByteArray) {
        val text = try {
            LogUtils.i(TAG, "Parsing navigation details for speech")
            val language = SettingsStore.getValue(
                SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_LANGUAGE,
                SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_LANGUAGE
            )
            speechLocale = if (language == "system") Locale.getDefault() else Locale.forLanguageTag(language)
            formatNavigationDetails(state, speechLocale)
        } catch (e: IOException) {
            LogUtils.w(TAG, "Could not parse navigation details for speech", e)
            null
        }
        if (text.isNullOrBlank()) {
            LogUtils.w(TAG, "Navigation state has no destination summary to speak")
            return
        }
        LogUtils.i(TAG, "Text-to-speech navigation announcement queued")

        val posted = mainHandler.post {
            LogUtils.i(TAG, "Navigation speech reached main thread; waiting before announcement")
            pendingText = text
            mainHandler.postDelayed({
                if (pendingText !== text) return@postDelayed
                val currentTts = textToSpeech
                val selectedEngine = SettingsStore.getValue(
                    SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_ENGINE,
                    SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENGINE
                )
                if (currentTts == null || activeEngineChoice != selectedEngine || !isReady) {
                    currentTts?.shutdown()
                    textToSpeech = null
                    applicationContext = context.applicationContext
                    availableEngines = findInstalledEngines(context.applicationContext)
                    attemptedEngines.clear()
                    LogUtils.i(TAG, "Installed TTS engines found=${availableEngines.size}")
                    val enginePackage = selectedEngine.takeIf {
                        it != SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENGINE
                    }
                    startTtsEngine(enginePackageName = enginePackage)
                } else {
                    speakNow(text)
                    pendingText = null
                }
            }, SettingsStore.getValue(
                SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_DELAY_SECONDS,
                SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_DELAY_SECONDS
            ).coerceIn(0, 30) * 1_000L)
        }
        LogUtils.i(TAG, "Navigation speech main-thread post accepted=$posted")
    }

    private fun startTtsEngine(enginePackageName: String?) {
        val appContext = applicationContext ?: return
        activeEngineChoice = enginePackageName ?: SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENGINE
        if (enginePackageName != null) attemptedEngines += enginePackageName
        isReady = false
        try {
            LogUtils.i(TAG, "Initializing text-to-speech engine=${enginePackageName ?: "system default"}")
            val listener = TextToSpeech.OnInitListener { status ->
                LogUtils.i(TAG, "Text-to-speech initialization callback status=$status")
                // Defer handling until after TextToSpeech has been assigned below.
                mainHandler.post { onTtsInitialized(status, enginePackageName) }
            }
            textToSpeech = if (enginePackageName == null) {
                TextToSpeech(appContext, listener)
            } else {
                TextToSpeech(appContext, listener, enginePackageName)
            }
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to create text-to-speech engine", e)
            textToSpeech?.shutdown()
            textToSpeech = null
            tryNextEngine()
        }
    }

    private fun onTtsInitialized(status: Int, enginePackageName: String?) {
        val initializedTts = textToSpeech ?: run {
            LogUtils.e(TAG, "Text-to-speech callback arrived without an engine instance")
            return
        }
        if (status != TextToSpeech.SUCCESS) {
            LogUtils.e(
                TAG,
                "Text-to-speech initialization failed status=$status engine=${enginePackageName ?: "system default"}"
            )
            initializedTts.shutdown()
            textToSpeech = null
            tryNextEngine()
            return
        }

        val audioAttributesResult = initializedTts.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        LogUtils.i(
            TAG,
            "Text-to-speech initialized engine=${initializedTts.defaultEngine} audioAttributesResult=$audioAttributesResult"
        )
        initializedTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                LogUtils.i(TAG, "Text-to-speech playback started")
            }

            override fun onDone(utteranceId: String?) {
                LogUtils.i(TAG, "Text-to-speech playback completed")
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                LogUtils.e(TAG, "Text-to-speech playback failed")
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                LogUtils.e(TAG, "Text-to-speech playback failed errorCode=$errorCode")
            }
        })

        val languageStatus = initializedTts.setLanguage(speechLocale)
        isReady = languageStatus != TextToSpeech.LANG_MISSING_DATA &&
            languageStatus != TextToSpeech.LANG_NOT_SUPPORTED
        LogUtils.i(TAG, "Text-to-speech language status=$languageStatus")
        if (!isReady) {
            LogUtils.w(TAG, "Text-to-speech language is unavailable")
            pendingText = null
            return
        }
        pendingText?.also(::speakNow)
        pendingText = null
    }

    private fun tryNextEngine() {
        val nextEngine = availableEngines.firstOrNull { it !in attemptedEngines }
        if (nextEngine == null) {
            LogUtils.e(TAG, "No usable text-to-speech engine found")
            pendingText = null
            return
        }
        startTtsEngine(nextEngine)
    }

    private fun findInstalledEngines(context: Context): List<String> {
        return try {
            context.packageManager.queryIntentServices(
                Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE),
                PackageManager.MATCH_ALL
            ).mapNotNull { it.serviceInfo?.packageName }.distinct()
        } catch (e: Exception) {
            LogUtils.w(TAG, "Could not enumerate installed text-to-speech engines", e)
            emptyList()
        }
    }

    private fun speakNow(text: String) {
        LogUtils.i(TAG, "Submitting navigation summary to text-to-speech")
        LogUtils.i(TAG, "Text-to-speech speechLocale=${speechLocale.language} text=$text")
        val languageStatus = textToSpeech?.setLanguage(speechLocale)
        if (languageStatus == TextToSpeech.LANG_MISSING_DATA || languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
            LogUtils.w(TAG, "Selected text-to-speech language is unavailable status=$languageStatus")
            return
        }
        val speechRatePercent = SettingsStore.getValue(
            SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_RATE_PERCENT,
            SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_RATE_PERCENT
        ).coerceIn(50, 200)
        textToSpeech?.setSpeechRate(speechRatePercent / 100f)
        val result = textToSpeech?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "carservice-navigation-start-${System.currentTimeMillis()}"
        )
        LogUtils.i(TAG, "Text-to-speech speak result=$result")
    }

    private fun formatNavigationDetails(bytes: ByteArray, locale: Locale): String? {
        var destination: DestinationDetails? = null
        val input = CodedInputStream.newInstance(bytes)
        while (true) {
            when (val tag = input.readTag()) {
                0 -> break
                NAVIGATION_DESTINATION_TAG -> if (destination == null) {
                    destination = parseDestination(input.readByteArray())
                } else {
                    input.skipField(tag)
                }
                else -> input.skipField(tag)
            }
        }

        val summary = destination ?: return null
        val details = mutableListOf<String>()
        val phrases = SpeechPhrases.forLocale(locale)
        summary.distance?.takeIf { it.isNotBlank() }?.let { details += "${phrases.distance} $it" }
        summary.travelTime?.takeIf { it.isNotBlank() }?.let { details += "${phrases.travelTime} $it" }
        summary.arrivalTime?.let { details += "${phrases.arrival} $it" }
        summary.traffic?.let { details += "${phrases.traffic} $it" }
        return details.takeIf { it.isNotEmpty() }?.joinToString(". ")?.plus(".")
    }

    private fun parseDestination(bytes: ByteArray): DestinationDetails {
        var title: String? = null
        var address: String? = null
        var distance: String? = null
        var arrivalTimestamp: Long? = null
        var arrivalText: String? = null
        var travelTime: String? = null
        var traffic: String? = null
        val input = CodedInputStream.newInstance(bytes)
        while (true) {
            when (val tag = input.readTag()) {
                0 -> break
                DESTINATION_TITLE_TAG -> title = input.readString()
                DESTINATION_ADDRESS_TAG -> address = input.readString()
                DESTINATION_DISTANCE_TAG -> distance = parseDistance(input.readByteArray())
                DESTINATION_ARRIVAL_TIMESTAMP_TAG -> arrivalTimestamp = parseTimestamp(input.readByteArray())
                DESTINATION_TRAFFIC_TAG -> traffic = trafficDescription(input.readEnum())
                DESTINATION_TRAVEL_TIME_TAG -> travelTime = input.readString()
                DESTINATION_ARRIVAL_TEXT_TAG -> arrivalText = input.readString()
                else -> input.skipField(tag)
            }
        }
        val arrival = arrivalText?.takeIf { it.isNotBlank() }
            ?: arrivalTimestamp?.let(::formatArrivalTime)
        return DestinationDetails(
            title = title?.takeIf { it.isNotBlank() } ?: address?.takeIf { it.isNotBlank() },
            distance = distance,
            travelTime = travelTime,
            arrivalTime = arrival,
            traffic = traffic
        )
    }

    private fun parseDistance(bytes: ByteArray): String? {
        var displayValue: String? = null
        var units: String? = null
        var meters: Int? = null
        val input = CodedInputStream.newInstance(bytes)
        while (true) {
            when (val tag = input.readTag()) {
                0 -> break
                DISTANCE_METERS_TAG -> meters = input.readInt32()
                DISTANCE_DISPLAY_VALUE_TAG -> displayValue = input.readString()
                DISTANCE_DISPLAY_UNITS_TAG -> units = distanceUnit(input.readEnum())
                else -> input.skipField(tag)
            }
        }
        if (!displayValue.isNullOrBlank()) {
            return if (units.isNullOrBlank()) displayValue else "$displayValue $units"
        }
        return meters?.let { value ->
            if (value >= 1000) {
                val unit = if (speechLocale.language == "th") "กิโลเมตร" else "kilometers"
                String.format(speechLocale, "%.1f $unit", value / 1000f)
            } else {
                "$value ${if (speechLocale.language == "th") "เมตร" else "meters"}"
            }
        }
    }

    private fun parseTimestamp(bytes: ByteArray): Long? {
        var seconds: Long? = null
        val input = CodedInputStream.newInstance(bytes)
        while (true) {
            when (val tag = input.readTag()) {
                0 -> break
                TIMESTAMP_SECONDS_TAG -> seconds = input.readInt64()
                else -> input.skipField(tag)
            }
        }
        return seconds
    }

    private fun formatArrivalTime(seconds: Long): String? = try {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            .withLocale(speechLocale)
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochSecond(seconds))
    } catch (e: Exception) {
        LogUtils.w(TAG, "Invalid estimated arrival timestamp", e)
        null
    }

    private fun distanceUnit(value: Int): String? = when (value) {
        1 -> "meters"
        2 -> "kilometers"
        3 -> "miles"
        4 -> "feet"
        5 -> "yards"
        else -> null
    }

    private fun trafficDescription(value: Int): String? = when (value) {
        1 -> when (speechLocale.language) {
            "th" -> "หนาแน่น"
            "zh" -> "拥堵"
            "ja" -> "混雑"
            "ko" -> "혼잡"
            "fr" -> "dense"
            "de" -> "stark"
            "es" -> "intenso"
            "it" -> "intenso"
            "pt" -> "intenso"
            "ru" -> "плотное"
            "in" -> "padat"
            "vi" -> "đông"
            else -> "heavy"
        }
        2 -> when (speechLocale.language) {
            "th" -> "ปานกลาง"
            "zh" -> "中等"
            "ja" -> "やや混雑"
            "ko" -> "보통"
            "fr" -> "modérée"
            "de" -> "mäßig"
            "es" -> "moderado"
            "it" -> "moderato"
            "pt" -> "moderado"
            "ru" -> "умеренное"
            "in" -> "sedang"
            "vi" -> "vừa phải"
            else -> "moderate"
        }
        3 -> when (speechLocale.language) {
            "th" -> "คล่องตัว"
            "zh" -> "畅通"
            "ja" -> "空いています"
            "ko" -> "원활"
            "fr" -> "fluide"
            "de" -> "gering"
            "es" -> "fluido"
            "it" -> "scorrevole"
            "pt" -> "fluido"
            "ru" -> "свободное"
            "in" -> "lancar"
            "vi" -> "thông thoáng"
            else -> "light"
        }
        else -> null
    }

    private data class DestinationDetails(
        val title: String?,
        val distance: String?,
        val travelTime: String?,
        val arrivalTime: String?,
        val traffic: String?
    )

    private data class SpeechPhrases(
        val distance: String,
        val travelTime: String,
        val arrival: String,
        val traffic: String
    ) {
        companion object {
            fun forLocale(locale: Locale): SpeechPhrases = when (locale.language) {
                "th" -> SpeechPhrases("ระยะทาง", "ใช้เวลา", "ถึงเวลา", "การจราจร")
                "zh" -> SpeechPhrases("距离", "行驶时间", "预计到达时间", "路况")
                "ja" -> SpeechPhrases("距離", "所要時間", "到着予定時刻", "交通状況")
                "ko" -> SpeechPhrases("거리", "이동 시간", "도착 예정 시간", "교통 상황")
                "fr" -> SpeechPhrases("Distance", "Durée du trajet", "Arrivée estimée à", "Circulation")
                "de" -> SpeechPhrases("Entfernung", "Fahrzeit", "Ankunft voraussichtlich", "Verkehr")
                "es" -> SpeechPhrases("Distancia", "Tiempo de viaje", "Llegada estimada", "Tráfico")
                "it" -> SpeechPhrases("Distanza", "Tempo di viaggio", "Arrivo previsto", "Traffico")
                "pt" -> SpeechPhrases("Distância", "Tempo de viagem", "Chegada prevista", "Trânsito")
                "ru" -> SpeechPhrases("Расстояние", "Время в пути", "Прибытие в", "Дорожная обстановка")
                "in" -> SpeechPhrases("Jarak", "Waktu perjalanan", "Perkiraan tiba", "Lalu lintas")
                "vi" -> SpeechPhrases("Khoảng cách", "Thời gian di chuyển", "Dự kiến đến lúc", "Giao thông")
                else -> SpeechPhrases("Distance", "Travel time", "Estimated arrival", "Traffic")
            }
        }
    }

    private const val NAVIGATION_DESTINATION_TAG = 18
    private const val DESTINATION_TITLE_TAG = 10
    private const val DESTINATION_ADDRESS_TAG = 18
    private const val DESTINATION_DISTANCE_TAG = 26
    private const val DESTINATION_ARRIVAL_TIMESTAMP_TAG = 34
    private const val DESTINATION_TRAFFIC_TAG = 56
    private const val DESTINATION_TRAVEL_TIME_TAG = 66
    private const val DESTINATION_ARRIVAL_TEXT_TAG = 74
    private const val DISTANCE_METERS_TAG = 8
    private const val DISTANCE_DISPLAY_VALUE_TAG = 18
    private const val DISTANCE_DISPLAY_UNITS_TAG = 24
    private const val TIMESTAMP_SECONDS_TAG = 8
}
