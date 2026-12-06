# Etapa 1: compila com Maven
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Etapa 2: imagem final só com o JRE
FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=America/Fortaleza
COPY --from=build /app/target/notificacao-service-*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
