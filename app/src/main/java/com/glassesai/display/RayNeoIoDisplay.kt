package com.glassesai.display

/**
 * Direct RayNeo iO adapter (Bluetooth LE): not implemented yet.
 *
 * The frame format is decoded (see docs/rayneo-io-protocol.md): AA55 header, protobuf-wrapped
 * JSON, CRC-16/XMODEM, text on channel 0x13 as {"sid","state","text"}. Still missing: the text
 * "state" values and whether the glasses accept a second sender without the 0x10 handshake.
 * Until then replies reach the glasses through [NotificationDisplay].
 */
class RayNeoIoDisplay : GlassesDisplay {
    override val name = "RayNeo iO (direct Bluetooth)"
    override fun status() = "not built yet; using notifications instead"
    override fun isReady() = false
}
