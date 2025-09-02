#!/bin/bash
# Quiet version of Fuseki launcher with minimal output

# Run the Java application and filter output to only show essential messages
java -Djava.library.path=target/classes -cp "target/jena-nemo-integration-1.0.0-SNAPSHOT.jar:$(mvn dependency:build-classpath -Dmdep.outputFile=/dev/stdout -q 2>/dev/null)" org.apache.jena.reasoner.nemo.FusekiLauncher examples/sample-data.ttl examples/sample-rules.rls 3030 2>&1 | grep -v "DEBUG\|INFO"
