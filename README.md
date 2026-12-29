# Quarkus Oracle Cloud

[![Version](https://img.shields.io/maven-central/v/io.quarkiverse.oraclecloud/quarkus-oracle-cloud-object-storage?logo=apache-maven&style=flat-square)](https://central.sonatype.com/artifact/io.quarkiverse.oraclecloud/quarkus-oracle-cloud-object-storage)

Use the services of Oracle Cloud Infrastructure (OCI) in Quarkus applications, with the OCI Java SDK.

The application injects the client of the SDK, and an emulator starts in dev mode and in tests, so no OCI account is needed
to develop. The SDK sends its requests with Vert.x instead of Jersey, so it also works in an application that uses the REST
client of Quarkus.

| Service | Extension |
|---|---|
| Object Storage | `quarkus-oracle-cloud-object-storage` |
| Vault Secrets, also for the password of a datasource | `quarkus-oracle-cloud-secrets` |
| Queue | `quarkus-oracle-cloud-queue` |
| Notifications | `quarkus-oracle-cloud-notifications` |

The extension is experimental. It needs Quarkus 4 and Java 21 or later.

## Usage

```xml
<dependency>
    <groupId>io.quarkiverse.oraclecloud</groupId>
    <artifactId>quarkus-oracle-cloud-object-storage</artifactId>
    <version>${quarkus-oracle-cloud.version}</version>
</dependency>
```

```java
@Inject
ObjectStorageClient client;
```

The [documentation](docs/modules/ROOT/pages/index.adoc) has the configuration, the Dev Services and what is not supported
yet.

## Build

```shell
mvn install
```

It needs Java 21 or later, Maven and a container runtime.

## License

Apache License 2.0.
