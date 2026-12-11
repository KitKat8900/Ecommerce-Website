# ---- Stage 1: build the WAR ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

# ---- Stage 2: run it on Tomcat ----
FROM tomcat:9.0-jdk17
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/target/*.war /usr/local/tomcat/webapps/ROOT.war
ENV MARKETNEST_DB_PATH=/data/marketnest.db

# database lives on a volume so data survives rebuilds, seeded from the war on first start
ENV MARKETNEST_DB=/data/marketnest.db
RUN mkdir -p /data
VOLUME /data

EXPOSE 8080
CMD ["catalina.sh", "run"]
