# ---------- 1) compile your Java code ----------
FROM tomcat:10.1-jdk17-temurin AS build
WORKDIR /src
COPY . .
RUN mkdir -p /out/classes \
 && javac -encoding UTF-8 -cp "/usr/local/tomcat/lib/*:web/WEB-INF/lib/*" -d /out/classes \
      $(find . -name "*.java" -not -path "./build/*" -not -path "./dist/*" -not -path "./test/*")

# ---------- 2) run on Tomcat ----------
FROM tomcat:10.1-jdk17-temurin
RUN rm -rf /usr/local/tomcat/webapps/*

# web pages + libs (the PostgreSQL jar in web/WEB-INF/lib comes with it)
COPY --from=build /src/web/ /usr/local/tomcat/webapps/ROOT/
# compiled classes
COPY --from=build /out/classes/ /usr/local/tomcat/webapps/ROOT/WEB-INF/classes/

# 1) port comes from Render's PORT variable  2) trust Render's proxy (https, real visitor IP)
RUN sed -i 's/port="8080"/port="${port.http}"/' /usr/local/tomcat/conf/server.xml \
 && sed -i 's#</Host>#<Valve className="org.apache.catalina.valves.RemoteIpValve" /></Host>#' /usr/local/tomcat/conf/server.xml

EXPOSE 10000
CMD ["sh", "-c", "CATALINA_OPTS=\"-Dport.http=${PORT:-10000} -Xmx350m\" exec catalina.sh run"]