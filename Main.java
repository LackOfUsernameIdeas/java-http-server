import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args){
        try (ServerSocket server = new ServerSocket(8080)) {

            System.out.println("Server listening on port 8080...");

            while (true) {
                try (Socket socket = server.accept()) {
                    System.out.println("Client connected");

                    InputStream input = socket.getInputStream();
                    OutputStream output = socket.getOutputStream();

                    byte[] b = new byte[1024];

                    int lengthOfInput = input.read(b);

                    while (lengthOfInput != -1) {
                        String message = new String(b, 0, lengthOfInput);

                        String[] splitMessage = message.split("\r\n");
                        String[] splitFirstLineOfMessage = splitMessage[0].split(" ");

                        String response;
                        // The first line of an HTTP/1.1 request always has exactly three parts (method, path, version)
                        if (splitFirstLineOfMessage.length == 3) {
                            String method = splitFirstLineOfMessage[0];
                            String path = splitFirstLineOfMessage[1];

                            System.out.println(method + path);

                            response = "HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nContent-Length: 6\r\n\r\nHello!";
                        } else {
                            response = "HTTP/1.1 400 Bad Request\r\nContent-Type: text/plain\r\nContent-Length: 11\r\n\r\nBad Request";
                        }

                        byte[] b2 = response.getBytes(StandardCharsets.UTF_8);

                        output.write(b2, 0, b2.length);
                        lengthOfInput = input.read(b);
                    }
                } catch (IOException e) {
                    System.out.println("Client error: " + e);
                }
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e);
        }
    }
}