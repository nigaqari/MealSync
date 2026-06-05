package testing;

import java.net.Socket;
import java.io.*;
import common.*;

public class TestDriverBroadcast {
    public static void main(String[] args) throws Exception {
        Socket socket = new Socket("localhost", 12345);
        ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
        
        Driver driver = new Driver("TEST_DRV", "Test Driver", "1234567890", 0.0, 0.0);
        driver.setStatus(DriverStatus.AVAILABLE);
        driver.setAvailable(true);
        out.writeObject(new Message("TEST_DRV", "SERVER", MessageType.LOGIN, driver));
        out.flush();
        
        System.out.println("Driver registered. Waiting for messages...");
        new Thread(() -> {
            try {
                while(true) {
                    Thread.sleep(3000);
                    out.writeObject(new Message("TEST_DRV", "SERVER", MessageType.HEARTBEAT, null));
                    out.flush();
                    out.reset();
                }
            } catch(Exception e) {}
        }).start();
        while (true) {
            Object msgObj = in.readObject();
            if (msgObj instanceof Message) {
                Message msg = (Message) msgObj;
                System.out.println("Received: " + msg.getType());
                if (msg.getType() == MessageType.DRIVER_BROADCAST) {
                    System.out.println("Success! Received DRIVER_BROADCAST");
                }
            }
        }
    }
}
