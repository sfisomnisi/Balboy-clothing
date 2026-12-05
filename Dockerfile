FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy your web folder contents to ROOT
COPY web/. /usr/local/tomcat/webapps/ROOT/

# Copy your compiled classes and libs
COPY app_build/web/WEB-INF/classes /usr/local/tomcat/webapps/ROOT/WEB-INF/classes
COPY app_build/web/WEB-INF/lib /usr/local/tomcat/webapps/ROOT/WEB-INF/lib

# 🚨 CRITICAL FIX: Copy the PostgreSQL driver to Tomcat's global lib folder
COPY app_build/web/WEB-INF/lib/postgresql-42.7.3.jar /usr/local/tomcat/lib/postgresql-42.7.3.jar

EXPOSE 8080
CMD ["catalina.sh", "run"]