import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class Main {

    // Maximum size of one request: 1 MB
    private static final int MAX_REQUEST_SIZE = 1024 * 1024;
    
    public static void main(String[] args){
        try (ServerSocket server = new ServerSocket(8080)) {

            System.out.println("Server listening on port 8080...");

            while (true) {
                try (Socket socket = server.accept()) {
                    System.out.println("Client connected");

                    InputStream input = socket.getInputStream();
                    OutputStream output = socket.getOutputStream();

                    byte[] b = new byte[1024];
                    ByteArrayOutputStream receivedBytes = new ByteArrayOutputStream();

                    int lengthOfInput = input.read(b);

                    while (lengthOfInput != -1) {
                        receivedBytes.write(b, 0, lengthOfInput);

                        // Stop clients that send too much data, so they can't fill the memory
                        if (receivedBytes.size() > MAX_REQUEST_SIZE) {
                            System.out.println("Request is too large.");
                            break;
                        }

                        String message = receivedBytes.toString(StandardCharsets.UTF_8);

                        if (message.indexOf("\r\n\r\n") == -1) {
                            lengthOfInput = input.read(b);
                            continue;
                        }

                        Response response;

                        Response badRequest = new Response("400 Bad Request", "Bad Request");

                        try {
                            String[] splitMessage = message.split("\r\n");
                            String[] splitFirstLineOfMessage = splitMessage[0].split(" ");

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

                                int bodyContentLength = Integer.parseInt(headers.getOrDefault("content-length", "0"));

                                int endOfHeaders = message.indexOf("\r\n\r\n");

                                int receivedBodyBytes = receivedBytes.size() - (endOfHeaders + 4);

                                if (receivedBodyBytes < bodyContentLength) {
                                    lengthOfInput = input.read(b);
                                    continue;
                                }

                                String body = message.substring(endOfHeaders + 4);

                                String method = splitFirstLineOfMessage[0];
                                String path = splitFirstLineOfMessage[1];

                                Request requestObj = new Request(method, path, headers, body);

                                System.out.println(requestObj.getMethod() + " | " + requestObj.getPath());

                                if (method.equals("GET") && path.equals("/hello")) {
                                    response = new Response("200 OK", "Hello!");
                                } else if (method.equals("POST") && path.equals("/notes")) {
                                    response = new Response("201 Created", requestObj.getBody());
                                } else {
                                    response = new Response("404 Not Found", "Not Found");
                                }

                            } else {
                                response = badRequest;
                            }
                        } catch (RuntimeException e) {
                            System.out.println("RuntimeException error: " + e);
                            response = badRequest;
                        }

                        byte[] b2 = response.toBytes();

                        output.write(b2, 0, b2.length);
                        receivedBytes.reset();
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