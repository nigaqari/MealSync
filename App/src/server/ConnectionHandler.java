package server;

import common.Message;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ConnectionHandler implements Runnable {
    private final Socket socket;
    private final CentralServer server;
    private ObjectInputStream inputStream;
    private ObjectOutputStream outputStream;
    private String clientId;
    private boolean isRunning;

    public ConnectionHandler(Socket socket, CentralServer server) {
        this.socket = socket;
        this.server = server;
        this.isRunning = true;
        try {
            this.outputStream = new ObjectOutputStream(socket.getOutputStream());
            this.outputStream.flush();
            this.inputStream = new ObjectInputStream(socket.getInputStream());
        } catch (IOException exception) {
            this.isRunning = false;
        }
    }

    @Override
    public void run() {
        try {
            while (isRunning) {
                Object messageObj = inputStream.readObject();
                if (messageObj instanceof Message) {
                    Message message = (Message) messageObj;
                    server.processMessage(this, message);
                }
            }
        } catch (Exception exception) {
            server.handleDisconnect(this);
        } finally {
            closeConnection();
        }
    }

    public void sendMessage(Message message) {
        try {
            synchronized (outputStream) {
                outputStream.writeObject(message);
                outputStream.flush();
                outputStream.reset();
            }
        } catch (IOException exception) {
            closeConnection();
        }
    }

    public void closeConnection() {
        isRunning = false;
        try {
            if (inputStream != null) inputStream.close();
            if (outputStream != null) outputStream.close();
            if (!socket.isClosed()) socket.close();
        } catch (IOException exception) {
            // Ignored
        }
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }
}
