FROM maven:3-eclipse-temurin-21-alpine AS development

WORKDIR /workspace
COPY apps/api/.mvn/ apps/api/.mvn/
COPY apps/api/mvnw apps/api/mvnw
COPY apps/api/pom.xml apps/api/pom.xml
COPY contracts/ contracts/
RUN chmod +x apps/api/mvnw \
    && ./apps/api/mvnw -B -f apps/api/pom.xml dependency:go-offline

COPY apps/api/src/ apps/api/src/
WORKDIR /workspace/apps/api
EXPOSE 8080
CMD ["./mvnw", "-B", "spring-boot:run"]

FROM development AS build
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine AS production
WORKDIR /app
COPY --from=build /workspace/apps/api/target/api-0.0.1-SNAPSHOT.jar /app/app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
