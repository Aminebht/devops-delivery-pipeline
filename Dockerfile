FROM eclipse-temurin:17-jre-jammy

WORKDIR /app
COPY target/tpFoyer-17-0.0.1-SNAPSHOT.jar app.jar
RUN mkdir -p /app/logs && chown 10001:10001 /app/logs

USER 10001:10001
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
