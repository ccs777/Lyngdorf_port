package lyngdorf

internal data class ParsedMessage(
    val command: String,
    val param1: String,
    val param2: String
)

internal fun parseMessage(message: String, model: LyngdorfModel): ParsedMessage? {
    if (!message.startsWith("!")) {
        return null
    }
    var cmd = ""
    var first = ""
    var second = ""
    val trimmed = message.substring(1)
    val start = trimmed.indexOf('(')
    val end = trimmed.indexOf(')')
    if (start > 0 && end > start) {
        cmd = trimmed.substring(0, start)
        first = trimmed.substring(start + 1, end)
        second = trimmed.substring(end + 1)
    } else {
        cmd = trimmed
    }
    if (cmd == model.lookupCommand(Msg.PONG)) {
        return null
    }
    if (second.length >= 2 && second.startsWith('"') && second.endsWith('"')) {
        second = second.substring(1, second.length - 1)
    }
    return ParsedMessage(cmd, first, second)
}
