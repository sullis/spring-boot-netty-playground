# spring-boot-netty-playground

A playground for running Spring Boot on Netty: a Spring WebFlux application served by
`NettyWebServer`, plus integration tests for Netty native transports, BoringSSL, and
Spring Data Cassandra against a real Cassandra instance in Docker via Testcontainers.

## Tech stack

| Component | Version |
|---|---|
| Java | 21 (see [`.sdkmanrc`](.sdkmanrc)) |
| Spring Boot | 4.2.x (`spring-boot-starter-webflux`) |
| Netty | managed by Spring Boot via `netty-bom` |
| Apache Cassandra | 5.0.9 (Docker image, tests only) |
| Spring Data Cassandra | `spring-boot-starter-data-cassandra` (tests only) |
| Apache Cassandra Java driver | 4.x (`org.apache.cassandra:java-driver-core`) |
| Testcontainers | 2.x |
| JUnit / AssertJ | JUnit Jupiter / AssertJ 3.x |

## Prerequisites

- **Java 21.** With [SDKMAN!](https://sdkman.io), run `sdk env` in the project directory.
- **Docker** (or another Testcontainers-compatible container runtime), for the Cassandra
  integration test. The first run pulls the `cassandra:5.0.9` image, which takes a minute
  or two.

## Build, test and run

```shell
./mvnw clean verify          # compile, run all tests, build the jar
./mvnw test -Dtest=CassandraIntegrationTest   # run only the Cassandra test
./mvnw spring-boot:run       # start the app
curl http://localhost:8080/  # -> Hello world
```

## Netty

The application serves a single endpoint, `GET /`, from
[`HelloWorldController`](src/main/java/com/example/springboot/HelloWorldController.java)
on Reactor Netty. It also pulls in these Netty native libraries:

- `netty-tcnative-boringssl-static`: BoringSSL for TLS
- `netty-transport-native-epoll` (`linux-x86_64`, `linux-aarch_64`): native epoll transport on Linux
- `netty-resolver-dns-native-macos` (`osx-x86_64`, `osx-aarch_64`): native DNS resolver on macOS

[`ApplicationTests`](src/test/java/com/example/springboot/ApplicationTests.java) checks that
the web server is a `NettyWebServer`, that `/` returns `Hello world`, that BoringSSL is
available, and (on Linux only) that epoll is available. It runs with the
[Netty leak detector JUnit extension](https://github.com/nettyplus/netty-leak-detector-junit-extension),
which fails the test if Netty reports a buffer leak.

## Cassandra and Testcontainers

[`CassandraIntegrationTest`](src/test/java/com/example/springboot/CassandraIntegrationTest.java)
runs Spring Data Cassandra against a real Apache Cassandra 5.0.9 instance:

- **Testcontainers** starts a `cassandra:5.0.9` container (`org.testcontainers.cassandra.CassandraContainer`)
  once for the test class and removes it afterwards.
- **`@ServiceConnection`** (from `spring-boot-testcontainers`) points Spring Boot's Cassandra
  auto-configuration at the container, so no contact points or ports are configured by hand.
- **[`cassandra/init.cql`](src/test/resources/cassandra/init.cql)** runs when the container
  starts and creates the `playground` keyspace and the `playground.greetings` table.
- The tests use `CassandraTemplate` to insert and read `Greeting` rows (`java.util.UUID` id,
  text message) and assert the results with AssertJ. The table is truncated before each test.

Notes:

- Cassandra is a **test-only** dependency; the application itself does not connect to Cassandra.
  `ApplicationTests` turns off `CassandraAutoConfiguration` so it does not need a running
  Cassandra.
- `testcontainers-cassandra` depends on the legacy DataStax 3.x driver
  (`com.datastax.cassandra`). It is excluded in `pom.xml`, so only the Apache Cassandra Java
  driver 4.x is on the classpath. That driver keeps the `com.datastax.oss.driver` package names.

## OpenRewrite

The [OpenRewrite Spring Boot 4 recipes](https://docs.openrewrite.org/recipes/java/spring/boot4)
automate migrating a Spring Boot 3.x project to Spring Boot 4.
