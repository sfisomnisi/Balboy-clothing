FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Create the ROOT directory
RUN mkdir -p /usr/local/tomcat/webapps/ROOT

# Copy the contents of your web folder into Tomcat's ROOT
COPY web/. /usr/local/tomcat/webapps/ROOT/

# Copy your compiled Java classes and libraries
COPY app_build/web/WEB-INF/classes /usr/local/tomcat/webapps/ROOT/WEB-INF/classes
COPY app_build/web/WEB-INF/lib /usr/local/tomcat/webapps/ROOT/WEB-INF/lib

EXPOSE 8080
CMD ["catalina.sh", "run"]