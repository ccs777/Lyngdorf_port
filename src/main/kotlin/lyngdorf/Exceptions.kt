package lyngdorf

open class LyngdorfError(message: String) : Exception(message)

class LyngdorfInvalidValueError(message: String) : LyngdorfError(message)
