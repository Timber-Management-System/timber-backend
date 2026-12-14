# Production image. Build: docker build -t timber-backend .
# Stage 1 builds the jar with the Maven wrapper; stage 2 runs it on a JRE as a non-root user.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -ntp package -DskipTests && cp target/timber-backend-*.jar /src/app.jar

FROM eclipse-temurin:17-jre
RUN groupadd --system timber && useradd --system --gid timber --home /app timber \
    && mkdir -p /app /var/lib/timbertrack/files && chown -R timber:timber /app /var/lib/timbertrack
WORKDIR /app
COPY --from=build /src/app.jar /app/app.jar
USER timber
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Duser.timezone=UTC"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
