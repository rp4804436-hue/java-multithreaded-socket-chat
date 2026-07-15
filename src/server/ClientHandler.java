package server;

import common.ChatLogger;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private String username;
    private BufferedReader in;
    private PrintWriter out;
    private boolean isAlive = true;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            // Handshake Protocol Loop
            while (true) {
                out.println("NICKNAME_REQUEST");
                String nameInput = in.readLine();
                if (nameInput == null) {
                    cleanup();
                    return;
                }
                nameInput = nameInput.trim();
                if (nameInput.startsWith("NICK ")) {
                    String desiredName = nameInput.substring(5).trim();
                    if (ChatServer.registerUser(desiredName, this)) {
                        this.username = desiredName;
                        out.println("NICKNAME_ACCEPTED " + this.username);
                        ChatServer.broadcast("[SYSTEM] " + this.username + " has joined the room.", "SYSTEM");
                        break;
                    } else {
                        out.println("ERROR Nickname already in use or invalid. Try another.");
                    }
                } else {
                    out.println("ERROR Invalid handshake command.");
                }
            }

            // Client Input Processing Loop
            String inputLine;
            while (isAlive && (inputLine = in.readLine()) != null) {
                inputLine = inputLine.trim();
                if (inputLine.isEmpty()) continue;

                if (inputLine.startsWith("/")) {
                    handleCommand(inputLine);
                } else if (inputLine.startsWith("@")) {
                    handlePrivateMessage(inputLine);
                } else {
                    ChatServer.broadcast("[" + username + "]: " + inputLine, username);
                }
            }
        } catch (IOException e) {
            System.err.println("[INFO] Lost connection to client " + (username != null ? username : "unidentified") + ": " + e.getMessage());
        } finally {
            cleanup();
        }
    }

    private void handleCommand(String commandLine) {
        if (commandLine.equalsIgnoreCase("/quit")) {
            isAlive = false;
        } else if (commandLine.equalsIgnoreCase("/list")) {
            out.println("[SYSTEM] Online users: " + ChatServer.getOnlineUsers());
        } else if (commandLine.startsWith("/nick ")) {
            String newNick = commandLine.substring(6).trim();
            if (ChatServer.renameUser(this.username, newNick, this)) {
                ChatServer.broadcast("[SYSTEM] " + this.username + " renamed to " + newNick, "SYSTEM");
                this.username = newNick;
                out.println("[SYSTEM] Nickname updated successfully.");
            } else {
                out.println("[ERROR] Nickname unavailable or invalid.");
            }
        } else if (commandLine.equalsIgnoreCase("/help")) {
            out.println("[SYSTEM] Commands list: \n  /list - Show online roster\n  /nick <name> - Change name\n  /quit - Leave session");
        } else {
            out.println("[SYSTEM] Command unknown. Type /help to see options.");
        }
    }

    private void handlePrivateMessage(String line) {
        int spaceIdx = line.indexOf(' ');
        if (spaceIdx == -1) {
            out.println("[SYSTEM ERROR] Format must be: @username <message>");
            return;
        }
        String recipient = line.substring(1, spaceIdx);
        String message = line.substring(spaceIdx + 1).trim();

        if (recipient.equalsIgnoreCase(this.username)) {
            out.println("[SYSTEM] You cannot send a private message to yourself.");
            return;
        }

        if (ChatServer.sendPrivateMessage(recipient, message, this.username)) {
            out.println(ChatLogger.timestamp() + " [Private to " + recipient + "]: " + message);
        } else {
            out.println("[SYSTEM ERROR] User '" + recipient + "' is offline or does not exist.");
        }
    }

    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    private void cleanup() {
        isAlive = false;
        ChatServer.unregisterUser(this.username);
        if (this.username != null) {
            ChatServer.broadcast("[SYSTEM] " + this.username + " has left the room.", "SYSTEM");
        }
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            System.err.println("[ERR] Error releasing handler resources: " + e.getMessage());
        }
    }
}