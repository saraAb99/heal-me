FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY HealMeServer.java .

RUN javac --add-modules jdk.httpserver HealMeServer.java

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "HealMeServer"]
