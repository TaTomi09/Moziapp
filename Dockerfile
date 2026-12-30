FROM eclipse-temurin:25-jdk

WORKDIR /app

COPY . .

RUN javac --add-modules jdk.httpserver moziszerver.java

EXPOSE 10000

CMD ["java", "--add-modules", "jdk.httpserver", "moziszerver"]