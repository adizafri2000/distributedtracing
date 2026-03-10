FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app

# Copy parent pom
COPY pom.xml .
# Install parent pom (non-recursive) so child modules can resolve it
RUN mvn install -N

# Copy service source
COPY service-b/pom.xml service-b/
COPY service-b/src service-b/src

# Build service, skip tests for faster image builds
WORKDIR /app/service-b
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/service-b/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
