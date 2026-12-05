FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy the web folder contents
COPY web/. /usr/local/tomcat/webapps/ROOT/

# Copy your compiled classes and libs
COPY app_build/web/WEB-INF/classes /usr/local/tomcat/webapps/ROOT/WEB-INF/classes
COPY app_build/web/WEB-INF/lib /usr/local/tomcat/webapps/ROOT/WEB-INF/lib

# Copy the PostgreSQL driver to Tomcat's lib folder
COPY web/WEB-INF/lib/postgresql-42.7.3.jar /usr/local/tomcat/lib/

# 🚨 FIX: Change Tomcat's port to use Render's PORT environment variable (defaults to 10000) 🚨
RUN sed -i 's/port="8080"/port="${PORT:-10000}"/' /usr/local/tomcat/conf/server.xml

EXPOSE 10000
CMD ["catalina.sh", "run"]