FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src ./src
RUN ./mvnw -B -q -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /app/target/everywhere-backend-0.0.1-SNAPSHOT.jar everywhere-backend.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","everywhere-backend.jar"]
