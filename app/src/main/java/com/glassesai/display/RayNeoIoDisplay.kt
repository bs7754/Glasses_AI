package com.glassesai.display

/**
 * RayNeo iO adapter: not implemented yet.
 *
 * RayNeo has not published a developer SDK for the iO. The plan is to capture the Bluetooth
 * traffic between RayNeo's official app and the glasses (Android "Bluetooth HCI snoop log"),
 * work out how text is sent, and implement [showPage] over Bluetooth LE here.
 * Until then this reports itself as not ready and the app uses the phone preview only.
 */
class RayNeoIoDisplay : GlassesDisplay {
    override val name = "RayNeo iO"
    override fun status() = "not connected yet (adapter still being built)"
    override fun isReady() = false
    override fun showPage(lines: List<String>, pageIndex: Int, pageCount: Int) { /* TODO: BLE */ }
    override fun clear() { /* TODO: BLE */ }
}
