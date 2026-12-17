# syntax=docker/dockerfile:1
FROM node:24-bookworm-slim AS ui
WORKDIR /ui
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build && npm test

FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /project
COPY LICENSE ./
COPY backend/ ./backend/
WORKDIR /project/backend
COPY --from=ui /ui/dist/ ./src/main/resources/static/
# Maven also packages a standalone CLI. Only ship the web application.
RUN mvn --batch-mode --no-transfer-progress clean verify \
    && mv "$(find target -maxdepth 1 -name '*.jar' ! -name '*-cli.jar')" /app.jar

FROM eclipse-temurin:21-jre-noble
WORKDIR /app
COPY --from=build /app.jar ./app.jar
ENV SPRING_PROFILES_ACTIVE=prod
USER 10001:10001
EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl --fail --silent --show-error --max-time 4 "http://127.0.0.1:${PORT:-8081}/api/health" || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=55", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
