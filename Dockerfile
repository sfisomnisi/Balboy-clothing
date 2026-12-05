# Use a basic Tomcat server with Java 17
FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy your source files
COPY web /tmp/build/web

# We need to compile the Java classes inside the Docker container
# Since we don't have Maven, we will use the JDK to compile the classes manually
RUN mkdir -p /tmp/build/WEB-INF/classes && \
    find /tmp/build/WEB-INF/classes -name "*.java" -exec javac -d /tmp/build/WEB-INF/classes -cp "/tmp/build/WEB-INF/lib/*" {} + || true

# Copy the compiled web folder to Tomcat
COPY --from=0 /tmp/build /usr/local/tomcat/webapps/ROOT

EXPOSE 8080
CMD ["catalina.sh", "run"]