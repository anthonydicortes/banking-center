# syntax=docker/dockerfile:1
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY gradlew build.gradle ./
# gradlew puede traer finales de linea de Windows (CRLF), que Linux no ejecuta.
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
# Solo este modulo: el settings.gradle completo incluye los demas servicios y pruebas-karate, que no se copian.
RUN printf "rootProject.name = 'banking-center'\\ninclude '%s'\\n" customer-service > settings.gradle
COPY gradle gradle
COPY customer-service customer-service
RUN ./gradlew --no-daemon :customer-service:bootJar -x test

FROM eclipse-temurin:25-jre
WORKDIR /app
# curl para el healthcheck del compose (la imagen JRE no trae wget ni curl).
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
RUN addgroup --system app && adduser --system --ingroup app app && mkdir /data && chown app:app /data
USER app
COPY --from=build /workspace/customer-service/build/libs/customer-service.jar app.jar
VOLUME /data
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
