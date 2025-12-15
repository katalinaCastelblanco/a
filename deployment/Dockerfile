FROM #{amazoncorretto_21_al2023}#
LABEL version="#{Build.BuildNumber}#"  description=""
EXPOSE 8080
COPY --chown=#{amazoncorretto_21_al2023-user}#:#{amazoncorretto_21_al2023-user}#  MsTransarSen.jar app.jar
COPY --chown=#{amazoncorretto_21_al2023-user}#:#{amazoncorretto_21_al2023-user}# io/opentelemetry/javaagent/opentelemetry-javaagent/1.26.0/opentelemetry-javaagent-1.26.0.jar opentelemetry-javaagent-1.26.0.jar
ENV JAVA_OPTS="-javaagent:./opentelemetry-javaagent-1.26.0.jar -XX:+UseContainerSupport -Djava.security.egd=file:/dev/./urandom"
USER #{amazoncorretto_21_al2023-user}#
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar app.jar"]