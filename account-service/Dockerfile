# syntax=docker/dockerfile:1
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY gradlew build.gradle ./
# Solo este modulo: el settings.gradle completo incluye los demas servicios y pruebas-karate, que no se copian.
RUN printf "rootProject.name = 'banking-center'\\ninclude '%s'\\n" account-service > settings.gradle
COPY gradle gradle
COPY account-service account-service
RUN ./gradlew --no-daemon :account-service:bootJar -x test

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN addgroup --system app && adduser --system --ingroup app app && mkdir /data && chown app:app /data
USER app
COPY --from=build /workspace/account-service/build/libs/account-service.jar app.jar
VOLUME /data
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
