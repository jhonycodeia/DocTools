FROM eclipse-temurin:25-jre
ARG MODULO
WORKDIR /app
COPY servicios/${MODULO}/target/${MODULO}-1.0.0-SNAPSHOT.jar /app/aplicacion.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/aplicacion.jar"]
