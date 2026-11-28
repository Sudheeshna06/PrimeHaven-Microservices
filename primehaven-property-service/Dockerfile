# ---- Build Stage ----
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -q
COPY src/ src/
RUN ./mvnw package -DskipTests -q

# ---- Runtime Stage ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S primehaven && adduser -S primehaven -G primehaven
COPY --from=build /app/target/*.jar app.jar
RUN chown primehaven:primehaven app.jar
USER primehaven
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
