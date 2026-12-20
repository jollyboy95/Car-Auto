# Factory Android Auto receivers

Use the phone home screen’s **Car compatibility** section while parked. The selection applies to the next connection, across all cars and both USB and wireless. Choose Compact again after testing.

* **Compact** omits launcher icons, preserving the H7 discovery request.
* **Small** sends only the 64 px icon.
* **Full** sends the upstream 64, 128 and 256 px icons.

These are Android Auto discovery variants. They keep the wireless phone ID, negotiated protocol version, TLS and development projection certificate unchanged. They cannot fix a missing USB accessory connection, Bluetooth pairing failure, authentication rejection or a receiver with no Android Auto support.

For each transport, record the make, model, year, head unit firmware, profile, protocol version, authentication status, discovery byte count, returned channels, selected video index and whether the display and touch work after reconnecting. Avoid sharing identifiers. If authentication succeeds but discovery stalls, try Small and then Full on separate connections. If only unsupported video formats are accepted, the app logs that limitation. No alternate video encoder is enabled.

**Older USB receiver** is off by default. Enable it and reconnect to prefer the accepted H.264 mode with the lowest pixel rate. An explicit valid debug override still takes priority. This can reduce image detail and frame rate. It has no effect on wireless or on units offering just one mode.
