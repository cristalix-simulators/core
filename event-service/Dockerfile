FROM eclipse-temurin:25-jre

WORKDIR /app

COPY event-service/build/libs/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]