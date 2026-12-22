FROM eclipse-temurin:17-jdk AS builder
WORKDIR /build
COPY lib ./lib
COPY src ./src
RUN find src -name '*.java' > /tmp/sources.txt \
    && mkdir -p /build/out \
    && javac -encoding UTF-8 -source 17 -target 17 -cp "lib/*" -processorpath "lib/*" -d /build/out @/tmp/sources.txt \
    && (cd src && find . -type f ! -name '*.java' -exec cp --parents {} /build/out/ \;) \
    && jar cfe /build/vutrunrobear.jar server.ServerManager -C /build/out .

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=Asia/Ho_Chi_Minh
COPY --from=builder /build/vutrunrobear.jar /app/vutrunrobear.jar
COPY lib /app/lib
RUN mkdir -p /app/log /app/admin /app/panel/logs
EXPOSE 14445
ENTRYPOINT ["java", "-server", "-Xms512m", "-Xmx2g", "-Dfile.encoding=UTF-8", "-Djava.awt.headless=true", "-Duser.timezone=Asia/Ho_Chi_Minh", "-cp", "/app/vutrunrobear.jar:/app/lib/*", "server.ServerManager"]
