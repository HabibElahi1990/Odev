FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

COPY target/demo-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENV JAVA_OPTS="-Xms512m -Xmx4g"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
