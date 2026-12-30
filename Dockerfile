# syntax=docker/dockerfile:1

FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle gradle
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon --version
COPY src src
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar
RUN java -Djarmode=tools -jar build/libs/recipes-api.jar extract --layers --launcher --destination extracted

FROM eclipse-temurin:25-jre
# A numeric UID, so platforms that enforce "run as non-root" (e.g. Kubernetes runAsNonRoot) can verify it.
RUN groupadd --system --gid 10001 app && useradd --system --uid 10001 --gid app --no-create-home app
WORKDIR /app
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
USER 10001:10001
# 8080: the API. 8081: health, info and metrics.
EXPOSE 8080 8081
# Readiness over the management port, using bash's /dev/tcp so the image needs no extra tools.
# Healthy means the probe answers 200; it answers 503 when the application isn't ready.
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=3 \
  CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/8081 && printf 'GET /actuator/health/readiness HTTP/1.0\\r\\nHost: localhost\\r\\n\\r\\n' >&3 && head -n 1 <&3 | grep -q ' 200 '"]
# Size the heap from the container's memory limit rather than the JVM's 25% default.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "org.springframework.boot.loader.launch.JarLauncher"]
