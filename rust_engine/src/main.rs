use axum::{
    extract::{
        ws::{Message, WebSocket, WebSocketUpgrade},
        State,
    },
    response::IntoResponse,
    routing::{get, post},
    Json, Router,
};
use futures_util::{SinkExt, StreamExt};
use serde::{Deserialize, Serialize};
use std::{
    collections::{HashSet, VecDeque},
    net::SocketAddr,
    sync::Arc,
    time::{SystemTime, UNIX_EPOCH},
};
use tokio::sync::{broadcast, Mutex};

const DEDUPE_CAPACITY: usize = 500;

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(tag = "type", rename_all = "lowercase")]
enum LiveEvent {
    Chat {
        user: String,
        text: String,
    },
    Gift {
        user: String,
        #[serde(rename = "giftName")]
        gift_name: String,
        tokens: u32,
    },
    Like {
        user: String,
        count: u32,
    },
    Follow {
        user: String,
    },
    Share {
        user: String,
    },
    Viewers {
        count: u32,
    },
}

struct EngineState {
    tx: broadcast::Sender<String>,
    seen_order: Mutex<VecDeque<String>>,
    seen_set: Mutex<HashSet<String>>,
    total_events: Mutex<u64>,
    total_tokens: Mutex<u64>,
}

impl EngineState {
    async fn dedupe_and_accept(&self, key: String) -> bool {
        let mut set = self.seen_set.lock().await;
        if set.contains(&key) {
            return false;
        }
        let mut order = self.seen_order.lock().await;
        if order.len() >= DEDUPE_CAPACITY {
            if let Some(old) = order.pop_front() {
                set.remove(&old);
            }
        }
        order.push_back(key.clone());
        set.insert(key);
        true
    }
}

#[tokio::main]
async fn main() {
    tracing_subscriber::fmt::init();
    let (tx, _rx) = broadcast::channel::<String>(256);
    let state = Arc::new(EngineState {
        tx,
        seen_order: Mutex::new(VecDeque::with_capacity(DEDUPE_CAPACITY)),
        seen_set: Mutex::new(HashSet::with_capacity(DEDUPE_CAPACITY)),
        total_events: Mutex::new(0),
        total_tokens: Mutex::new(0),
    });

    let app = Router::new()
        .route("/health", get(health))
        .route("/event", post(ingest_event))
        .route("/ws", get(ws_handler))
        .with_state(state);

    let addr = SocketAddr::from(([0, 0, 0, 0], 8088));
    println!("Cyber-Oracle Rust Engine listening on http://{addr} (WS: ws://127.0.0.1:8088/ws)");
    let listener = tokio::net::TcpListener::bind(addr).await.expect("bind failed");
    axum::serve(listener, app).await.expect("server error");
}

async fn health(State(state): State<Arc<EngineState>>) -> impl IntoResponse {
    let events = *state.total_events.lock().await;
    let tokens = *state.total_tokens.lock().await;
    let ts = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_secs())
        .unwrap_or(0);
    Json(serde_json::json!({
        "status": "ok",
        "engine": "cyber-oracle-rust",
        "events": events,
        "tokens": tokens,
        "timestamp": ts
    }))
}

async fn ingest_event(
    State(state): State<Arc<EngineState>>,
    Json(event): Json<LiveEvent>,
) -> impl IntoResponse {
    let dedupe_key = match &event {
        LiveEvent::Chat { user, text } => format!("chat:{user}:{text}"),
        LiveEvent::Gift { user, gift_name, tokens } => {
            *state.total_tokens.lock().await += u64::from(*tokens);
            format!("gift:{user}:{gift_name}:{}", SystemTime::now().duration_since(UNIX_EPOCH).unwrap_or_default().as_millis() / 500)
        }
        LiveEvent::Follow { user } => format!("follow:{user}"),
        LiveEvent::Share { user } => format!("share:{user}:{}", SystemTime::now().duration_since(UNIX_EPOCH).unwrap_or_default().as_secs() / 3),
        LiveEvent::Like { user, count } => format!("like:{user}:{count}:{}", SystemTime::now().duration_since(UNIX_EPOCH).unwrap_or_default().as_secs()),
        LiveEvent::Viewers { count } => format!("viewers:{count}"),
    };

    if !state.dedupe_and_accept(dedupe_key).await {
        return Json(serde_json::json!({ "accepted": false, "reason": "duplicate" }));
    }

    *state.total_events.lock().await += 1;
    if let Ok(payload) = serde_json::to_string(&event) {
        let _ = state.tx.send(payload);
    }
    Json(serde_json::json!({ "accepted": true }))
}

async fn ws_handler(
    ws: WebSocketUpgrade,
    State(state): State<Arc<EngineState>>,
) -> impl IntoResponse {
    ws.on_upgrade(move |socket| handle_socket(socket, state))
}

async fn handle_socket(socket: WebSocket, state: Arc<EngineState>) {
    let (mut sender, mut receiver) = socket.split();
    let mut rx = state.tx.subscribe();

    let send_task = tokio::spawn(async move {
        while let Ok(msg) = rx.recv().await {
            if sender.send(Message::Text(msg)).await.is_err() {
                break;
            }
        }
    });

    while let Some(Ok(msg)) = receiver.next().await {
        if let Message::Close(_) = msg {
            break;
        }
    }
    send_task.abort();
}
