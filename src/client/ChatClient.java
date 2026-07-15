package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ChatClient {
    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 5000;
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private BufferedReader console;

    public static void main(String[] args) {
        new ChatClient().start(DEFAULT_HOST, DEFAULT_PORT);
    }

    public void start(String host, int port) {
        try {
            socket = new Socket(host, port);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            console = new BufferedReader(new InputStreamReader(System.in));

            System.out.println("[SYSTEM] Connection established with Chat Server.");
            
            // Handshake processing phase
            while (true) {
                String serverMsg = in.readLine();
                if (serverMsg == null) {
                    System.out.println("[SYSTEM] Connection terminated prematurely.");
                    return;
                }

                if (serverMsg.equals("NICKNAME_REQUEST")) {
                    System.out.print("Set your screen name: ");
                    String name = console.readLine();
                    out.println("NICK " + name);
                } else if (serverMsg.startsWith("NICKNAME_ACCEPTED")) {
                    System.out.println("Handshake complete. Screen name set: " + serverMsg.substring(18));
                    break;
                } else if (serverMsg.startsWith("ERROR")) {
                    System.out.println(serverMsg);
                }
            }

            // Launch a background thread to handle incoming server data
            new Thread(new Receiver()).start();

            // Main execution path listens for keyboard inputs
            System.out.println("Connection ready. Use /help for command documentation.");
            String userInput;
            while ((userInput = console.readLine()) != null) {
                out.println(userInput);
                if (userInput.equalsIgnoreCase("/quit")) {
                    break;
                }
            }
        } catch (IOException e) {
            System.err.println("[ERR] Connection lost or unavailable: " + e.getMessage());
        } finally {
            closeAll();
        }
    }

    private void closeAll() {
        try {
            System.out.println("[SYSTEM] Exiting chat application...");
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            System.err.println("[ERR] Error during shutdown: " + e.getMessage());
        }
    }

    private class Receiver implements Runnable {
        @Override
        public void run() {
            try {
                String incoming;
                while ((incoming = in.readLine()) != null) {
                    System.out.println(incoming);
                }
            } catch (IOException e) {
                System.out.println("[SYSTEM] Disconnected from server.");
            }
        }
    }
}