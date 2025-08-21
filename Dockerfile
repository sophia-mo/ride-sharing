# Backend build stage
FROM maven:3.9-amazoncorretto-17 AS backend-build

WORKDIR /app/backend

COPY backend/pom.xml .
RUN mvn dependency:go-offline

COPY backend/ .
RUN mvn clean package -DskipTests

# Production stage
FROM tomcat:10.0.27-jre17

# Copy backend WAR file
COPY --from=backend-build /app/backend/target/gof-1.0-SNAPSHOT.war $CATALINA_HOME/webapps/gof.war

# Expose the port
EXPOSE 8080

# Start Tomcat
CMD ["catalina.sh", "run"]