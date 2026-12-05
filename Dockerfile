# Use a basic Tomcat server with Java 17
FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy your project's web folder to Tomcat
COPY web /usr/local/tomcat/webapps/ROOT

# Copy your compiled Java classes and libraries
COPY build/web/WEB-INF/classes /usr/local/tomcat/webapps/ROOT/WEB-INF/classes
COPY build/web/WEB-INF/lib /usr/local/tomcat/webapps/ROOT/WEB-INF/lib

EXPOSE 8080
CMD ["catalina.sh", "run"]