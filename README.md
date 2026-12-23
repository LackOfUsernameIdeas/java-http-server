# java-http-server

Built a small HTTP server and router from scratch in Java to understand how web frameworks work.

It uses plain Java and raw TCP sockets: no Spring, no HTTP library, no dependencies.

> This is a learning project and is not meant for production use.

## Progress

- [x] Echo server: accept a TCP connection and send the same bytes back
- [x] HTTP response written by hand
- [ ] Request parser: method, path, headers, body
- [ ] Router: connect a method and path to a function
- [ ] Concurrency: one thread per connection, thread pool, virtual threads
- [ ] Shared data: cause a race condition, then fix it with a lock
- [ ] JSON parser and writer

## Requirements

- Java 21 or newer

## Run

```
java Main.java
```

Then open `http://localhost:8080` in a browser.

You can also open a raw TCP connection from a second terminal and type something:

```
nc localhost 8080
```

## What I learned

### Echo server

I made a server that sends back whatever you type.

- The server waits until someone connects. Nothing else happens until then.
- Text travels as bytes, which are just numbers. For example, `hi` message + Enter key = 3 bytes.
- When I read a message, I also get its length, so I know how many bytes to send back. If I get `-1`, the client has left.

### HTTP response

I made the server answer a browser, so opening `http://localhost:8080` shows `Hello!`.

- The browser is just a client, just like `nc` (Netcat; command-line utility for reading and writing data across TCP or UDP network connections). The difference is that it writes and sends the message by itself and also could send requests nobody asked for, like `/favicon.ico` for the tab icon.

- HTTP requests and responses are both just text sent as bytes, and they follow the same rules: each line before the body ends with `\r\n`, and an empty line (`\r\n\r\n`) separates the headers from the body.
- `Content-Length` is the size of the body in bytes, so the other side knows where the body ends.
- `\r\n` is a rule of HTTP, not of sockets. A socket only carries bytes, and HTTP is the agreement (protocol) on what they mean. 
  - When I changed `\r\n\r\n` to `\r\n` before the body, the page kept loading forever, because the browser was still waiting for the headers to end.

- Closing the tab doesn't always close the connection (a browser tab is not a client, the browser is). The browser can keep it open for a while to use it again (`Connection: keep-alive` header). Closing the browser window always closes the connection.