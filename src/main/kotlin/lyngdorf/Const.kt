package lyngdorf

import java.util.EnumMap

const val DEFAULT_LYNGDORF_PORT = 84
const val RECONNECT_BACKOFF = 0.5
const val RECONNECT_SCALE = 2.5
const val RECONNECT_MAX_WAIT = 30.0
const val MONITOR_INTERVAL_SECONDS = 90L
const val DEVICE_QUERY_CONNECT_TIMEOUT_MS = 2000
const val DEVICE_QUERY_READ_TIMEOUT_MS = 2000

const val POWER_ON = "1"
const val POWER_OFF = "0"

val MP60_VIDEO_INPUTS = mapOf(
    0 to "None",
    1 to "HDMI 1",
    2 to "HDMI 2",
    3 to "HDMI 3",
    4 to "HDMI 4",
    5 to "HDMI 5",
    6 to "HDMI 6",
    7 to "HDMI 7",
    8 to "HDMI 8",
    9 to "Internal"
)

val MP60_VIDEO_OUTPUTS = mapOf(
    0 to "None",
    1 to "HDMI Out 1",
    2 to "HDMI Out 2",
    3 to "HDBT Out"
)

val MP60_AUDIO_INPUTS = mapOf(
    0 to "None",
    1 to "HDMI",
    3 to "Spdif 1 (Opt.)",
    4 to "Spdif 2 (Opt.)",
    5 to "Spdif 3 (Opt.)",
    6 to "Spdif 4 (Opt.)",
    7 to "Spdif 5 (AES)",
    8 to "Spdif 6 (Coax)",
    9 to "Spdif 7 (Coax)",
    10 to "Spdif 8 (Coax)",
    11 to "Internal Player",
    12 to "USB",
    20 to "16-Channel (optional AES module)",
    21 to "16-Channel 2.0 (optional AES module)",
    22 to "16-Channel 5.1 (optional AES module)",
    23 to "16-Channel 7.1 (optional AES module)",
    24 to "Audio Return Channel",
    35 to "vTuner",
    36 to "TIDAL",
    37 to "Spotify",
    38 to "Airplay",
    39 to "Roon",
    40 to "DLNA",
    41 to "Storage",
    42 to "airable"
)

val MP60_ROOM_PERFECT_POSITIONS = mapOf(
    0 to "Bypass",
    1 to "Focus 1",
    2 to "Focus 2",
    3 to "Focus 3",
    4 to "Focus 4",
    9 to "Global"
)

val MP60_STREAM_TYPES = mapOf(
    0 to "None",
    1 to "vTuner",
    2 to "Spotify",
    3 to "AirPlay",
    4 to "UPnP",
    5 to "Storage",
    6 to "Roon ready",
    7 to "Unknown"
)

val TDAI1120_STREAM_TYPES = mapOf(
    0 to "None",
    1 to "vTuner",
    2 to "Spotify",
    3 to "AirPlay",
    4 to "uPnP",
    5 to "USB File",
    6 to "Roon Ready",
    7 to "Bluetooth",
    8 to "GoogleCast",
    9 to "Unknown"
)

val TDAI1120_ROOM_PERFECT_POSITIONS = mapOf(
    0 to "Bypass",
    1 to "Focus 1",
    2 to "Focus 2",
    3 to "Focus 3",
    4 to "Focus 4",
    5 to "Focus 5",
    6 to "Focus 6",
    7 to "Focus 7",
    8 to "Focus 8",
    9 to "Global"
)

enum class Msg {
    DEVICE,
    VERBOSE,
    PING,
    PONG,
    POWER,
    POWER_ON,
    POWER_OFF,
    VOLUME,
    MUTE,
    MUTE_ON,
    MUTE_OFF,
    SOURCES_COUNT,
    SOURCE,
    ZONE_B_POWER,
    ZONE_B_POWER_ON,
    ZONE_B_POWER_OFF,
    ZONE_B_VOLUME,
    ZONE_B_MUTE,
    ZONE_B_MUTE_ON,
    ZONE_B_MUTE_OFF,
    ZONE_B_SOURCES_COUNT,
    ZONE_B_SOURCE,
    AUDIO_IN,
    ZONE_B_AUDIO_IN,
    VIDEO_IN,
    STREAM_TYPE,
    ZONE_B_STREAM_TYPE,
    VIDEO_TYPE,
    AUDIO_TYPE,
    AUDIO_MODES_COUNT,
    AUDIO_MODE,
    ROOM_PERFECT_POSITIONS_COUNT,
    ROOM_PERFECT_POSITION,
    ROOM_PERFECT_VOICINGS_COUNT,
    ROOM_PERFECT_VOICING,
    LIP_SYNC,
    LIP_SYNC_MIN_MAX,
    TRIM_BASS,
    TRIM_CENTRE,
    TRIM_HEIGHT,
    TRIM_LFE,
    TRIM_SURROUND,
    TRIM_TREBLE,
    TRIM_TREBLE_SET
}

