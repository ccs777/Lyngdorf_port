package lyngdorf.tools

import lyngdorf.DEFAULT_LYNGDORF_PORT
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

private enum class FakeModel(val modelName: String) {
    MP60("mp-60"),
    TDAI1120("tdai-1120");

    companion object {
        fun fromArg(value: String?): FakeModel {
            return when (value?.lowercase()) {
                "tdai-1120", "tdai1120" -> TDAI1120
                else -> MP60
            }
        }
    }
}

private data class FakeConfig(
    val model: FakeModel,
    val port: Int
)

private data class FakeState(
    var volume: Int = 250,
    var zoneBVolume: Int = 200,
    var mute: Boolean = false,
    var zoneBMute: Boolean = false,
    var powerOn: Boolean = true,
    var zoneBPowerOn: Boolean = false,
    var trimTreble: Int = 0,
    var streamType: Int = 2,
    var zoneBStreamType: Int = 1,
    var sourceIndex: Int = 1,
    var zoneBSourceIndex: Int = 1
)

fun main(args: Array<String>) {
    val config = parseArgs(args)
    val executor = Executors.newCachedThreadPool()
    ServerSocket(config.port).use { server ->
        println("Fake Lyngdorf receiver listening on port ${config.port} (${config.model.modelName})")
        while (true) {
            val socket = server.accept()
            executor.execute { handleClient(socket, config) }
        }
    }
}

private fun parseArgs(args: Array<String>): FakeConfig {
    var model = FakeModel.MP60
    var port = DEFAULT_LYNGDORF_PORT
    for (arg in args) {
        when {
            arg.startsWith("--model=") -> model = FakeModel.fromArg(arg.substringAfter("="))
            arg.startsWith("--port=") -> port = arg.substringAfter("=").toIntOrNull() ?: port
        }
    }
    return FakeConfig(model, port)
}

private fun handleClient(socket: Socket, config: FakeConfig) {
    val state = FakeState()
    socket.use { sock ->
        val reader = sock.getInputStream().buffered()
        val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
        val sb = StringBuilder()
        while (true) {
            val byte = reader.read()
            if (byte == -1) {
                break
            }
            val ch = byte.toChar()
            if (ch == '\r') {
                val line = sb.toString().trim()
                sb.setLength(0)
                if (line.isNotEmpty()) {
                    handleCommand(line, writer, state, config)
                }
            } else if (ch != '\n') {
                sb.append(ch)
            }
        }
    }
}

private fun handleCommand(
    raw: String,
    writer: BufferedWriter,
    state: FakeState,
    config: FakeConfig
) {
    val trimmed = raw.trim().removePrefix("!")
    if (trimmed.isEmpty()) {
        return
    }
    val isQuery = trimmed.endsWith("?")
    val commandText = if (isQuery) trimmed.dropLast(1) else trimmed
    val start = commandText.indexOf('(')
    val end = commandText.indexOf(')')
    val command = if (start > 0 && end > start) commandText.substring(0, start) else commandText
    val param = if (start > 0 && end > start) commandText.substring(start + 1, end) else null

    if (isQuery) {
        respondToQuery(command, writer, state, config)
        return
    }

    when (command) {
        "VOL" -> param?.toIntOrNull()?.let { state.volume = it }
        "ZVOL" -> param?.toIntOrNull()?.let { state.zoneBVolume = it }
        "MUTEON" -> state.mute = true
        "MUTEOFF" -> state.mute = false
        "ZMUTEON" -> state.zoneBMute = true
        "ZMUTEOFF" -> state.zoneBMute = false
        "POWERONMAIN", "ON" -> state.powerOn = true
        "POWEROFFMAIN", "OFF" -> state.powerOn = false
        "POWERONZONE2" -> state.zoneBPowerOn = true
        "POWEROFFZONE2" -> state.zoneBPowerOn = false
        "TRIMTREB", "TREBLE" -> param?.toIntOrNull()?.let { state.trimTreble = it }
        "STREAMTYPE" -> param?.toIntOrNull()?.let { state.streamType = it }
        "ZSTREAMTYPE" -> param?.toIntOrNull()?.let { state.zoneBStreamType = it }
        "SRC" -> param?.toIntOrNull()?.let { state.sourceIndex = it }
        "ZSRC" -> param?.toIntOrNull()?.let { state.zoneBSourceIndex = it }
    }
}

private fun respondToQuery(
    command: String,
    writer: BufferedWriter,
    state: FakeState,
    config: FakeConfig
) {
    when (config.model) {
        FakeModel.MP60 -> respondMp60(command, writer, state)
        FakeModel.TDAI1120 -> respondTdai1120(command, writer, state)
    }
}

