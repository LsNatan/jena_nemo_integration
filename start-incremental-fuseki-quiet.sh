#!/bin/bash
# Start Fuseki with IncrementalReasoningDatasetGraph for automatic reasoning on INSERT DATA
# This version filters out debug messages by redirecting output

# Run the Java application with proper classpath and silent logging, filtering debug output

#java -Dlog4j2.configurationFile=log4j2-incremental-silent.properties -Dlog4j2.statusLogger.level=OFF -Dlog4j2.debug=false -Dlog4j2.disable.jmx=true -Dorg.slf4j.simpleLogger.defaultLogLevel=error -Dorg.slf4j.simpleLogger.log.org.eclipse.jetty=error -Dorg.slf4j.simpleLogger.log.org.apache.jena=error -Djava.library.path=target/classes -cp "target/jena-nemo-integration-1.0.0-SNAPSHOT.jar:$(mvn dependency:build-classpath -Dmdep.outputFile=/dev/stdout -q 2>/dev/null)" org.apache.jena.reasoner.nemo.IncrementalFusekiLauncher examples/sample-data.ttl examples/sample-rules.rls 3030 2>&1 | grep -v "DEBUG\|qtp\|HttpConnection\|FillInterest\|SocketChannelEndPoint\|HttpParser"
java -Djava.library.path=target/classes -cp "target/jena-nemo-integration-1.0.0-SNAPSHOT.jar:$(mvn dependency:build-classpath -Dmdep.outputFile=/dev/stdout -q 2>/dev/null)" org.apache.jena.reasoner.nemo.IncrementalFusekiLauncher examples/sample-data.ttl examples/sample-rules.rls 3030