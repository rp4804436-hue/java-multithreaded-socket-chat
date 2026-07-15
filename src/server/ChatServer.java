package server;

import common.ChatLogger;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ChatServer {
    private static final int PORT = 5000;
    
    // Thread-safe map tracking online users and their associated handler threads
    private static final ConcurrentHashMap<String, ClientHandler> activeClients = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        System.out.println("[SYSTEM] Starting Chat Server on port " + PORT + "...");
        ChatLogger.log("[SYSTEM] Chat Server Initialized.");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            // Enable instant port reuse to prevent BindExceptions on restarts
            serverSocket.setReuseAddress(true);
            System.out.println("[SYSTEM] Server successfully bound. Ready to accept clients.");

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("[SYSTEM] Connection accepted from: " + socket.getRemoteSocketAddress());
                
                // Spin up a new ClientHandler thread for the socket connection
                ClientHandler handler = new ClientHandler(socket);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("[CRITICAL ERROR] Server encountered an exception: " + e.getMessage());
            ChatLogger.log("[CRITICAL ERROR] Server Crashed: " + e.getMessage());
        }
    }

    public static boolean registerUser(String username, ClientHandler handler) {
        if (username == null || username.trim().isEmpty() || username.equalsIgnoreCase("SYSTEM")) {
            return false;
        }
        synchronized (activeClients) {
            if (activeClients.containsKey(username)) {
                return false;
            }
            activeClients.put(username, handler);
            return true;
        }
    }

    public static void unregisterUser(String username) {
        if (username != null) {
            activeClients.remove(username);
            System.out.println("[INFO] " + username + " removed from active client roster.");
        }
    }

    public static void broadcast(String message, String sender) {
        String timedMessage = ChatLogger.timestamp() + " " + message;
        System.out.println(timedMessage);
        ChatLogger.log(timedMessage);

        activeClients.forEach((name, handler) -> {
            if (!name.equalsIgnoreCase(sender)) {
                handler.sendMessage(timedMessage);
            }
        });
    }

    public static boolean sendPrivateMessage(String recipient, String message, String sender) {
        ClientHandler handler = activeClients.get(recipient);
        if (handler != null) {
            String formattedMsg = ChatLogger.timestamp() + " [Private from " + sender + "]: " + message;
            handler.sendMessage(formattedMsg);
            return true;
        }
        return false;
    }

    public static Set<String> getOnlineUsers() {
        return activeClients.keySet();
    }

    public static boolean renameUser(String oldName, String newName, ClientHandler handler) {
        if (newName == null || newName.trim().isEmpty() || newName.equalsIgnoreCase("SYSTEM")) return false;
        synchronized (activeClients) {
            if (activeClients.containsKey(newName)) {
                return false;
            }
            activeClients.remove(oldName);
            activeClients.put(newName, handler);
            return true;
        }
    }
}