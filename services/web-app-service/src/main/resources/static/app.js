// Общий клиент Web App: регистрация/логин (через Gateway → User Service),
// загрузка домашней страницы (getHomepage) и WebSocket-клиент (Message Service).

const cfg = window.APP_CONFIG;

const Session = {
    save(auth) {
        localStorage.setItem("auth", JSON.stringify(auth));
    },
    get() {
        const raw = localStorage.getItem("auth");
        return raw ? JSON.parse(raw) : null;
    },
    clear() {
        localStorage.removeItem("auth");
    }
};

async function postJson(path, body, token) {
    const headers = { "Content-Type": "application/json" };
    if (token) {
        headers["Authorization"] = "Bearer " + token;
    }
    const res = await fetch(cfg.gatewayBaseUrl + path, {
        method: "POST",
        headers,
        body: JSON.stringify(body)
    });
    if (!res.ok) {
        const err = await res.json().catch(() => ({ message: res.statusText }));
        throw new Error(err.message || "Request failed");
    }
    return res.json();
}

async function signup(username, password, firstName, lastName) {
    return postJson("/api/users/signup", { username, password, firstName, lastName });
}

async function login(username, password) {
    return postJson("/api/users/login", { username, password });
}

async function searchUsers(username, token) {
    const res = await fetch(
        cfg.gatewayBaseUrl + "/api/users/search?username=" + encodeURIComponent(username),
        { headers: { "Authorization": "Bearer " + token } });
    if (!res.ok) {
        throw new Error("Поиск пользователей не удался");
    }
    return res.json();
}

async function getHomepage(userId, token) {
    const res = await fetch(
        cfg.gatewayBaseUrl + "/api/chat/homepage?userId=" + encodeURIComponent(userId),
        { headers: { "Authorization": "Bearer " + token } });
    if (!res.ok) {
        throw new Error("Не удалось загрузить домашнюю страницу");
    }
    return res.json();
}

// WebSocket-клиент: соединение после логина, приём/отправка сообщений.
class ChatSocket {
    constructor(token, onMessage, onStatus) {
        this.token = token;
        this.onMessage = onMessage;
        this.onStatus = onStatus;
        this.socket = null;
    }

    connect() {
        const url = cfg.wsBaseUrl + "/ws?token=" + encodeURIComponent(this.token);
        this.socket = new WebSocket(url);
        this.socket.onopen = () => this.onStatus && this.onStatus("connected");
        this.socket.onclose = () => this.onStatus && this.onStatus("disconnected");
        this.socket.onerror = () => this.onStatus && this.onStatus("error");
        this.socket.onmessage = (event) => {
            let payload;
            try {
                payload = JSON.parse(event.data);
            } catch (e) {
                payload = { text: event.data };
            }
            this.onMessage && this.onMessage(payload);
        };
    }

    send(recipientId, text) {
        if (!this.socket || this.socket.readyState !== WebSocket.OPEN) {
            throw new Error("Соединение не установлено");
        }
        this.socket.send(JSON.stringify({ recipientId, text }));
    }

    close() {
        if (this.socket) {
            this.socket.close();
        }
    }
}

window.MessagingApp = { Session, signup, login, searchUsers, getHomepage, ChatSocket };
