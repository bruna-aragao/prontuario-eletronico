FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY api/pom.xml api/pom.xml
COPY desktop/pom.xml desktop/pom.xml
RUN mvn -B -pl api -am dependency:go-offline
COPY api/src api/src
RUN mvn -B -pl api -am package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring
COPY --from=build /app/api/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
