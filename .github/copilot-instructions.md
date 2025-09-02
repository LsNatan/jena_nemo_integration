# Copilot Instructions

## Compilation Guidelines

### Rust Code Changes (Nemo Project)
After each change to Rust source files in the `nemo/` project:
1. Compile with cargo to build the library and ensure the changes are syntactically correct
2. Run: `cargo build --release` or `cargo check` in the appropriate nemo subdirectory
3. The Rust code compiles to a library (`.so` file on Linux) that is used by the Java integration layer

### Java Code Changes
After each change to Java source files:
1. Compile with Maven to ensure the changes are syntactically correct and build successfully
2. Run: ` mvn package -DskipTests` or `mvn clean compile` in the workspace root directory

## Project Structure
This workspace contains:
- **nemo/**: Rust-based Nemo engine and related components
- **jena/**: Apache Jena framework
- **ws.root/**: Java integration layer between Nemo and Jena

## Development Workflow
1. Make changes to source code
2. Compile immediately after changes (see guidelines above)
3. Test functionality
4. Commit changes only after successful compilation

## Notes
- The Nemo engine is invoked with: `./target/release/nmo my_examples/my_rules.rls -D ./my_examples/ -o`
- Rust code compiles to a shared library (`.so` file) that is loaded by the Java JNI layer
- Ensure all dependencies are properly installed before compilation
- Check for any linter warnings or errors during compilation
- After Rust library changes, the Java code may need to be recompiled to pick up the new library
