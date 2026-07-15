# Multi-Threaded Java Socket Chat

A robust, portfolio-grade multi-threaded chat platform built in Java using core Socket APIs. Supports asynchronous messaging pipelines, custom routing protocols, private chat rooms, and a graphical Swing client dashboard.

---

## 🎯 Architecture Topology



The application follows a classic multi-threaded client-server architecture:
1. **ChatServer** accepts connections on port `5000` and creates a dedicated `ClientHandler` thread for each client.
2. **ClientHandler** reads input from client sockets, parses commands (such as `/list`, `/nick`, `/quit`), and handles message delivery.
3. **Message Routing** leverages thread-safe maps (`ConcurrentHashMap`) to locate target user sessions for public broadcasts or private whispers (`@username message`).

---

## 🛠️ Tech Stack & Concepts

- **Language:** Java 17+
- **APIs Used:** `java.net.ServerSocket`, `java.net.Socket`, `java.io.*`, `java.util.concurrent.*`
- **Concurrency Paradigm:** Multi-threaded client handlers with thread-safe maps to prevent race conditions.
- **Graphical Client Interface:** Java Swing (utilizing standard Event Dispatching and asynchronous worker threads).

---

## 🚀 Getting Started

### Prerequisites
Ensure that JDK 17 (or newer) is installed and available in your system path:
```bash
java -version