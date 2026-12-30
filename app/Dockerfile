# The app and the two Log4j jars, built with the JDK alone: no Maven or Gradle, so the build reaches
# nothing but the base images and the repository the jars are fetched from, each checked against
# its SHA-256 before it is used.
#
# LOG4J_VERSION and its two checksums are the vulnerability. 2.14.1 resolves a ${jndi:} lookup in a
# logged value (CVE-2021-44228); the fixed build is 2.17.1, its checksums beside it:
#   log4j-api-2.17.1.jar   b0d8a4c8ab4fb8b1888d0095822703b0e6d4793c419550203da9e69196161de4
#   log4j-core-2.17.1.jar  c967f223487980b9364e94a7c7f9a8a01fd3ee7c19bdbf0b0f9f8cb8511f3d41
ARG JDK_IMAGE=eclipse-temurin:25.0.5.1_2-jdk-noble
ARG JRE_IMAGE=eclipse-temurin:25.0.5.1_2-jre-noble

FROM ${JDK_IMAGE} AS build
# Maven Central by default; the lab passes its own mirror where its network blocks Maven Central.
ARG MAVEN_REPOSITORY_URL=https://repo1.maven.org/maven2
ARG LOG4J_VERSION=2.14.1
ARG LOG4J_API_SHA256=8caf58db006c609949a0068110395a33067a2bad707c3da35e959c0473f9a916
ARG LOG4J_CORE_SHA256=ade7402a70667a727635d5c4c29495f4ff96f061f12539763f6f123973b465b0
WORKDIR /build
COPY Fetch.java App.java ./
RUN set -eu; \
    base="${MAVEN_REPOSITORY_URL%/}/org/apache/logging/log4j"; \
    mkdir lib classes; \
    java Fetch.java "$base/log4j-api/$LOG4J_VERSION/log4j-api-$LOG4J_VERSION.jar" lib/log4j-api.jar "$LOG4J_API_SHA256"; \
    java Fetch.java "$base/log4j-core/$LOG4J_VERSION/log4j-core-$LOG4J_VERSION.jar" lib/log4j-core.jar "$LOG4J_CORE_SHA256"; \
    javac --release 25 -d classes -cp 'lib/*' App.java

FROM ${JRE_IMAGE}
LABEL org.opencontainers.image.source=https://github.com/darrylcauldwell/vulnerable-log4shell-app \
      org.opencontainers.image.description="Deliberately vulnerable to CVE-2021-44228, for lab intrusion detection tests only"
WORKDIR /app
COPY --from=build /build/lib lib
COPY --from=build /build/classes classes
COPY log4j2.xml classes/
# Any user but root, by number, since the image names none; the Deployment runs it read-only.
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:-UsePerfData", "-cp", "classes:lib/*", "App"]
