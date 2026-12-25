# Stage 1: build
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package
# Stage 2: run (small JRE image, non-root)
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd -m stockflow
USER stockflow
COPY --from=build /app/target/stockflow-backend-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
