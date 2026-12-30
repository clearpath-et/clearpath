# syntax=docker/dockerfile:1

FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY db ./db
COPY clearpath-api/pom.xml ./clearpath-api/pom.xml
COPY clearpath-api/src ./clearpath-api/src
WORKDIR /workspace/clearpath-api
RUN mvn -B -DskipTests package

FROM tomcat:10.1-jre17-temurin
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && rm -rf /usr/local/tomcat/webapps/* \
    && groupadd --system clearpath \
    && useradd --system --gid clearpath --home-dir /usr/local/tomcat clearpath \
    && mkdir -p /var/clearpath/certificates \
    && chown -R clearpath:clearpath /usr/local/tomcat /var/clearpath
COPY --from=build --chown=clearpath:clearpath /workspace/clearpath-api/target/clearpath-api.war /usr/local/tomcat/webapps/ROOT.war
USER clearpath
ENV CATALINA_OPTS="-Djava.security.egd=file:/dev/./urandom"
ENV CLEARPATH_CERT_DIR=/var/clearpath/certificates
EXPOSE 8080
HEALTHCHECK --interval=20s --timeout=5s --start-period=40s --retries=5 \
  CMD curl -fsS http://127.0.0.1:8080/api/health || exit 1
CMD ["catalina.sh", "run"]
