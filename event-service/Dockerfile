FROM eclipse-temurin:25-jre

WORKDIR /app

COPY build/libs/*.jar app.jar

ENTRYPOINT ["java", "-Xms128m", "-Xmx128m", "-jar", "app.jar"]