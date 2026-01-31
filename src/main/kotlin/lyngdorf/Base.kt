package lyngdorf

class CountingNumberMap(count: Int = 0) {
    private val values = mutableMapOf<Int, String>()
    var count: Int = count
        private set

    fun isFull(): Boolean = count > 0 && values.size >= count

    fun countCallback(param1: String, ignored: String) {
        values.clear()
        count = param1.toIntOrNull() ?: 0
    }

    fun add(index: Int, value: String) {
        values[index] = value
    }

    val listOfValues: List<String>
        get() = values.toSortedMap().values.toList()

    fun lookupIndex(value: String): Int {
        return values.entries.firstOrNull { it.value == value }?.key ?: -1
    }
}
