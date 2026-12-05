FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy everything from your web folder directly into Tomcat's ROOT
COPY web/. /usr/local/tomcat/webapps/ROOT/

# Copy your compiled classes and libs from the renamed app_build folder
COPY app_build/web/WEB-INF/classes /usr/local/tomcat/webapps/ROOT/WEB-INF/classes
COPY app_build/web/WEB-INF/lib /usr/local/tomcat/webapps/ROOT/WEB-INF/lib

EXPOSE 8080
CMD ["catalina.sh", "run"]