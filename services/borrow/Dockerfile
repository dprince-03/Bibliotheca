# syntax=docker/dockerfile:1
# Pin the image tags (and digests in CI) you test with.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN ./gradlew --no-daemon dependencies > /dev/null
COPY src ./src
RUN ./gradlew --no-daemon bootJar \
 && java -Djarmode=tools -jar build/libs/*.jar extract --layers --launcher --destination /app

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
# /otel is made first: ADD --chmod would give a folder it creates the file mode, with no x bit.
RUN useradd --system --uid 10001 app && mkdir /otel
ADD --chmod=644 https://repo1.maven.org/maven2/io/opentelemetry/javaagent/opentelemetry-javaagent/2.34.0/opentelemetry-javaagent-2.34.0.jar /otel/opentelemetry-javaagent.jar
COPY --from=build /app/dependencies/ ./
COPY --from=build /app/spring-boot-loader/ ./
COPY --from=build /app/snapshot-dependencies/ ./
COPY --from=build /app/application/ ./
ENV JAVA_TOOL_OPTIONS="-javaagent:/otel/opentelemetry-javaagent.jar -XX:MaxRAMPercentage=40"
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
