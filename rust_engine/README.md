# Cyber-Oracle Rust Companion Engine (Termux / Linux / Desktop)

Lightweight local-first WebSocket relay designed to run alongside the Android app on **Termux** or desktop.

## Start in Termux
```bash
pkg install rust -y
cd rust_engine
cargo run --release
```

Server starts at:
- **WebSocket**: `ws://127.0.0.1:8088/ws` (paste into **Control → WebSocket / Rust** inside the app)
- **HTTP Ingest**: `POST http://127.0.0.1:8088/event`
- **Health**: `GET http://127.0.0.1:8088/health`

## Send a TikTok Live event (from Node `tiktok-live-connector`, Python `TikTokLive`, or curl)
```bash
curl -X POST http://127.0.0.1:8088/event \
  -H "Content-Type: application/json" \
  -d '{"type":"chat","user":"sofia_m","text":"¿Qué dice el tarot hoy?"}'

curl -X POST http://127.0.0.1:8088/event \
  -H "Content-Type: application/json" \
  -d '{"type":"gift","user":"diego_vip","giftName":"Galaxia","tokens":1000}'
```
