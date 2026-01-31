package lyngdorf

import kotlinx.coroutines.CoroutineScope
import java.net.InetSocketAddress
import java.util.logging.Logger

fun convertDecibel(value: String): Double = value.toDouble() / 10.0

open class Receiver(
    val host: String,
    val model: LyngdorfModel,
    scope: CoroutineScope? = null
) {
    private val logger = Logger.getLogger("lyngdorf")
    private val api: LyngdorfApi = LyngdorfApi(host, model, scope ?: defaultScope())

    private var streamTypes: Map<Int, String> = emptyMap()
    private var audioInputs: Map<Int, String> = emptyMap()
    private var videoInputs: Map<Int, String> = emptyMap()

    private val notificationCallbacks = mutableListOf<() -> Unit>()
    private var callbacksRegistered = false

    private var nameValue: String? = null
    private var volumeValue: Double? = null
    private var zoneBVolumeValue: Double? = null
    private var muteEnabledValue: Boolean? = null
    private var zoneBMuteEnabledValue: Boolean? = null
    private val sources = CountingNumberMap()
    private var sourceValue: String? = null
    private val zoneBSources = CountingNumberMap()
    private var zoneBSourceValue: String? = null
    private val soundModes = CountingNumberMap()
    private var soundModeValue: String? = null
    private var audioInputValue: String? = null
    private var zoneBAudioInputValue: String? = null
    private var videoInputValue: String? = null
    private var audioInfoValue: String? = null
    private var videoInfoValue: String? = null
    private var streamingSourceValue: String? = null
    private var zoneBStreamingSourceValue: String? = null
    private var powerOnValue: Boolean? = null
    private var zoneBPowerOnValue: Boolean? = null

    private var trimBassValue: Double? = null
    private var trimCentreValue: Double? = null
    private var trimHeightValue: Double? = null
    private var trimLfeValue: Double? = null
    private var trimSurroundValue: Double? = null
    private var trimTrebleValue: Double? = null

    private val roomPerfectPositions = CountingNumberMap()
    private var roomPerfectPositionValue: String? = null
    private val voicings = CountingNumberMap()
    private var voicingValue: String? = null
    private var lipsyncValue: Int? = null

    suspend fun connect() {
        registerCallbacks()
        api.connect()
    }

    internal fun initializeForTest() {
        registerCallbacks()
    }

    internal fun handleIncomingMessage(message: String) {
        api.handleIncomingMessageForTest(message)
    }

    private fun registerCallbacks() {
        if (callbacksRegistered) {
            return
        }
        callbacksRegistered = true
        // Basics
        api.registerCallback(model.lookupCommand(Msg.DEVICE), ::nameCallback)

        // Volumes and Mutes
        api.registerCallback(model.lookupCommand(Msg.VOLUME), ::volumeCallback)
        api.registerCallback(model.lookupCommand(Msg.ZONE_B_VOLUME), ::zoneBVolumeCallback)
        api.registerCallback(model.lookupCommand(Msg.MUTE_ON), ::muteOnCallback)
        api.registerCallback(model.lookupCommand(Msg.MUTE_OFF), ::muteOffCallback)
        api.registerCallback(model.lookupCommand(Msg.MUTE), ::muteCallback)
        api.registerCallback(model.lookupCommand(Msg.ZONE_B_MUTE_ON), ::zoneBMuteOnCallback)
        api.registerCallback(model.lookupCommand(Msg.ZONE_B_MUTE_OFF), ::zoneBMuteOffCallback)
        if (model == LyngdorfModel.MP_60) {
            api.registerCallback(model.lookupCommand(Msg.ZONE_B_MUTE), ::zoneBMuteCallback)
        }

        // Sources
        api.registerCallback(model.lookupCommand(Msg.SOURCES_COUNT), sources::countCallback)
        api.registerCallback(model.lookupCommand(Msg.SOURCE), ::sourceCallback)
        api.registerCallback(model.lookupCommand(Msg.ZONE_B_SOURCES_COUNT), zoneBSources::countCallback)
        api.registerCallback(model.lookupCommand(Msg.ZONE_B_SOURCE), ::zoneBSourceCallback)
        api.registerCallback(model.lookupCommand(Msg.AUDIO_IN), ::audioInputCallback)
        api.registerCallback(model.lookupCommand(Msg.ZONE_B_AUDIO_IN), ::zoneBAudioInputCallback)
        api.registerCallback(model.lookupCommand(Msg.VIDEO_IN), ::videoInputCallback)
        api.registerCallback(model.lookupCommand(Msg.STREAM_TYPE), ::streamTypeCallback)
        api.registerCallback(model.lookupCommand(Msg.ZONE_B_STREAM_TYPE), ::zoneBStreamTypeCallback)
        api.registerCallback(model.lookupCommand(Msg.VIDEO_TYPE), ::videoInfoCallback)
        api.registerCallback(model.lookupCommand(Msg.AUDIO_TYPE), ::audioInfoCallback)

        api.registerCallback(model.lookupCommand(Msg.AUDIO_MODES_COUNT), soundModes::countCallback)
        api.registerCallback(model.lookupCommand(Msg.AUDIO_MODE), ::soundModeCallback)

        // Power
        api.registerCallback(model.lookupCommand(Msg.POWER), ::powerCallback)
        api.registerCallback(model.lookupCommand(Msg.ZONE_B_POWER), ::zoneBPowerCallback)

        // Audio tuning
        api.registerCallback(model.lookupCommand(Msg.ROOM_PERFECT_POSITIONS_COUNT), roomPerfectPositions::countCallback)
        api.registerCallback(model.lookupCommand(Msg.ROOM_PERFECT_POSITION), ::roomPerfectPositionCallback)
        api.registerCallback(model.lookupCommand(Msg.ROOM_PERFECT_VOICINGS_COUNT), voicings::countCallback)
        api.registerCallback(model.lookupCommand(Msg.ROOM_PERFECT_VOICING), ::voicingCallback)
        api.registerCallback(model.lookupCommand(Msg.LIP_SYNC), ::lipsyncCallback)

        // Trim
        api.registerCallback(model.lookupCommand(Msg.TRIM_BASS), ::trimBassCallback)
        api.registerCallback(model.lookupCommand(Msg.TRIM_CENTRE), ::trimCentreCallback)
        api.registerCallback(model.lookupCommand(Msg.TRIM_HEIGHT), ::trimHeightCallback)
        api.registerCallback(model.lookupCommand(Msg.TRIM_LFE), ::trimLfeCallback)
        api.registerCallback(model.lookupCommand(Msg.TRIM_SURROUND), ::trimSurroundCallback)
        api.registerCallback(model.lookupCommand(Msg.TRIM_TREBLE), ::trimTrebleCallback)
        if (model == LyngdorfModel.MP_60) {
            api.registerCallback(model.lookupCommand(Msg.TRIM_TREBLE_SET), ::trimTrebleCallback)
        }
    }

    suspend fun disconnect() {
        api.disconnect()
    }

    fun registerNotificationCallback(callback: () -> Unit) {
        notificationCallbacks.add(callback)
    }

    fun unregisterNotificationCallback(callback: () -> Unit) {
        notificationCallbacks.remove(callback)
    }

    private fun notifyNotificationCallbacks() {
        for (callback in notificationCallbacks) {
            try {
                callback()
            } catch (err: Exception) {
                logger.warning("Notification callback failed: ${err.message}")
            }
        }
    }

    private fun nameCallback(param1: String, param2: String) {
        nameValue = param1
    }

    val name: String?
        get() = nameValue

    val volume: Double?
        get() = volumeValue

    fun setVolume(value: Double) {
        api.volume(value)
    }

    val zoneBVolume: Double?
        get() = zoneBVolumeValue

    fun setZoneBVolume(value: Double) {
        api.zoneBVolume(value)
    }

    fun volumeUp() = api.volumeUp()

    fun volumeDown() = api.volumeDown()

    fun zoneBVolumeUp() = api.zoneBVolumeUp()

    fun zoneBVolumeDown() = api.zoneBVolumeDown()

    val muteEnabled: Boolean?
        get() = muteEnabledValue

    fun setMuteEnabled(enabled: Boolean) {
        api.muteEnabled(enabled)
    }

    val zoneBMuteEnabled: Boolean?
        get() = zoneBMuteEnabledValue

    fun setZoneBMuteEnabled(enabled: Boolean) {
        api.zoneBMuteEnabled(enabled)
    }

    val source: String?
        get() = sourceValue

    fun setSource(source: String) {
        val index = sources.lookupIndex(source)
        if (index > -1) {
            api.changeSource(index)
        } else {
            throw LyngdorfInvalidValueError("$source is not a valid source name")
        }
    }

    val availableSources: List<String>
        get() = sources.listOfValues

    val zoneBSource: String?
        get() = zoneBSourceValue

    fun setZoneBSource(source: String) {
        val index = zoneBSources.lookupIndex(source)
        if (index > -1) {
            api.changeZoneBSource(index)
        } else {
            throw LyngdorfInvalidValueError("$source is not a valid zone B source name")
        }
    }

    val zoneBAvailableSources: List<String>
        get() = zoneBSources.listOfValues

    val audioInput: String?
        get() = audioInputValue

    val zoneBAudioInput: String?
        get() = zoneBAudioInputValue

    val videoInput: String?
        get() = videoInputValue

    val audioInformation: String?
        get() = audioInfoValue

    val videoInformation: String?
        get() = videoInfoValue

    val streamingSource: String?
        get() = streamingSourceValue

    val zoneBStreamingSource: String?
        get() = zoneBStreamingSourceValue

    val soundMode: String?
        get() = soundModeValue

    fun setSoundMode(soundMode: String) {
        val index = soundModes.lookupIndex(soundMode)
        if (index > -1) {
            api.changeSoundMode(index)
        } else {
            throw LyngdorfInvalidValueError("$soundMode is not a valid sound mode name")
        }
    }

    val availableSoundModes: List<String>
        get() = soundModes.listOfValues

    val powerOn: Boolean?
        get() = powerOnValue

    fun setPowerOn(enabled: Boolean) {
        api.powerOn(enabled)
    }

    val zoneBPowerOn: Boolean?
        get() = zoneBPowerOnValue

    fun setZoneBPowerOn(enabled: Boolean) {
        api.zoneBPowerOn(enabled)
    }

    val availableRoomPerfectPositions: List<String>
        get() = roomPerfectPositions.listOfValues

    val roomPerfectPosition: String?
        get() = roomPerfectPositionValue

    fun setRoomPerfectPosition(position: String) {
        val index = roomPerfectPositions.lookupIndex(position)
        if (index > -1) {
            api.changeRoomPerfectPosition(index)
        } else {
            throw LyngdorfInvalidValueError("$position is not a valid room perfect position")
        }
    }

    val availableVoicings: List<String>
        get() = voicings.listOfValues

    val voicing: String?
        get() = voicingValue

    fun setVoicing(voicing: String) {
        val index = this.voicings.lookupIndex(voicing)
        if (index > -1) {
            api.changeVoicing(index)
        } else {
            throw LyngdorfInvalidValueError("$voicing is not a valid voicing name")
        }
    }

    val lipsync: Int?
        get() = lipsyncValue

    fun setLipsync(value: Int) {
        api.changeLipsync(value)
    }

    val trimBass: Double?
        get() = trimBassValue

    fun setTrimBass(value: Double) {
        api.changeTrimBass(value)
    }

    fun trimBassUp() = api.trimBassUp()

    fun trimBassDown() = api.trimBassDown()

    val trimCentre: Double?
        get() = trimCentreValue

    fun setTrimCentre(value: Double) {
        api.changeTrimCentre(value)
    }

    fun trimCentreUp() = api.trimCentreUp()

    fun trimCentreDown() = api.trimCentreDown()

    val trimHeight: Double?
        get() = trimHeightValue

    fun setTrimHeight(value: Double) {
        api.changeTrimHeight(value)
    }

    fun trimHeightUp() = api.trimHeightUp()

    fun trimHeightDown() = api.trimHeightDown()

    val trimLfe: Double?
        get() = trimLfeValue

    fun setTrimLfe(value: Double) {
        api.changeTrimLfe(value)
    }

    fun trimLfeUp() = api.trimLfeUp()

    fun trimLfeDown() = api.trimLfeDown()

    val trimSurround: Double?
        get() = trimSurroundValue

    fun setTrimSurround(value: Double) {
        api.changeTrimSurround(value)
    }

    fun trimSurroundUp() = api.trimSurroundUp()

    fun trimSurroundDown() = api.trimSurroundDown()

    val trimTreble: Double?
        get() = trimTrebleValue

    fun setTrimTreble(value: Double) {
        api.changeTrimTreble(value)
    }

    fun trimTrebleUp() = api.trimTrebleUp()

    fun trimTrebleDown() = api.trimTrebleDown()

    private fun volumeCallback(param1: String, ignored: String) {
        volumeValue = convertDecibel(param1)
        notifyNotificationCallbacks()
    }

    private fun zoneBVolumeCallback(param1: String, ignored: String) {
        zoneBVolumeValue = convertDecibel(param1)
        notifyNotificationCallbacks()
    }

    private fun muteOnCallback(param1: String, param2: String) {
        muteEnabledValue = true
        notifyNotificationCallbacks()
    }

    private fun muteOffCallback(param1: String, param2: String) {
        muteEnabledValue = false
        notifyNotificationCallbacks()
    }

    private fun muteCallback(param1: String, param2: String) {
        val value = param1.ifBlank { param2 }.trim()
        val parsed = value.toIntOrNull()
        if (parsed == null) {
            logger.warning("mute($value) is not a valid state")
            return
        }
        muteEnabledValue = parsed != 0
        notifyNotificationCallbacks()
    }

    private fun zoneBMuteOnCallback(param1: String, param2: String) {
        zoneBMuteEnabledValue = true
        notifyNotificationCallbacks()
    }

    private fun zoneBMuteOffCallback(param1: String, param2: String) {
        zoneBMuteEnabledValue = false
        notifyNotificationCallbacks()
    }

    private fun zoneBMuteCallback(param1: String, param2: String) {
        val value = param1.ifBlank { param2 }.trim()
        val parsed = value.toIntOrNull()
        if (parsed == null) {
            logger.warning("zone_b_mute($value) is not a valid state")
            return
        }
        zoneBMuteEnabledValue = parsed != 0
        notifyNotificationCallbacks()
    }

    private fun sourceCallback(param1: String, param2: String) {
        if (sources.isFull()) {
            sourceValue = param2
            notifyNotificationCallbacks()
        } else {
            sources.add(param1.toInt(), param2)
        }
    }

    private fun zoneBSourceCallback(param1: String, param2: String) {
        if (zoneBSources.isFull()) {
            zoneBSourceValue = param2
            notifyNotificationCallbacks()
        } else {
            zoneBSources.add(param1.toInt(), param2)
        }
    }

    private fun audioInputCallback(param1: String, param2: String) {
        val index = param1.toIntOrNull()
        audioInputValue = if (index != null && audioInputs.containsKey(index)) {
            audioInputs[index]
        } else {
            logger.warning("audio_input($param1) is not known, using fallback")
            "audio-$param1"
        }
        notifyNotificationCallbacks()
    }

    private fun zoneBAudioInputCallback(param1: String, param2: String) {
        val index = param1.toIntOrNull()
        zoneBAudioInputValue = if (index != null && audioInputs.containsKey(index)) {
            audioInputs[index]
        } else {
            logger.warning("zone_b_audio_input($param1) is not known, using fallback")
            "audio-$param1"
        }
        notifyNotificationCallbacks()
    }

    private fun videoInputCallback(param1: String, param2: String) {
        val index = param1.toIntOrNull()
        videoInputValue = if (index != null && videoInputs.containsKey(index)) {
            videoInputs[index]
        } else {
            logger.warning("video_input($param1) is not known, using fallback")
            "video-$param1"
        }
        notifyNotificationCallbacks()
    }

    private fun streamTypeCallback(param1: String, param2: String) {
        val index = param1.toIntOrNull()
        streamingSourceValue = if (index != null && streamTypes.containsKey(index)) {
            streamTypes[index]
        } else {
            logger.warning("stream_type($param1) is not known, using fallback")
            "stream-$param1"
        }
        notifyNotificationCallbacks()
    }

    private fun zoneBStreamTypeCallback(param1: String, param2: String) {
        val index = param1.toIntOrNull()
        zoneBStreamingSourceValue = if (index != null && streamTypes.containsKey(index)) {
            streamTypes[index]
        } else {
            logger.warning("zone_b_stream_type($param1) is not known, using fallback")
            "stream-$param1"
        }
        notifyNotificationCallbacks()
    }

    private fun audioInfoCallback(param1: String, param2: String) {
        audioInfoValue = param1
        notifyNotificationCallbacks()
    }

    private fun videoInfoCallback(param1: String, param2: String) {
        videoInfoValue = param1
        notifyNotificationCallbacks()
    }

    private fun soundModeCallback(param1: String, param2: String) {
        if (soundModes.isFull()) {
            soundModeValue = param2
            notifyNotificationCallbacks()
        } else {
            soundModes.add(param1.toInt(), param2)
        }
    }

    private fun powerCallback(param1: String, param2: String) {
        powerOnValue = POWER_ON == param1
        notifyNotificationCallbacks()
    }

    private fun zoneBPowerCallback(param1: String, param2: String) {
        zoneBPowerOnValue = POWER_ON == param1
        notifyNotificationCallbacks()
    }

    private fun roomPerfectPositionCallback(param1: String, param2: String) {
        if (roomPerfectPositions.isFull()) {
            roomPerfectPositionValue = param2
            notifyNotificationCallbacks()
        } else {
            roomPerfectPositions.add(param1.toInt(), param2)
        }
    }

    private fun voicingCallback(param1: String, param2: String) {
        if (voicings.isFull()) {
            voicingValue = param2
            notifyNotificationCallbacks()
        } else {
            voicings.add(param1.toInt(), param2)
        }
    }

    private fun lipsyncCallback(param1: String, param2: String) {
        lipsyncValue = param1.toIntOrNull()
        notifyNotificationCallbacks()
    }

    private fun trimBassCallback(param1: String, ignored: String) {
        trimBassValue = convertDecibel(param1)
        notifyNotificationCallbacks()
    }

    private fun trimCentreCallback(param1: String, ignored: String) {
        trimCentreValue = convertDecibel(param1)
        notifyNotificationCallbacks()
    }

    private fun trimHeightCallback(param1: String, ignored: String) {
        trimHeightValue = convertDecibel(param1)
        notifyNotificationCallbacks()
    }

    private fun trimLfeCallback(param1: String, ignored: String) {
        trimLfeValue = convertDecibel(param1)
        notifyNotificationCallbacks()
    }

    private fun trimSurroundCallback(param1: String, ignored: String) {
        trimSurroundValue = convertDecibel(param1)
        notifyNotificationCallbacks()
    }

    private fun trimTrebleCallback(param1: String, ignored: String) {
        trimTrebleValue = convertDecibel(param1)
        notifyNotificationCallbacks()
    }

    protected fun setInputMaps(
        audioInputs: Map<Int, String>,
        videoInputs: Map<Int, String>,
        streamTypes: Map<Int, String>
    ) {
        this.audioInputs = audioInputs
        this.videoInputs = videoInputs
        this.streamTypes = streamTypes
    }
}

