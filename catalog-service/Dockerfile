FROM maven:3.9.11-eclipse-temurin-17 AS builder
WORKDIR /workspace
COPY . .
RUN mvn -pl catalog-service -am -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=builder /workspace/catalog-service/target/catalog-service-1.0.0.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