private fun respondMp60(command: String, writer: BufferedWriter, state: FakeState) {
    when (command) {
        "PING" -> send(writer, "!PONG")
        "DEVICE" -> send(writer, "!DEVICE(mp-60)")
        "POWER" -> send(writer, "!POWER(${bool(state.powerOn)})")
        "POWERZONE2" -> send(writer, "!POWERZONE2(${bool(state.zoneBPowerOn)})")
        "AUDMODEL" -> send(writer, "!AUDMODEL(0)")
        "SRCS" -> {
            send(writer, "!SRCCOUNT(2)")
            send(writer, "!SRC(1)\"HDMI 1\"")
            send(writer, "!SRC(2)\"USB\"")
        }
        "ZSRCS" -> {
            send(writer, "!ZSRCCOUNT(1)")
            send(writer, "!ZSRC(1)\"USB\"")
        }
        "RPFOCS" -> {
            send(writer, "!RPFOCCOUNT(2)")
            send(writer, "!RPFOC(1)\"Focus 1\"")
            send(writer, "!RPFOC(9)\"Global\"")
        }
        "RPVOIS" -> {
            send(writer, "!RPVOICOUNT(2)")
            send(writer, "!RPVOI(1)\"Neutral\"")
            send(writer, "!RPVOI(2)\"Action\"")
        }
        "AUDMODE" -> send(writer, "!AUDMODE(1)")
        "SRC" -> send(writer, "!SRC(${state.sourceIndex})\"HDMI 1\"")
        "ZSRC" -> send(writer, "!ZSRC(${state.zoneBSourceIndex})\"USB\"")
        "RPFOC" -> send(writer, "!RPFOC(1)\"Focus 1\"")
        "RPVOI" -> send(writer, "!RPVOI(1)\"Neutral\"")
        "VIDTYPE" -> send(writer, "!VIDTYPE(0)")
        "STREAMTYPE" -> send(writer, "!STREAMTYPE(${state.streamType})")
        "LIPSYNC" -> send(writer, "!LIPSYNC(0)")
        "ZSTREAMTYPE" -> send(writer, "!ZSTREAMTYPE(${state.zoneBStreamType})")
        "AUDIN" -> send(writer, "!AUDIN(1)")
        "VIDIN" -> send(writer, "!VIDIN(1)")
        "AUDTYPE" -> send(writer, "!AUDTYPE(PCM)")
        "VOL" -> send(writer, "!VOL(${state.volume})")
        "ZVOL" -> send(writer, "!ZVOL(${state.zoneBVolume})")
        "MUTE" -> send(writer, "!MUTE(${bool(state.mute)})")
        "ZMUTE" -> send(writer, "!ZMUTE(${bool(state.zoneBMute)})")
        "TRIMBASS" -> send(writer, "!TRIMBASS(0)")
        "TRIMCENTER" -> send(writer, "!TRIMCENTER(0)")
        "TRIMHEIGHT" -> send(writer, "!TRIMHEIGHT(0)")
        "TRIMLFE" -> send(writer, "!TRIMLFE(0)")
        "TRIMSURRS" -> send(writer, "!TRIMSURRS(0)")
        "TRIMTREB" -> send(writer, "!TRIMTREB(${state.trimTreble})")
    }
}

private fun respondTdai1120(command: String, writer: BufferedWriter, state: FakeState) {
    when (command) {
        "PING" -> send(writer, "!PONG")
        "DEVICE" -> send(writer, "!DEVICE(tdai-1120)")
        "PWR" -> send(writer, "!PWR(${bool(state.powerOn)})")
        "SRCLIST" -> {
            send(writer, "!SRCCOUNT(1)")
            send(writer, "!SRC(1)\"USB\"")
        }
        "RPLIST" -> {
            send(writer, "!RPCOUNT(1)")
            send(writer, "!RP(1)\"Focus 1\"")
        }
        "VOILIST" -> {
            send(writer, "!VOICOUNT(1)")
            send(writer, "!VOI(1)\"Neutral\"")
        }
        "SRC" -> send(writer, "!SRC(${state.sourceIndex})\"USB\"")
        "RP" -> send(writer, "!RP(1)\"Focus 1\"")
        "VOI" -> send(writer, "!VOI(1)\"Neutral\"")
        "STREAMTYPE" -> send(writer, "!STREAMTYPE(${state.streamType})")
        "VOL" -> send(writer, "!VOL(${state.volume})")
        "MUTE" -> send(writer, "!MUTE(${bool(state.mute)})")
        "BASS" -> send(writer, "!BASS(0)")
        "TREBLE" -> send(writer, "!TREBLE(${state.trimTreble})")
        "BAL" -> send(writer, "!BAL(0)")
    }
}

private fun send(writer: BufferedWriter, message: String) {
    writer.write(message)
    writer.write("\r")
    writer.flush()
}

private fun bool(value: Boolean): Int = if (value) 1 else 0
