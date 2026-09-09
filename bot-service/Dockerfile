FROM eclipse-temurin:25-jre

WORKDIR /app

COPY entrypoint.sh entrypoint.sh
COPY jvm.options jvm.options
COPY build/libs/*.jar app.jar

RUN chmod +x entrypoint.sh

ENTRYPOINT ["./entrypoint.sh"]
