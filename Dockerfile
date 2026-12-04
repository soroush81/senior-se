# syntax=docker/dockerfile:1
# Single image: the React SPA is built first and served as static files by the Spring Boot app.

FROM node:24-alpine AS frontend
WORKDIR /src/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-25 AS backend
WORKDIR /src/backend
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
COPY --from=frontend /src/frontend/dist ./src/main/resources/static
# Tests run in CI (they need Docker for Testcontainers); the image build only packages.
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 ega
WORKDIR /app
COPY --from=backend /src/backend/target/*.jar app.jar
# Syllabus + lessons (curriculum-as-code, ADR-0005); imported idempotently at startup.
COPY curriculum/ /app/curriculum/
ENV EGA_CURRICULUM_DIR=/app/curriculum
USER ega
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=60"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
