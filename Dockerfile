FROM tomcat:10.1-jdk17-temurin

RUN rm -rf /usr/local/tomcat/webapps/*

COPY web /usr/local/tomcat/webapps/ROOT
COPY build/web/WEB-INF/classes /usr/local/tomcat/webapps/ROOT/WEB-INF/classes
COPY build/web/WEB-INF/lib /usr/local/tomcat/webapps/ROOT/WEB-INF/lib

EXPOSE 8080
CMD ["catalina.sh", "run"]