class MP60Receiver(host: String, scope: CoroutineScope? = null) : Receiver(host, LyngdorfModel.MP_60, scope) {
    init {
        setInputMaps(MP60_AUDIO_INPUTS, MP60_VIDEO_INPUTS, MP60_STREAM_TYPES)
    }
}

class TDAI1120Receiver(host: String, scope: CoroutineScope? = null) : Receiver(host, LyngdorfModel.TDAI_1120, scope) {
    init {
        setInputMaps(emptyMap(), emptyMap(), TDAI1120_STREAM_TYPES)
    }
}

fun createReceiver(host: String, model: LyngdorfModel? = null, scope: CoroutineScope? = null): Receiver {
    val resolvedModel = model ?: findReceiverModel(host) ?: throw NotImplementedError("Unknown Receiver")
    return when (resolvedModel) {
        LyngdorfModel.MP_60 -> MP60Receiver(host, scope)
        LyngdorfModel.TDAI_1120 -> TDAI1120Receiver(host, scope)
    }
}

fun findReceiverModel(host: String): LyngdorfModel? {
    return try {
        SocketHelper.queryDevice(host)?.let { lookupReceiverModel(it) }
    } catch (_: Exception) {
        null
    }
}

fun lookupReceiverModel(modelName: String): LyngdorfModel? {
    for (model in LyngdorfModel.values()) {
        if (model.model.equals(modelName, ignoreCase = true)) {
            return model
        }
    }
    return null
}

private object SocketHelper {
    fun queryDevice(host: String): String? {
        val socket = java.net.Socket()
        socket.connect(
            InetSocketAddress(host, DEFAULT_LYNGDORF_PORT),
            DEVICE_QUERY_CONNECT_TIMEOUT_MS
        )
        socket.soTimeout = DEVICE_QUERY_READ_TIMEOUT_MS
        return socket.use { sock ->
            sock.getOutputStream().write("!DEVICE?\r".toByteArray(Charsets.UTF_8))
            val buffer = ByteArray(64)
            val read = sock.getInputStream().read(buffer)
            if (read <= 0) return null
            val message = String(buffer, 0, read, Charsets.UTF_8)
            val trimmed = message.trim().trimStart('!')
            val start = trimmed.indexOf('(')
            val end = trimmed.indexOf(')')
            if (start > 0 && end > start) {
                trimmed.substring(start + 1, end)
            } else {
                null
            }
        }
    }
}

private fun defaultScope(): CoroutineScope {
    return CoroutineScope(SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
}
