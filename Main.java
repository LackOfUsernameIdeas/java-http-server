import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {

    // Maximum size of one request: 1 MB
    private static final int MAX_REQUEST_SIZE = 1024 * 1024;
    
    public static void main(String[] args){
        try (ServerSocket server = new ServerSocket(8080)) {

            System.out.println("Server listening on port 8080...");

            Router router = new Router();
            router.addRoute("GET", "/hello", (request) -> new Response("200 OK", "Hello!"));
            router.addRoute("POST", "/notes", (request) -> new Response("201 Created", request.getBody()));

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

                        Response response;

                        Response badRequest = new Response("400 Bad Request", "Bad Request");

                        try {
                            Request requestObj = Request.parse(receivedBytes.toByteArray());
                            
                            // The headers or the body are not fully received yet, so read the next piece
                            if (requestObj == null) {
                                lengthOfInput = input.read(b);
                                continue;
                            }

                            System.out.println(requestObj.getMethod() + " | " + requestObj.getPath());

                            response = router.handle(requestObj);

                        } catch (RuntimeException e) {
                            System.out.println("RuntimeException error: " + e);
                            response = badRequest;
                        }

                        byte[] responseBytes = response.toBytes();

                        output.write(responseBytes, 0, responseBytes.length);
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