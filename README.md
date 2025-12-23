# YoloApp

**Android Edge Client for Distributed Vision Inference**

---

## Overview

YoloApp is an **Android-based edge client** designed to work with the **YoLoServer** LAN inference system.

The app captures live camera frames using Android’s CameraX API, performs lightweight preprocessing and JPEG compression, and transmits frames over a local network (LAN) to a server for **deep learning inference**.

This project demonstrates the **edge side of a distributed computer vision pipeline**, where capture and inference are intentionally decoupled.

---

## System Role

YoloApp acts as the **edge device** in the distributed vision architecture.

Its responsibilities are intentionally limited to:

* Camera capture
* Minimal preprocessing
* Network transmission

All deep learning inference, visualization, and diagnostics are handled by the server.

---

## Architecture Context

```text
[YoloApp (Android)]
  - Camera capture (CameraX)
  - Frame preprocessing
  - JPEG compression
  - HTTP transmission
        |
        v
[YoLoServer]
  - Deep learning inference (CPU-only)
  - Visualization & diagnostics
```

---

## Design Principles

* **Edge-first processing**
  Only essential visual data is transmitted to reduce bandwidth usage.

* **Separation of concerns**
  The Android app does not perform inference or heavy computation.

* **LAN-only operation**
  Designed for local network experimentation and development.

* **Baseline stability**
  The app is intentionally simple and frozen for submission.

---

## Technology Stack

* **Platform:** Android
* **Language:** Kotlin
* **Camera API:** CameraX
* **Networking:** HTTP (Retrofit / OkHttp)
* **Image format:** JPEG
* **Execution mode:** Real-time frame capture and upload

---

## Data Flow

1. CameraX captures frames from the device camera
2. Frames are converted to a suitable format for compression
3. Frames are compressed to JPEG
4. JPEG frames are sent via HTTP POST to the inference server
5. The server returns detection metadata (optional for client use)

In the baseline configuration, **all visualization occurs on the server**.

---

## Performance Characteristics

* Designed for **real-time operation over LAN**
* Frame rate is intentionally throttled to maintain stability
* Typical resolutions: 640×360 or 640×480
* Network payloads are kept small (<100 KB per frame)

Actual performance depends on device hardware and network conditions.

---

## Scope & Limitations

This repository represents a **submission-stable baseline**.

The following are **intentionally out of scope**:

* On-device deep learning inference
* GPU acceleration on Android
* Rendering detection overlays on the device
* Streaming protocols (WebSocket, WebRTC)
* Cloud connectivity or remote servers

These are potential future extensions and are not required for the core contribution.

---

## Security & Privacy

* Designed for **local network use**
* No cloud services
* No persistent image storage on the device
* Frames are transmitted only to a user-specified LAN server

---

## Related Repository

* **Inference Server:** [https://github.com/nohreit/YoloServer](https://github.com/nohreit/YoloServer)

---

## Status

YoloApp is **feature-complete and frozen** for baseline submission.

Further changes are considered optional enhancements and are not required for evaluation.

---

## License

Provided for educational and research purposes.