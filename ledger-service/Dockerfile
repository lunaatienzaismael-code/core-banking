# Build from the repository root:
#   docker build -f ledger-service/Dockerfile -t ledgerflow/ledger-service .

# ---- build stage ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Dependency layer: changes only when a POM or the wrapper changes.
COPY mvnw ./
COPY .mvn .mvn
COPY scripts/docker-proxy.sh scripts/
COPY pom.xml ./
COPY architecture-rules/pom.xml architecture-rules/
COPY messaging-contracts/pom.xml messaging-contracts/
COPY messaging-support/pom.xml messaging-support/
COPY ledger-service/pom.xml ledger-service/
# Every module the parent POM lists must have its POM, even when it is not built.
COPY payment-service/pom.xml payment-service/
COPY risk-service/pom.xml risk-service/
RUN --mount=type=secret,id=proxy_ca,required=false \
    . scripts/docker-proxy.sh && ./mvnw -B -q -pl ledger-service -am dependency:go-offline

COPY architecture-rules/src architecture-rules/src
COPY messaging-contracts/src messaging-contracts/src
COPY messaging-support/src messaging-support/src
COPY ledger-service/src ledger-service/src
RUN --mount=type=secret,id=proxy_ca,required=false \
    . scripts/docker-proxy.sh && ./mvnw -B -q -pl ledger-service -am package -DskipTests -Dspotless.check.skip=true -Djacoco.skip=true \
 && java -Djarmode=tools -jar ledger-service/target/ledger-service.jar extract --destination /workspace/extracted

# ---- runtime stage ----
FROM eclipse-temurin:21-jre
RUN groupadd --system ledger && useradd --system --gid ledger ledger
WORKDIR /app
COPY --from=build /workspace/extracted/lib lib
COPY --from=build /workspace/extracted/ledger-service.jar ledger-service.jar
USER ledger
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "ledger-service.jar"]
