#!/bin/bash
# Quiet version of Fuseki launcher with minimal output

# Run the Java application and filter output to only show essential messages
java -Djava.library.path=../nemo/target/release \
     -Dlog4j2.configurationFile=log4j2-silent.properties \
     -Dlog4j2.statusLogger.level=off \
     -Dorg.slf4j.simpleLogger.defaultLogLevel=off \
     -Dorg.slf4j.simpleLogger.log.org.apache.jena=off \
     -Dorg.slf4j.simpleLogger.log.org.apache.fuseki=off \
     -Dorg.slf4j.simpleLogger.log.org.eclipse.jetty=off \
     -Dorg.slf4j.simpleLogger.log.io.micrometer=off \
     -Djava.util.logging.config.file=/dev/null \
     -cp "target/jena-nemo-integration-1.0.0-SNAPSHOT.jar:$(mvn dependency:build-classpath -Dmdep.outputFile=/dev/stdout -q 2>/dev/null)" \
     org.apache.jena.reasoner.nemo.FusekiLauncher "$@" 2>&1 | grep -E "(Starting Fuseki|✅|🌐|🔍|📊|Press Ctrl|ERROR|Exception)" || true
