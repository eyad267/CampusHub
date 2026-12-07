FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/ ./backend/
RUN cd backend \
 && rm -f src/main/resources/application-local.properties \
 && mvn -q -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=Africa/Cairo \
    JAVA_TOOL_OPTIONS="-Xmx300m -XX:+UseSerialGC -Duser.timezone=Africa/Cairo"
COPY --from=build /app/backend/target/*.jar app.jar
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
