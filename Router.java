import java.util.function.Function;
import java.util.HashMap;
import java.util.Map;

public class Router {
    private final Map<String, Function<Request, Response>> routes = new HashMap<>(); 

    public void addRoute(String method, String path, Function<Request, Response> handler) {
        routes.put(method + " " + path, handler);
    }

    public Response handle(Request request) {
        String method = request.getMethod();
        String path = request.getPath();
        String key = method + " " + path;

        Function<Request, Response> handler = routes.get(key);

        if (handler == null){
            return new Response("404 Not Found", "Not Found");
        } else {
            try {
                return handler.apply(request);
            } catch (RuntimeException e) {
                System.out.println("RuntimeException error: " + e);
                return new Response("500 Internal Server Error", "Internal Server Error");
            }
        }
    }
}
