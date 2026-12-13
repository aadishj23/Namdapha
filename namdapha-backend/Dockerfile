FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/namdapha-backend-0.0.1-SNAPSHOT.jar app.jar

# Vercel sends traffic to port 80 unless PORT is overridden in the project settings
ENV PORT=80
EXPOSE 80

# TieredStopAtLevel=1 trades peak speed for faster startup (shorter cold starts)
ENTRYPOINT ["java", "-XX:TieredStopAtLevel=1", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
