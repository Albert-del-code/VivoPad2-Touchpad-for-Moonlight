# Security and scope

- This project is for a tablet and host you own or are authorized to use. USB debugging requires deliberate authorization from the device owner.
- The native reader runs as Android's ADB shell UID rather than root. Only the known exact multitouch device is opened read-only. No EVIOCGRAB, keyboard event recording, touch injection, system driver replacement, or changes to SELinux/firewall are performed.
- A loopback-only TCP connection uses an app-generated random per-install token. The reader processes touchpad contacts and the physical mouse button only. No network-facing input listener, cloud telemetry, key text, or remote host credentials are added. Normal upstream Moonlight behavior is unchanged.
- The token exchange is meant to avoid accidental/unauthorized clients on the local loopback; it is not a hardened security boundary against malicious apps or a compromised Android shell. Do not run it on an untrusted tablet or expose this port through forwarding. Stop the reader when no longer needed.
- The foreground streaming activity resets on focus loss and disconnect; raw cursor/wheel commands are not sent to the host in the background.
- The private debug builds and logs have intentionally been excluded from this repo. Do not publish signing material, the app authentication file, pairing data, full logcat output, or identifying network details. The public adapter removes verbose fallback MotionEvent logging.
- When reporting a security issue, provide a minimal sanitized reproduction and version. Do not include private traces or credentials.
