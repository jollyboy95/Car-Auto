# Factory Android Auto receivers

**Automatic** is on by default. Leave it on and connect while parked. New receivers start with Compact. After successful authentication, a discovery timeout (10 seconds) or unexplained connection drop queues the next discovery profile for the next session. An accepted video stream with three acknowledgements saves the current choice. A stalled USB stream tries a lower pixel rate first. Late success takes precedence over a timeout. The app does not force a disconnect. If the car does not retry automatically, reconnect it.

Wireless uses the paired device address. USB uses accessory details, the serial when provided and the receiver certificate fingerprint when available. Only a hashed lookup key and settings are stored on the phone. Identical receivers without unique identifiers can share settings. USB and wireless learn separately. Acknowledgements indicate receipt, not a guarantee the picture looks correct.

Turn Automatic off for manual testing. Manual choices apply to all cars until Automatic is turned on again. They do not overwrite learned settings.

* **Compact** omits launcher icons, preserving the H7 discovery request.
* **Small** sends only the 64 px icon.
* **Full** sends the upstream 64, 128 and 256 px icons.

These are Android Auto discovery variants. They keep the wireless phone ID, negotiated protocol version, TLS and development projection certificate unchanged. They cannot fix a missing USB accessory connection, Bluetooth pairing failure, authentication rejection or a receiver with no Android Auto support.

For each transport, record the make, model, year, head unit firmware, profile, protocol version, authentication status, discovery byte count, returned channels, selected video index and whether the display and touch work after reconnecting. Avoid sharing identifiers. If authentication succeeds but discovery stalls, try Small and then Full on separate connections. If only unsupported video formats are accepted, the app logs that limitation. No alternate video encoder is enabled.

**Older USB receiver** is off by default. Enable it and reconnect to prefer the accepted H.264 mode with the lowest pixel rate. An explicit valid debug override still takes priority. This can reduce image detail and frame rate. It has no effect on wireless or on units offering just one mode.
