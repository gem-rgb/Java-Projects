FROM eclipse-temurin:17-jdk AS build
WORKDIR /build
COPY src ./src
RUN mkdir -p classes && javac --add-modules jdk.httpserver -d classes src/main/java/*.java

FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /build/classes ./classes
COPY --chown=10001:10001 public ./public
COPY --chown=10001:10001 data ./data

USER 10001:10001
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
  CMD java -cp classes HealthCheck || exit 1

CMD ["java", "-cp", "classes", "CloudScopeServer"]
