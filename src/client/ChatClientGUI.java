package client;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import javax.swing.*;

public class ChatClientGUI {
    private JFrame frame;
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendButton;
    private JList<String> userList;
    private DefaultListModel<String> userListModel;
    
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String nickname;

    public ChatClientGUI() {
        setupSwingLayout();
    }

    private void setupSwingLayout() {
        frame = new JFrame("Java Socket Chat Terminal");
        frame.setSize(700, 480);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(5, 5));

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        chatArea.setBackground(new Color(248, 249, 250));

        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setFont(new Font("Segoe UI", Font.BOLD, 12));
        userList.setBackground(new Color(233, 236, 239));
        userList.setPreferredSize(new Dimension(140, 0));

        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        inputField = new JTextField();
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sendButton = new JButton("Send");
        
        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);

        frame.add(new JScrollPane(chatArea), BorderLayout.CENTER);
        frame.add(new JScrollPane(userList), BorderLayout.EAST);
        frame.add(bottomPanel, BorderLayout.SOUTH);

        // Bind UI input actions
        sendButton.addActionListener(e -> dispatchInput());
        inputField.addActionListener(e -> dispatchInput());

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdownGracefully();
            }
        });
    }

    public void start() {
        String host = JOptionPane.showInputDialog(frame, "Server Address:", "127.0.0.1");
        String portInput = JOptionPane.showInputDialog(frame, "Server Port:", "5000");
        int port = Integer.parseInt(portInput != null ? portInput : "5000");

        try {
            socket = new Socket(host, port);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            while (true) {
                String response = in.readLine();
                if (response != null && response.equals("NICKNAME_REQUEST")) {
                    nickname = JOptionPane.showInputDialog(frame, "Enter unique screen name:");
                    out.println("NICK " + nickname);
                } else if (response != null && response.startsWith("NICKNAME_ACCEPTED")) {
                    frame.setTitle("Client Engine: " + nickname);
                    chatArea.append("[SYSTEM] Handshake Success. Connected to server.\n");
                    break;
                } else if (response != null && response.startsWith("ERROR")) {
                    JOptionPane.showMessageDialog(frame, response);
                }
            }

            frame.setVisible(true);
            new Thread(new BackgroundReceiver()).start();
            out.println("/list"); // Retrieve online user roster initially
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "Server unavailable: " + e.getMessage());
            System.exit(0);
        }
    }

    private void dispatchInput() {
        String msg = inputField.getText().trim();
        if (!msg.isEmpty()) {
            out.println(msg);
            inputField.setText("");
            if (msg.startsWith("@")) {
                chatArea.append("[Private Sent] " + msg + "\n");
            }
        }
    }

    private void shutdownGracefully() {
        try {
            if (out != null) out.println("/quit");
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
    }

    private class BackgroundReceiver implements Runnable {
        @Override
        public void run() {
            try {
                String responseLine;
                while ((responseLine = in.readLine()) != null) {
                    if (responseLine.startsWith("[SYSTEM] Online users:")) {
                        refreshOnlineRoster(responseLine);
                    } else {
                        chatArea.append(responseLine + "\n");
                    }
                }
            } catch (IOException e) {
                chatArea.append("[SYSTEM] Server connection closed.\n");
            }
        }

        private void refreshOnlineRoster(String usersPayload) {
            SwingUtilities.invokeLater(() -> {
                userListModel.clear();
                String stripRaw = usersPayload.replace("[SYSTEM] Online users: [", "").replace("]", "");
                String[] parsedUsers = stripRaw.split(", ");
                for (String user : parsedUsers) {
                    if (!user.isEmpty()) {
                        userListModel.addElement(user);
                    }
                }
            });
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatClientGUI().start());
    }
}