private val MP60_MESSAGES: Map<Msg, String> = EnumMap<Msg, String>(Msg::class.java).apply {
    put(Msg.DEVICE, "DEVICE")
    put(Msg.VERBOSE, "VERB")
    put(Msg.PING, "PING")
    put(Msg.PONG, "PONG")
    put(Msg.POWER, "POWER")
    put(Msg.POWER_ON, "POWERONMAIN")
    put(Msg.POWER_OFF, "POWEROFFMAIN")
    put(Msg.VOLUME, "VOL")
    put(Msg.MUTE, "MUTE")
    put(Msg.MUTE_ON, "MUTEON")
    put(Msg.MUTE_OFF, "MUTEOFF")
    put(Msg.SOURCES_COUNT, "SRCCOUNT")
    put(Msg.SOURCE, "SRC")
    put(Msg.AUDIO_IN, "AUDIN")
    put(Msg.STREAM_TYPE, "STREAMTYPE")
    put(Msg.VIDEO_IN, "VIDIN")
    put(Msg.AUDIO_MODES_COUNT, "AUDMODECOUNT")
    put(Msg.AUDIO_MODE, "AUDMODE")
    put(Msg.AUDIO_TYPE, "AUDTYPE")
    put(Msg.VIDEO_TYPE, "VIDTYPE")
    put(Msg.ROOM_PERFECT_POSITIONS_COUNT, "RPFOCCOUNT")
    put(Msg.ROOM_PERFECT_POSITION, "RPFOC")
    put(Msg.ROOM_PERFECT_VOICINGS_COUNT, "RPVOICOUNT")
    put(Msg.ROOM_PERFECT_VOICING, "RPVOI")
    put(Msg.LIP_SYNC, "LIPSYNC")
    put(Msg.LIP_SYNC_MIN_MAX, "LIPSYNCRANGE")
    put(Msg.ZONE_B_POWER, "POWERZONE2")
    put(Msg.ZONE_B_POWER_ON, "POWERONZONE2")
    put(Msg.ZONE_B_POWER_OFF, "POWEROFFZONE2")
    put(Msg.ZONE_B_VOLUME, "ZVOL")
    put(Msg.ZONE_B_MUTE, "ZMUTE")
    put(Msg.ZONE_B_MUTE_ON, "ZMUTEON")
    put(Msg.ZONE_B_MUTE_OFF, "ZMUTEOFF")
    put(Msg.ZONE_B_SOURCES_COUNT, "ZSRCCOUNT")
    put(Msg.ZONE_B_SOURCE, "ZSRC")
    put(Msg.ZONE_B_AUDIO_IN, "ZAUDIN")
    put(Msg.ZONE_B_STREAM_TYPE, "ZSTREAMTYPE")
    put(Msg.TRIM_BASS, "TRIMBASS")
    put(Msg.TRIM_CENTRE, "TRIMCENTER")
    put(Msg.TRIM_HEIGHT, "TRIMHEIGHT")
    put(Msg.TRIM_LFE, "TRIMLFE")
    put(Msg.TRIM_SURROUND, "TRIMSURRS")
    put(Msg.TRIM_TREBLE, "TRIMTREBLE")
    put(Msg.TRIM_TREBLE_SET, "TRIMTREB")
}

private val TDAI1120_MESSAGES: Map<Msg, String> = EnumMap<Msg, String>(Msg::class.java).apply {
    put(Msg.DEVICE, "DEVICE")
    put(Msg.VERBOSE, "VERB")
    put(Msg.PING, "PING")
    put(Msg.PONG, "PONG")
    put(Msg.POWER, "PWR")
    put(Msg.POWER_ON, "ON")
    put(Msg.POWER_OFF, "OFF")
    put(Msg.VOLUME, "VOL")
    put(Msg.MUTE, "MUTE")
    put(Msg.MUTE_ON, "MUTEON")
    put(Msg.MUTE_OFF, "MUTEOFF")
    put(Msg.SOURCES_COUNT, "SRCCOUNT")
    put(Msg.SOURCE, "SRC")
    put(Msg.STREAM_TYPE, "STREAMTYPE")
    put(Msg.ROOM_PERFECT_POSITIONS_COUNT, "RPCOUNT")
    put(Msg.ROOM_PERFECT_POSITION, "RP")
    put(Msg.ROOM_PERFECT_VOICINGS_COUNT, "VOICOUNT")
    put(Msg.ROOM_PERFECT_VOICING, "VOI")
    put(Msg.TRIM_BASS, "BASS")
    put(Msg.TRIM_TREBLE, "TREBLE")
}

val MP60_SETUP_MESSAGES = listOf(
    "VERB(1)",
    "DEVICE?",
    "POWER?",
    "POWERZONE2?",
    "AUDMODEL?",
    "SRCS?",
    "ZSRCS?",
    "RPFOCS?",
    "RPVOIS?",
    "AUDMODE?",
    "SRC?",
    "ZSRC?",
    "RPFOC?",
    "RPVOI?",
    "VIDTYPE?",
    "STREAMTYPE?",
    "LIPSYNC?",
    "ZSTREAMTYPE?",
    "AUDIN?",
    "VIDIN?",
    "AUDTYPE?",
    "VOL?",
    "ZVOL?",
    "MUTE?",
    "ZMUTE?",
    "TRIMBASS?",
    "TRIMCENTER?",
    "TRIMHEIGHT?",
    "TRIMLFE?",
    "TRIMSURRS?",
    "TRIMTREB?"
)

val TDAI1120_SETUP_MESSAGES = listOf(
    "VERB(1)",
    "DEVICE?",
    "PWR?",
    "SRCLIST?",
    "RPLIST?",
    "VOILIST?",
    "SRC?",
    "RP?",
    "VOI?",
    "STREAMTYPE?",
    "VOL?",
    "MUTE?",
    "BASS?",
    "TREBLE?",
    "BAL?"
)

enum class LyngdorfModel(
    val model: String,
    val manufacturer: String,
    private val commands: Map<Msg, String>,
    val setupCommands: List<String>
) {
    MP_60("mp-60", "Lyngdorf", MP60_MESSAGES, MP60_SETUP_MESSAGES),
    TDAI_1120("tdai-1120", "Lyngdorf", TDAI1120_MESSAGES, TDAI1120_SETUP_MESSAGES);

    fun lookupCommand(key: Msg): String {
        return commands[key] ?: error("Command not supported for $name: $key")
    }
}
