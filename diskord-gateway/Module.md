# Module diskord-gateway

Resilient Kotlin Multiplatform WebSocket client for the Discord Gateway v10.

`GatewaySession` manages heartbeating (with jitter and zombie-connection detection), `IDENTIFY` / `RESUME` lifecycle, exponential backoff reconnection, resume URL fallback, and emits raw dispatch payloads in FIFO order to a hot `SharedFlow<GatewayDispatchEvent>` so consumers can lazily deserialize only the events they care about.

# Package com.jessecorbett.diskord.api.gateway

`GatewaySession` and `GatewayDispatchEvent` for connecting to the Discord Gateway, sending gateway commands (`setStatus`, `requestGuildMembers`, `requestSoundboardSounds`, `requestChannelInfo`), and collecting dispatch events.

# Package com.jessecorbett.diskord.util

Internal gateway diagnostic utilities (`toHexDump`, `StripBlankSWSEHeader`).
