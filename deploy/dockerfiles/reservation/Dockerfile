FROM docker.m.daocloud.io/library/eclipse-temurin:17-jre-alpine
RUN addgroup -S csrs && adduser -S csrs -G csrs
USER csrs
WORKDIR /app
COPY backend/csrs-services/csrs-reservation/target/*-exec.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx512m", "-Xms256m", "-jar", "app.jar"]
