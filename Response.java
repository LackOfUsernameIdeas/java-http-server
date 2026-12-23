import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class Response {
    private final String status;
    private final String body;

    public Response(String status, String body){
        this.status = status;
        this.body = Objects.requireNonNull(body);
    }

    public byte[] toBytes() {
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
        int bodyBytesLength = bodyBytes.length;

        String response = "HTTP/1.1 " + status + "\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: " + bodyBytesLength + "\r\n\r\n" + body;

        return response.getBytes(StandardCharsets.UTF_8);
    }
}
