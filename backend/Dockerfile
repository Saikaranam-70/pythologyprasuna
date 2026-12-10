FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apk add --no-cache maven && mvn -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S kqm && adduser -S kqm -G kqm
COPY --from=build /app/target/*.jar app.jar
RUN mkdir -p /app/local-dev-storage && chown -R kqm:kqm /app
USER kqm
ENV PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s CMD sh -c 'wget -qO- "http://localhost:${PORT:-8080}/actuator/health" | grep -q "\"status\":\"UP\"" || exit 1'
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]
