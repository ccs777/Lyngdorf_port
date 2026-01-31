# Lyngdorf Kotlin Port

This folder contains a Kotlin/JVM port of the Lyngdorf receiver control logic (no UI).

## Structure
- `src/main/kotlin/lyngdorf/Const.kt` — constants, messages, model definitions
- `src/main/kotlin/lyngdorf/Api.kt` — socket protocol, reconnect/monitor logic
- `src/main/kotlin/lyngdorf/Device.kt` — receiver state + public API surface
- `src/main/kotlin/lyngdorf/Base.kt` — helpers
- `src/main/kotlin/lyngdorf/Exceptions.kt` — exception types

## Usage (Kotlin)

```kotlin
import kotlinx.coroutines.runBlocking
import lyngdorf.MP60Receiver

fun main() = runBlocking {
    val receiver = MP60Receiver("192.168.1.100")
    receiver.connect()
    receiver.setPowerOn(true)
    receiver.setVolume(-22.5)
    receiver.volumeUp()
    println(receiver.volume)
    receiver.disconnect()
}
```

## Build

```bash
./gradlew build
```

## Blind Integration Notes (No Device)
- State fields stay null until the receiver emits events; `connect()` triggers setup queries and those responses populate state.
- MP60 responds with `MUTE(0/1)`, `ZMUTE(0/1)`, and `TRIMTREB(...)`; callbacks are wired for these as well as the ON/OFF variants.
- Device discovery (`findReceiverModel`) uses 2s connect/read timeouts and returns null on failure.
- Port 84 is privileged on many systems. If the fake server cannot bind, run with elevated privileges or change `DEFAULT_LYNGDORF_PORT` for local testing.

## Fake Receiver (Local)

```bash
./gradlew runFakeReceiver -PfakeReceiverArgs="--model=mp-60 --port=84"
```

Options:
- `--model=mp-60` (default) or `--model=tdai-1120`
- `--port=84`

## Tests

```bash
./gradlew test
```

If you want an Android library module instead of JVM, I can convert the Gradle setup to the Android plugin.
# Lyngdorf_port
