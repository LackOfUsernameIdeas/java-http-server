import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {
    public static void main(String[] args){
        try (ServerSocket server = new ServerSocket(8080)) {

            System.out.println("Server listening on port 8080...");

            try (Socket socket = server.accept()) {
                System.out.println("Client connected");

                InputStream input = socket.getInputStream();
                OutputStream output = socket.getOutputStream();

                byte[] b = new byte[1024];

                int result = input.read(b);

                while (result != -1) {
                    System.out.println(result);
                    output.write(b, 0, result);
                    result = input.read(b);
                }
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e);
        }
    }
}