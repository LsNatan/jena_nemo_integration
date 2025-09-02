cd ../nemo
cargo build --release
cd ../ws
mvn clean package -DskipTests