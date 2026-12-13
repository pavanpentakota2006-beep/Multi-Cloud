# Build stage
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S cloudpulse && adduser -S cloudpulse -G cloudpulse
RUN apk add --no-cache wget

COPY --from=builder /app/target/*.jar app.jar
RUN chown cloudpulse:cloudpulse app.jar

USER cloudpulse
EXPOSE 8080

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
