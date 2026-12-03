FROM eclipse-temurin:21-jre-noble

WORKDIR /app
COPY target/petclinic.jar petclinic.jar

USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/petclinic.jar"]
