FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy the web folder contents
COPY web/. /usr/local/tomcat/webapps/ROOT/

# Copy your compiled classes and libs
COPY app_build/web/WEB-INF/classes /usr/local/tomcat/webapps/ROOT/WEB-INF/classes
COPY app_build/web/WEB-INF/lib /usr/local/tomcat/webapps/ROOT/WEB-INF/lib

# 🚨 COPY THE DRIVER DIRECTLY TO TOMCAT'S GLOBAL LIB FOLDER 🚨
COPY web/WEB-INF/lib/postgresql-42.7.3.jar /usr/local/tomcat/lib/

EXPOSE 8080
CMD ["catalina.sh", "run"]