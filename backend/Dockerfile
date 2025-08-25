# Backend build stage
FROM maven:3.9-amazoncorretto-17 AS backend-build

WORKDIR /app/backend

COPY pom.xml .
RUN mvn dependency:go-offline

COPY . .
RUN mvn clean package -DskipTests

# Production stage
FROM tomcat:10.0.27-jre17

# Copy backend WAR file
COPY --from=backend-build /app/backend/target/gof-1.0-SNAPSHOT.war $CATALINA_HOME/webapps/ROOT.war

# Expose the port
EXPOSE 8080

# Start Tomcat
ENV JAVA_OPTS="-DCONN_URL=${CONN_URL} -DDB_USERNAME=${DB_USERNAME} -DDB_PASSWORD=${DB_PASSWORD} -DDB_SCHEMA=${DB_SCHEMA} -DDB_SSL=${DB_SSL} -DDB_SSLMODE=${DB_SSLMODE}"
CMD ["catalina.sh", "run"]