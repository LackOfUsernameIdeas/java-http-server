import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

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
                        // The first line of an HTTP/1.1 request always has exactly three parts (method, path, version), e.g. "GET /notes HTTP/1.1"
                        if (splitFirstLineOfMessage.length == 3) {
                            Map<String, String> headers = new HashMap<>();

                            for (int i = 1; i < splitMessage.length; i++) {
                                if (splitMessage[i].equals("")) {
                                    break;
                                }

                                int indexOfColon = splitMessage[i].indexOf(':');

                                String headerName = splitMessage[i].substring(0, indexOfColon).toLowerCase();
                                String headerValue = splitMessage[i].substring(indexOfColon + 1).trim();

                                headers.put(headerName, headerValue);
                            }

                            System.out.println(headers);

                            int endOfHeaders = message.indexOf("\r\n\r\n");
                            String body = message.substring(endOfHeaders + 4);

                            System.out.println(body);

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