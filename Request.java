import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class Request {

    private final String method;
    private final String path;
    private final Map<String, String> headers;
    private final String body;

    public Request(String method, String path, Map<String, String> headers, String body){
        this.method = method;
        this.path = path;
        this.headers = headers;
        this.body = body;
    }

    public String getMethod() {
        return this.method;
    }

    public String getPath() {
        return this.path;
    }

    public Map<String, String> getHeaders() {
        return this.headers;
    }

    public String getBody() {
        return this.body;
    }

    public static Request parse(byte[] bytes) {
        String message = new String(bytes, StandardCharsets.UTF_8);

        if (message.indexOf("\r\n\r\n") == -1) {
            return null;
        }

        String[] splitMessage = message.split("\r\n");
        String[] splitFirstLineOfMessage = splitMessage[0].split(" ");

        // The first line of an HTTP/1.1 request always has exactly three parts (method, path, version), e.g. "GET /notes HTTP/1.1"
        if (splitFirstLineOfMessage.length != 3) {
            throw new IllegalArgumentException("Invalid first line");
        }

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

        int receivedBodyBytes = bytes.length - (endOfHeaders + 4);

        if (receivedBodyBytes < bodyContentLength) {
            return null;
        }

        String body = message.substring(endOfHeaders + 4);

        String method = splitFirstLineOfMessage[0];
        
        // Keep only the part before the "?", e.g. "/hello?a=1" becomes "/hello"
        String path = splitFirstLineOfMessage[1].split("\\?")[0];

        return new Request(method, path, headers, body);
    }
}
