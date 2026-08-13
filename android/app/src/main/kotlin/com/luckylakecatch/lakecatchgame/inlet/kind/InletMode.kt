package com.luckylakecatch.lakecatchgame.inlet.kind

enum class InletMode(val wire: String) {
    Web("web"),
    Native("native"),
    Pending("pending");

    companion object {
        fun fromWire(raw: String?): InletMode = when (raw) {
            "web" -> Web
            "native" -> Native
            else -> Pending
        }
    }
}
