FROM amazoncorretto:25 AS build
WORKDIR /build
COPY gradle gradle
COPY gradlew settings.gradle build.gradle ./
RUN java -cp gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain --no-daemon dependencies --configuration runtimeClasspath
COPY src/main src/main
RUN java -cp gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain --no-daemon bootJar

FROM amazoncorretto:25
WORKDIR /app
COPY --from=build /build/build/libs/*.jar app.jar
ENTRYPOINT ["java","-jar","app.jar"]
