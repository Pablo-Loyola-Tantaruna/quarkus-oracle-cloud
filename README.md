# Quarkus Oracle Cloud

Use the services of Oracle Cloud Infrastructure (OCI) in Quarkus applications, with the OCI Java SDK.

The project is experimental and nothing is released yet. The code builds with Quarkus 3.40 and 4, but these have different
versions of Vert.x, so each of them needs its own release.

## Build

```shell
mvn install
```

It needs Java 21 or later and Maven. The build uses Quarkus 3.40. To build with Quarkus 4:

```shell
mvn verify -Dquarkus.version=4.0.2.1
```

## License

Apache License 2.0.
