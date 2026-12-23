FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY core/ core/
COPY tools/ tools/
COPY tests/Verificar.java tests/Verificar.java
COPY android/src/main/java/ android/src/main/java/
COPY ios/src/main/java/ ios/src/main/java/
COPY servidor/Servidor.java servidor/Servidor.java
RUN java -Dfile.encoding=UTF-8 tools/Previa.java && javac -encoding UTF-8 -d bin servidor/Servidor.java

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/bin/ bin/
COPY --from=build /app/AgapeChurch.html ./
COPY servidor/web/ servidor/web/
ENV AGAPE_CONTAINER=1 AGAPE_DADOS=/dados/agape PORT=10000
EXPOSE 10000
ENTRYPOINT ["java","-Dfile.encoding=UTF-8","-XX:MaxRAMPercentage=65","-cp","bin","Servidor"]
