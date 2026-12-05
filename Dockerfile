FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY . .
WORKDIR /app/backend
RUN javac Server.java
CMD ["java", "Server"]