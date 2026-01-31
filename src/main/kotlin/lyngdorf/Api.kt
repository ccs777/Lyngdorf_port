package lyngdorf

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import java.util.logging.Level
import java.util.logging.Logger

class LyngdorfApi(
    private val host: String,
    private val model: LyngdorfModel,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    private val logger = Logger.getLogger("lyngdorf")
    private val connectMutex = Mutex()
    private val connectionEnabled = AtomicBoolean(false)

    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private var readerJob: Job? = null
    private var monitorJob: Job? = null
    private var reconnectJob: Job? = null

    private var lastMessageTimeMillis: Long = -1L

    private val callbacks = mutableMapOf<String, MutableList<(String, String) -> Unit>>()
    private val notificationCallbacks = mutableListOf<() -> Unit>()

    suspend fun connect() {
        if (connectionEnabled.get()) {
            return
        }
        connectionEnabled.set(true)
        try {
            establishConnection()
        } catch (err: Exception) {
            connectionEnabled.set(false)
            throw err
        }
    }

    suspend fun disconnect() {
        connectMutex.withLock {
            connectionEnabled.set(false)
            reconnectJob?.cancel()
            reconnectJob = null
            stopMonitor()
            readerJob?.cancel()
            readerJob = null
            closeSocket()
        }
    }

    fun registerCallback(command: String, callback: (String, String) -> Unit) {
        val list = callbacks.getOrPut(command) { mutableListOf() }
        list.add(callback)
    }

    fun registerNotificationCallback(callback: () -> Unit) {
        notificationCallbacks.add(callback)
    }

    fun unregisterNotificationCallback(callback: () -> Unit) {
        notificationCallbacks.remove(callback)
    }

    internal fun handleIncomingMessageForTest(message: String) {
        lastMessageTimeMillis = System.currentTimeMillis()
        val parsed = parseMessage(message, model) ?: return
        runCallbacks(parsed.command, parsed.param1, parsed.param2)
        notifyNotificationCallbacks()
    }

    fun powerOn(enabled: Boolean) {
        if (enabled) {
            writeCommand(model.lookupCommand(Msg.POWER_ON))
        } else {
            writeCommand(model.lookupCommand(Msg.POWER_OFF))
        }
    }

    fun zoneBPowerOn(enabled: Boolean) {
        if (enabled) {
            writeCommand(model.lookupCommand(Msg.ZONE_B_POWER_ON))
        } else {
            writeCommand(model.lookupCommand(Msg.ZONE_B_POWER_OFF))
        }
    }

    fun muteEnabled(mute: Boolean) {
        if (mute) {
            writeCommand(model.lookupCommand(Msg.MUTE_ON))
        } else {
            writeCommand(model.lookupCommand(Msg.MUTE_OFF))
        }
    }

    fun zoneBMuteEnabled(mute: Boolean) {
        if (mute) {
            writeCommand(model.lookupCommand(Msg.ZONE_B_MUTE_ON))
        } else {
            writeCommand(model.lookupCommand(Msg.ZONE_B_MUTE_OFF))
        }
    }

    fun volumeUp() {
        writeCommand(model.lookupCommand(Msg.VOLUME) + "+")
    }

    fun volumeDown() {
        writeCommand(model.lookupCommand(Msg.VOLUME) + "-")
    }

    fun zoneBVolumeUp() {
        writeCommand(model.lookupCommand(Msg.ZONE_B_VOLUME) + "+")
    }

    fun zoneBVolumeDown() {
        writeCommand(model.lookupCommand(Msg.ZONE_B_VOLUME) + "-")
    }

    fun volume(volume: Double) {
        writeCommand("${model.lookupCommand(Msg.VOLUME)}(${(volume * 10.0).toInt()})")
    }

    fun zoneBVolume(volume: Double) {
        writeCommand("${model.lookupCommand(Msg.ZONE_B_VOLUME)}(${(volume * 10.0).toInt()})")
    }

    fun changeSource(source: Int) {
        writeCommand("${model.lookupCommand(Msg.SOURCE)}($source)")
    }

    fun changeZoneBSource(source: Int) {
        writeCommand("${model.lookupCommand(Msg.ZONE_B_SOURCE)}($source)")
    }

    fun changeSoundMode(soundMode: Int) {
        writeCommand("${model.lookupCommand(Msg.AUDIO_MODE)}($soundMode)")
    }

    fun changeHdmiMainOut(hdmiIndex: Int) {
        writeCommand("HDMIMAINOUT($hdmiIndex)")
    }

    fun changeRoomPerfectPosition(index: Int) {
        writeCommand("${model.lookupCommand(Msg.ROOM_PERFECT_POSITION)}($index)")
    }

    fun changeLipsync(lipsync: Int) {
        writeCommand("${model.lookupCommand(Msg.LIP_SYNC)}($lipsync)")
    }

    fun changeVoicing(voicing: Int) {
        writeCommand("${model.lookupCommand(Msg.ROOM_PERFECT_VOICING)}($voicing)")
    }

    fun changeTrimBass(trim: Double) {
        writeCommand("${model.lookupCommand(Msg.TRIM_BASS)}(${(trim * 10.0).toInt()})")
    }

    fun changeTrimCentre(trim: Double) {
        writeCommand("${model.lookupCommand(Msg.TRIM_CENTRE)}(${(trim * 10.0).toInt()})")
    }

    fun changeTrimHeight(trim: Double) {
        writeCommand("${model.lookupCommand(Msg.TRIM_HEIGHT)}(${(trim * 10.0).toInt()})")
    }

    fun changeTrimLfe(trim: Double) {
        writeCommand("${model.lookupCommand(Msg.TRIM_LFE)}(${(trim * 10.0).toInt()})")
    }

    fun changeTrimSurround(trim: Double) {
        writeCommand("${model.lookupCommand(Msg.TRIM_SURROUND)}(${(trim * 10.0).toInt()})")
    }

    fun changeTrimTreble(trim: Double) {
        writeCommand("${model.lookupCommand(Msg.TRIM_TREBLE_SET)}(${(trim * 10.0).toInt()})")
    }

    fun trimBassUp() {
        writeCommand(model.lookupCommand(Msg.TRIM_BASS) + "+")
    }

    fun trimBassDown() {
        writeCommand(model.lookupCommand(Msg.TRIM_BASS) + "-")
    }

    fun trimCentreUp() {
        writeCommand(model.lookupCommand(Msg.TRIM_CENTRE) + "+")
    }

    fun trimCentreDown() {
        writeCommand(model.lookupCommand(Msg.TRIM_CENTRE) + "-")
    }

    fun trimHeightUp() {
        writeCommand(model.lookupCommand(Msg.TRIM_HEIGHT) + "+")
    }

    fun trimHeightDown() {
        writeCommand(model.lookupCommand(Msg.TRIM_HEIGHT) + "-")
    }

    fun trimLfeUp() {
        writeCommand(model.lookupCommand(Msg.TRIM_LFE) + "+")
    }

    fun trimLfeDown() {
        writeCommand(model.lookupCommand(Msg.TRIM_LFE) + "-")
    }

    fun trimSurroundUp() {
        writeCommand(model.lookupCommand(Msg.TRIM_SURROUND) + "+")
    }

    fun trimSurroundDown() {
        writeCommand(model.lookupCommand(Msg.TRIM_SURROUND) + "-")
    }

    fun trimTrebleUp() {
        writeCommand(model.lookupCommand(Msg.TRIM_TREBLE_SET) + "+")
    }

    fun trimTrebleDown() {
        writeCommand(model.lookupCommand(Msg.TRIM_TREBLE_SET) + "-")
    }

    val connected: Boolean
        get() = connectionEnabled.get()

    val healthy: Boolean
        get() = socket?.isConnected == true && socket?.isClosed == false

    private suspend fun establishConnection() {
        connectMutex.withLock {
            if (socket != null) {
                return
            }
            logger.fine("$host: establishing connection")
            try {
                withTimeout(2000) {
                    val newSocket = withContext(Dispatchers.IO) { Socket(host, DEFAULT_LYNGDORF_PORT) }
                    socket = newSocket
                    writer = BufferedWriter(OutputStreamWriter(newSocket.getOutputStream(), Charsets.UTF_8))
                    startReader(newSocket)
                    lastMessageTimeMillis = System.currentTimeMillis()
                    startMonitor()
                    writeSetup()
                }
            } catch (err: Exception) {
                closeSocket()
                logger.log(Level.WARNING, "$host: connection failed", err)
                throw err
            }
        }
    }

    private fun startReader(socket: Socket) {
        readerJob?.cancel()
        readerJob = scope.launch {
            val input = socket.getInputStream()
            val buffer = ByteArray(1024)
            val sb = StringBuilder()
            try {
                while (isActive) {
                    val read = input.read(buffer)
                    if (read <= 0) {
                        break
                    }
                    for (i in 0 until read) {
                        val b = buffer[i]
                        if (b == '\r'.code.toByte()) {
                            val line = sb.toString()
                            sb.setLength(0)
                            processEvent(line)
                        } else {
                            sb.append(b.toInt().toChar())
                        }
                    }
                }
            } catch (err: Exception) {
                logger.log(Level.FINE, "$host: reader error", err)
            } finally {
                handleDisconnected()
            }
        }
    }

    private fun startMonitor() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive) {
                delay(MONITOR_INTERVAL_SECONDS * 1000)
                val elapsed = System.currentTimeMillis() - lastMessageTimeMillis
                if (elapsed > MONITOR_INTERVAL_SECONDS * 4000) {
                    logger.info("$host: keep alive failed, reconnecting")
                    closeSocket()
                    handleDisconnected()
                    return@launch
                }
                if (elapsed > MONITOR_INTERVAL_SECONDS * 1000 && socket != null) {
                    writeCommand(model.lookupCommand(Msg.PING) + "?")
                }
            }
        }
    }

    private fun stopMonitor() {
        monitorJob?.cancel()
        monitorJob = null
    }

    private fun handleDisconnected() {
        stopMonitor()
        closeSocket()
        if (!connectionEnabled.get()) {
            return
        }
        if (reconnectJob?.isActive == true) {
            return
        }
        reconnectJob = scope.launch {
            var backoff = RECONNECT_BACKOFF
            while (connectionEnabled.get() && !healthy) {
                try {
                    establishConnection()
                    logger.info("$host: reconnected")
                    return@launch
                } catch (err: Exception) {
                    logger.log(Level.FINE, "$host: reconnect failed", err)
                }
                delay((backoff * 1000).toLong())
                backoff = minOf(RECONNECT_MAX_WAIT, backoff * RECONNECT_SCALE)
            }
        }
    }

    private fun writeSetup() {
        for (cmd in model.setupCommands) {
            writeCommand(cmd)
        }
    }

    private fun writeCommand(command: String) {
        val currentWriter = writer
        if (currentWriter == null) {
            logger.warning("$host: cannot send command before connection: $command")
            return
        }
        try {
            currentWriter.write("!$command\r")
            currentWriter.flush()
            logger.fine("$host send: '!$command'")
        } catch (err: Exception) {
            logger.log(Level.WARNING, "$host: write failed", err)
        }
    }

    private fun processEvent(message: String) {
        logger.fine("$host recv: '$message'")
        lastMessageTimeMillis = System.currentTimeMillis()
        val parsed = parseMessage(message, model) ?: return
        scope.launch {
            runCallbacks(parsed.command, parsed.param1, parsed.param2)
            notifyNotificationCallbacks()
        }
    }

    private fun runCallbacks(command: String, param1: String, param2: String) {
        val list = callbacks[command] ?: return
        for (callback in list) {
            try {
                callback(param1, param2)
            } catch (err: Exception) {
                logger.log(Level.WARNING, "$host: callback error for $command", err)
            }
        }
    }

    private fun notifyNotificationCallbacks() {
        for (callback in notificationCallbacks) {
            try {
                callback()
            } catch (err: Exception) {
                logger.log(Level.WARNING, "$host: notification callback error", err)
            }
        }
    }

    private fun closeSocket() {
        try {
            writer?.close()
        } catch (_: Exception) {
        }
        writer = null
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
    }
}
