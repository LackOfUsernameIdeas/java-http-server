# java-http-server

Built a small HTTP server and router from scratch in Java to understand how web frameworks work.

It uses plain Java and raw TCP sockets: no Spring, no HTTP library, no dependencies.

## Why I built it

When I make an API with Express or Spring Boot, I only write the endpoints. The framework and the server under it do the rest: they read the bytes from the socket, put together requests that arrive in pieces, parse them, find the right function and build the response.

In this project I write those parts myself, to see what happens under the hood.

## Progress

- [x] Echo server: accept a TCP connection and send the same bytes back
- [x] HTTP response written by hand
- [x] Request parser: method, path, headers, body
- [x] Router: connect a method and path to a function
- [x] Concurrency: one thread per connection, thread pool, virtual threads
- [x] Race condition: break a visit counter with many threads, then fix it (lock, `AtomicInteger`)
- [ ] JSON parser and writer

## Requirements

- Java 21 or newer

## Run

```
./run.sh
```

The server listens on `http://localhost:8080` and has a few example endpoints:

| Endpoint | Answer |
|---|---|
| `GET /hello` | `200 OK` with `Hello!` |
| `POST /notes` | `201 Created` with the body you sent |
| `GET /slow` | `200 OK` with `Done!` after 5 seconds |
| `GET /counter` | `200 OK` with the number of visits |

Other possible answers:

- `400 Bad Request`: the request can't be parsed
- `404 Not Found`: there is no such endpoint
- `500 Internal Server Error`: the endpoint's function failed

Open `http://localhost:8080/hello` in a browser, or use `curl` from a second terminal:

```
curl -i http://localhost:8080/hello
curl -i -d "buy milk" http://localhost:8080/notes
```

You can also open a raw TCP connection and send a request by hand. The text is sent as bytes, just like a browser does it:

```
printf 'GET /hello HTTP/1.1\r\n\r\n' | nc localhost 8080
```

## What I learned

### Echo server

I made a server that sends back whatever you type.

- The server waits until someone connects. Nothing else happens until then.
- Text travels as bytes, which are just numbers. For example, `hi` message + Enter key = 3 bytes.
- When I read a message, I also get its length, so I know how many bytes to send back. If I get `-1`, the client has left.

### HTTP response

I made the server answer a browser, so opening `http://localhost:8080` showed `Hello!`.

- The browser is just a client, just like `nc` (Netcat; command-line utility for reading and writing data across TCP or UDP network connections). The difference is that it writes and sends the message by itself and also could send requests nobody asked for, like `/favicon.ico` for the tab icon.

- HTTP requests and responses are both just text sent as bytes, and they follow the same rules: each line before the body ends with `\r\n`, and an empty line (`\r\n\r\n`) separates the headers from the body.
- `Content-Length` is the size of the body in bytes, so the other side knows where the body ends.
- `\r\n` is a rule of HTTP, not of sockets. A socket only carries bytes, and HTTP is the agreement (protocol) on what they mean. 
  - When I changed `\r\n\r\n` to `\r\n` before the body, the page kept loading forever, because the browser was still waiting for the headers to end.

- Closing the tab doesn't always close the connection (a browser tab is not a client, the browser is). The browser can keep it open for a while to use it again (`Connection: keep-alive` header). Closing the browser window always closes the connection.

### Request parser

I made the server read the request: the method, the path, the headers and the body.

- Parsing means turning raw text into data I can use, for example: reading `GET /notes HTTP/1.1` as a method and a path.
- One `read` of the app (`int lengthOfInput = input.read(b)`) is not always one request. A request can arrive in pieces, so I collect the bytes in a `ByteArrayOutputStream` until I have everything:
  - the headers are complete when I find the empty line (`\r\n\r\n`)
  - the body is complete when I have as many bytes as `Content-Length` says
- Each `read` overwrites `b = new byte[1024]` with the next piece of the request, so I collect all the pieces in `receivedBytes = new ByteArrayOutputStream()` variable. 
  - After each answer I call `receivedBytes.reset()`. Without it, a new request from the same client would be appended to the old one.
- `Content-Length` counts bytes, not characters. `здравей` is 7 characters, but 14 bytes.
- In Java, `==` checks if two strings are the same object. To compare the text, I use the `equals` method.
- If the request can't be parsed, the server answers `400 Bad Request` instead of crashing. These errors are `RuntimeException`s.
- A request can be up to 1 MB. After that the server closes the connection with that client, so the memory is not filled. 
  - To test it, run `head -c 2000000 /dev/zero | nc localhost 8080`: the server prints `Request is too large.`

### Router

I made the server give different answers for different paths.

- A router decides which function answers which request. It is a `Map`: the key is `method + " " + path` (e.g. `GET /hello`), and the value is a function (e.g. `(request) -> new Response("200 OK", "Hello!")`).
- If there is no function for the path, the server answers `404 Not Found`.
- If the function fails, the server answers `500 Internal Server Error` and keeps running.

### Concurrency

I made the server handle many clients at the same time.

- In the previous versions, there was only one thread. 
  - For example, while `/slow` was working for one client, another client had to wait for it to finish before getting an answer from `/hello`.
- I tried three approaches:
  - a new thread for each client: the clients didn't wait for each other anymore, but each thread needs a lot of memory, so thousands of clients can fill it
  - a limit of 50 threads (thread pool): the memory is safe, but only up to 50 clients are handled at the same time and the others wait 
    - when I tested with 200 clients, calling `/slow` needed **20 seconds**, because they were handled in 4 groups of 50, and each group took 5 seconds
  - virtual threads: In the same test, the 200 clients needed **only 5 seconds**, because all of them were handled at once. There is still a limit, the memory, but it is much higher, because virtual threads are very light
- I chose virtual threads, because I can have many more threads work at the same time with less memory. This helps in a web server, where the threads mostly wait (for a client or a database).
- For heavy work, like converting videos, more threads don't help, because the CPU is already busy. There I would use a normal thread pool.
- If a client is silent for 5 seconds, the server disconnects it, so it doesn't keep a thread busy.

### Race condition

I made a visit counter and broke it on purpose, by sending 10,000 requests, up to 100 at the same time. Then I made one more request to see the result. It should be 10001, but it was 9991, so some visits were lost. There was no error in the terminal.

- `counter++` looks like one step, but it's three: read the number, add 1, save it. Two threads can get in between each other:

  ```
  Thread A reads 5
  Thread B reads 5    (before A has saved)
  Thread A saves 6
  Thread B saves 6    (should be 7, one visit is lost)
  ```

- This is called a **race condition**: the result depends on which thread gets there first.
- I fixed it in two ways:
  - `synchronized` on the `nextCount()` method: a lock (mutex), so only one thread at a time can be in the method, while the others wait.
  - `AtomicInteger` for the `counter` variable: it still reads, adds 1 and saves, but as one operation of the processor, so no other thread can get in between. I kept this approach, because it is simpler for a single number and threads don't have to wait for a lock.
- To test it, run this after a restart. The result should be `10001`:

  ```
  curl -s -Z --parallel-max 100 "http://localhost:8080/counter?n=[1-10000]" > /dev/null
  curl http://localhost:8080/counter
  ```