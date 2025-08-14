# Jena Nemo Integration

This project integrates the Nemo datalog reasoner as a custom inference engine within Apache Jena Fuseki, enabling direct in-memory reasoning without HTTP calls.

## Overview

The integration provides:
- **Direct Memory Access**: Inferred triples appear as regular triples in Jena's Graph interface
- **Transparent Integration**: SPARQL queries automatically include inferred triples  
- **No HTTP Overhead**: Reasoning happens in-memory within the Java process
- **Standard Jena Interface**: Works with existing Jena/Fuseki tools and APIs
- **Configurable**: Use Jena's assembler framework for configuration

## Architecture

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Fuseki API    │    │  Jena Reasoner  │    │  Nemo Engine    │
│   (SPARQL)      │◄──►│   Interface     │◄──►│   (Rust/JNI)    │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │
         │              ┌─────────────────┐              │
         │              │  NemoInfGraph   │              │
         └─────────────►│ (Jena Graph +   │◄─────────────┘
                        │  Nemo Results)  │
                        └─────────────────┘
```

## Components

### Core Classes

1. **NemoReasonerFactory** - Creates Nemo reasoner instances
2. **NemoReasoner** - Implements Jena's Reasoner interface
3. **NemoInfGraph** - Provides transparent access to base + inferred triples
4. **NemoEngineJNI** - JNI bridge to Rust-based Nemo engine
5. **NemoDataConverter** - Converts between Jena triples and Nemo facts

### Configuration

- **Assembler-based**: Configure via RDF using Jena's assembler framework
- **Programmatic**: Direct API usage for custom setups
- **Fuseki Integration**: Deploy as reasoning-enabled endpoints

## Building

### Prerequisites

- Java 11+
- Rust toolchain
- Maven 3.6+

### Build Steps

1. **Build the native library:**
   ```bash
   cd ../nemo
   cargo build --release -p nemo-jni
   ```

2. **Build the Java integration:**
   ```bash
   mvn clean compile
   ```

3. **Run tests:**
   ```bash
   mvn test
   ```

## Usage

### Programmatic Usage

```java
// Initialize Nemo reasoner
NemoReasonerInit.init();

// Create configuration with rules
Model configModel = ModelFactory.createDefaultModel();
Resource config = configModel.createResource();
config.addProperty(NemoReasonerFactory.RULES_TEXT, """
    @export grandparent .
    grandparent(?x, ?z) :- parent(?x, ?y), parent(?y, ?z) .
    """);

// Create reasoner and inference graph
NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
Reasoner reasoner = factory.create(config);
InfGraph infGraph = reasoner.bind(baseModel.getGraph());

// Query includes both base and inferred triples
Model infModel = ModelFactory.createModelForGraph(infGraph);
// ... SPARQL queries work normally
```

### Configuration-Based Usage

**fuseki-config.ttl:**
```turtle
@prefix ja: <http://jena.hpl.hp.com/2005/11/Assembler#> .
@prefix nemo: <http://nemo.org/reasoner#> .

:service fuseki:Service ;
    fuseki:name "nemo-reasoned" ;
    fuseki:dataset :dataset .

:dataset ja:DatasetTxnMem ;
    ja:defaultGraph :infGraph .

:infGraph ja:InfModel ;
    ja:reasoner :nemoReasoner ;
    ja:baseModel :baseModel .

:nemoReasoner nemo:NemoReasoner ;
    nemo:rulesFile "rules.rls" ;
    nemo:generateRDFSRules true .

:baseModel ja:MemoryModel ;
    ja:data <file:data.ttl> .
```

**Start Fuseki:**
```java
FusekiServer server = FusekiServer.create()
    .port(3030)
    .parseConfigFile("fuseki-config.ttl")
    .build();
server.start();
```

### Nemo Rules Format

Rules are written in Nemo's datalog syntax:

```datalog
% Basic transitivity
@export subClassOf .
subClassOf(?x, ?z) :- subClassOf(?x, ?y), subClassOf(?y, ?z) .

% Type inference
@export type .
type(?x, ?y) :- type(?x, ?z), subClassOf(?z, ?y) .

% Family relationships
@export grandparent .
grandparent(?x, ?z) :- parent(?x, ?y), parent(?y, ?z) .
```

## Configuration Properties

### Nemo Reasoner Properties

- `nemo:rulesFile` - Path to Nemo rules file
- `nemo:rulesText` - Inline Nemo rules
- `nemo:generateRDFSRules` - Auto-generate basic RDFS rules
- `nemo:derivationLogging` - Enable derivation tracking

### Assembler Types

- `nemo:NemoReasoner` - Nemo reasoner configuration
- `nemo:NemoInfGraph` - Inference graph with Nemo reasoning
- `nemo:NemoDataset` - Dataset with Nemo-based inference

## Examples

See the `examples/` directory:

- `sample-data.ttl` - Sample RDF data
- `sample-rules.rls` - Sample Nemo rules
- `fuseki-config.ttl` - Fuseki configuration
- `FusekiNemoExample.java` - Complete usage example

## Data Conversion

The integration handles conversion between Jena's RDF model and Nemo's datalog facts:

- **URIs** → Nemo constants or quoted strings
- **Literals** → Appropriate Nemo data types
- **Triples** → Binary predicates: `predicate(subject, object)`
- **RDFS/OWL** → Corresponding datalog rules

## Performance Considerations

- **JNI Overhead**: Minimal for bulk operations
- **Memory Usage**: Shared between Java and Rust heaps
- **Reasoning**: Performed once, results cached
- **Incremental**: Supports rebinding for data changes

## Limitations

- **Rule Language**: Limited to Nemo's datalog syntax
- **Native Library**: Requires platform-specific builds
- **Derivation Tracking**: Not fully implemented
- **Dynamic Rules**: Limited runtime rule modification

## Integration with Fuseki

The integration provides standard Fuseki endpoints:

- `GET /sparql` - SPARQL queries (includes inferred triples)
- `POST /update` - SPARQL updates
- `GET/POST/PUT/DELETE /data` - Graph Store Protocol

All operations transparently include inferred triples without requiring special syntax or HTTP headers.

## Troubleshooting

### Common Issues

1. **Native Library Not Found**
   - Ensure `libnemo_jni.so` is in Java library path
   - Check that Rust build completed successfully

2. **Rules Parsing Errors**
   - Validate Nemo syntax using standalone Nemo CLI [[memory:5968190]]
   - Check for proper `@import`/`@export` declarations

3. **Memory Issues**
   - Monitor both Java heap and Rust memory usage
   - Use `NemoEngineJNI.dispose()` to free native resources

### Logging

Enable debug logging:
```xml
<logger name="org.apache.jena.reasoner.nemo" level="DEBUG"/>
```

## Contributing

1. Ensure native library builds correctly
2. Add test cases for new functionality
3. Update documentation for API changes
4. Follow Jena code conventions

## License

This integration follows the same license terms as Apache Jena.
