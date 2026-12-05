FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy your source web folder
COPY web /usr/local/tomcat/webapps/ROOT

# Copy the source Java code so we can compile it inside the container
COPY src/java /tmp/src

# Compile the Java code directly inside the container
# (This creates the classes inside Tomcat's WEB-INF/classes folder)
RUN mkdir -p /usr/local/tomcat/webapps/ROOT/WEB-INF/classes && \
    find /tmp/src -name "*.java" > /tmp/sources.txt && \
    javac -d /usr/local/tomcat/webapps/ROOT/WEB-INF/classes \
          -cp "/usr/local/tomcat/webapps/ROOT/WEB-INF/lib/*" \
          @/tmp/sources.txt

EXPOSE 8080
CMD ["catalina.sh", "run"]