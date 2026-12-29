# Quarkus Oracle Cloud

Use the services of Oracle Cloud Infrastructure (OCI) in Quarkus applications, with the OCI Java SDK.

The HTTP clients that come with the SDK are based on Jersey, which conflicts with the REST client of Quarkus. The extension
in `http-client-vertx` sends the requests with Vert.x instead.

The project is experimental and nothing is released yet. It needs Quarkus 4 and Java 21
or later.

## Build

```shell
mvn install
```

It needs Java 21 or later and Maven.

## License

Apache License 2.0.
