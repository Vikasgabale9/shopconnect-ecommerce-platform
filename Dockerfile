# Build one runnable Spring Boot module from the Maven reactor.
# Example: docker build --build-arg APP_MODULE=product-service -t commerceflow/product-service:local .
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./pom.xml
COPY event-contracts/pom.xml ./event-contracts/pom.xml
COPY auth-service/pom.xml ./auth-service/pom.xml
COPY service-registry/pom.xml ./service-registry/pom.xml
COPY api-gateway/pom.xml ./api-gateway/pom.xml
COPY product-service/pom.xml ./product-service/pom.xml
COPY order-service/pom.xml ./order-service/pom.xml
COPY inventory-service/pom.xml ./inventory-service/pom.xml
COPY payment-service/pom.xml ./payment-service/pom.xml
COPY event-contracts/src ./event-contracts/src
COPY auth-service/src ./auth-service/src
COPY service-registry/src ./service-registry/src
COPY api-gateway/src ./api-gateway/src
COPY product-service/src ./product-service/src
COPY order-service/src ./order-service/src
COPY inventory-service/src ./inventory-service/src
COPY payment-service/src ./payment-service/src
ARG APP_MODULE
RUN test -n "$APP_MODULE" && mvn -B -pl "$APP_MODULE" -am -DskipTests package \
    && test -f "/workspace/${APP_MODULE}/target/${APP_MODULE}-0.1.0-SNAPSHOT.jar"

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app
ARG APP_MODULE
COPY --from=build --chown=spring:spring /workspace/${APP_MODULE}/target/${APP_MODULE}-0.1.0-SNAPSHOT.jar /app/app.jar
USER spring:spring
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+UseContainerSupport"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
