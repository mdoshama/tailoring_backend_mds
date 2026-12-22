# The API as one small image. Build:  docker build -t mds-tailor-api .
# The live site is started with deploy/docker-compose.prod.yml, which builds this for you.

FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
# The build files first, so the downloaded libraries are reused until pom.xml changes.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
# Tests run in CI, where there is a database; this only packages.
RUN ./mvnw -B -q -DskipTests package && cp target/*.jar /app.jar

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 --home-dir /app --shell /usr/sbin/nologin app \
    && mkdir -p /app /data/uploads && chown -R app:app /app /data
WORKDIR /app
COPY --from=build --chown=app:app /app.jar app.jar
USER app
ENV SPRING_PROFILES_ACTIVE=prod \
    MEDIA_DIR=/data/uploads \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
