FROM node:26.15.1-alpine AS frontend
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS backend
WORKDIR /build
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
RUN sed -i 's/\r$//' mvnw && sh mvnw -B -q dependency:go-offline
COPY backend/src src
COPY --from=frontend /build/dist src/main/resources/static
# Tests need Docker for Testcontainers, so they run in CI and on the host, not here.
RUN sh mvnw -B -q package -DskipTests

FROM eclipse-temurin:25.0.5.1_2-jre-noble
RUN useradd --system --no-create-home proofpath
COPY --from=backend /build/target/backend-*.jar /app/proofpath.jar
USER proofpath
# Inside the container the app must accept Docker's forwarded traffic.
ENV SERVER_ADDRESS=0.0.0.0 APP_PORT=8420
EXPOSE 8420
ENTRYPOINT ["java", "-jar", "/app/proofpath.jar"]
