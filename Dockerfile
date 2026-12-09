FROM node:20-alpine AS frontend-build
WORKDIR /workspace/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend-build
WORKDIR /workspace/backend
COPY backend/pom.xml ./
COPY backend/src ./src
COPY --from=frontend-build /workspace/frontend/dist ./src/main/resources/static
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends postgresql-client restic rclone \
    && rm -rf /var/lib/apt/lists/*
COPY --from=backend-build /workspace/backend/target/gigged-api-0.1.0-SNAPSHOT.jar ./app.jar
COPY ops/ ./ops/
RUN chmod 755 ./ops/backup.sh ./ops/restore.sh
ENV SPRING_PROFILES_ACTIVE=production
EXPOSE 8080
CMD ["java", "-Duser.timezone=UTC", "-jar", "/app/app.jar"]
