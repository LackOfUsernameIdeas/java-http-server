# java-http-server

Built a small HTTP server and router from scratch in Java to understand how web frameworks work.

It uses plain Java and raw TCP sockets: no Spring, no HTTP library, no dependencies.

> This is a learning project and is not meant for production use.

## Progress

- [ ] Echo server: accept a TCP connection and send the bytes back
- [ ] HTTP response written by hand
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

## What I learned

<!-- Add a few sentences here after each step. -->