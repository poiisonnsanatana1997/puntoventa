#!/bin/bash
# PuntoVenta Build Script - Java 8 Only

PROJECT_DIR="C:/Users/mauricio.perez/Documents/Mauricio DS/Desarrollo/PuntoVenta"
JAVA8_HOME="C:/Program Files/Java/jre1.8.0_491"
JDK17_HOME="C:/Program Files/Java/jdk-17"

echo "=== PuntoVenta Build (Java 8) ==="

# Verify Java 8 is available
if [ ! -f "$JAVA8_HOME/bin/java.exe" ]; then
    echo "ERROR: Java 8 not found at $JAVA8_HOME"
    exit 1
fi

echo "Using Java 8 at: $JAVA8_HOME"
echo "Using JDK 17 compiler (target 8) at: $JDK17_HOME"

# Clean previous builds
echo "Cleaning..."
rm -rf "$PROJECT_DIR/build/classes" "$PROJECT_DIR/dist/PuntoVenta.jar"
mkdir -p "$PROJECT_DIR/build/classes"

# Compile with Java 8 target
echo "Compiling..."
cd "$PROJECT_DIR"
find src -name "*.java" -print0 | xargs -0 "$JDK17_HOME/bin/javac" \
    -target 8 \
    -source 8 \
    -encoding UTF-8 \
    -cp "lib/mysql-connector-java-5.1.47-bin.jar;lib/jcalendar-1.4.jar" \
    -sourcepath src \
    -d build/classes

# Verify class versions
echo "Verifying class files are Java 8..."
MAJOR_VER=$("$JDK17_HOME/bin/javap" -v "build/classes/Ventas/ticket.class" 2>/dev/null | grep "major version" | awk '{print $3}')
if [ "$MAJOR_VER" = "52" ]; then
    echo "Class version: $MAJOR_VER (Java 8) OK"
else
    echo "ERROR: Class version is $MAJOR_VER, expected 52 (Java 8)"
    exit 1
fi

# Copy libraries to dist
echo "Preparing dist..."
mkdir -p "$PROJECT_DIR/dist/lib"
cp "lib/mysql-connector-java-5.1.47-bin.jar" "$PROJECT_DIR/dist/lib/"
cp "lib/jcalendar-1.4.jar" "$PROJECT_DIR/dist/lib/"
cp -r imagenes "$PROJECT_DIR/dist/"

# Create manifest with CRLF
printf "Manifest-Version: 1.0\r\nClass-Path: lib/mysql-connector-java-5.1.47-bin.jar lib/jcalendar-1.4.jar\r\nMain-Class: Vistas.Login\r\n\r\n" > "$PROJECT_DIR/dist/PuntoVenta.mf"

# Create JAR
echo "Creating JAR..."
"$JDK17_HOME/bin/jar" cfm dist/PuntoVenta.jar dist/PuntoVenta.mf -C build/classes .

echo ""
echo "=== Build Complete ==="
echo "JAR: dist/PuntoVenta.jar"
echo ""
echo "To run:"
echo "cd dist"
echo "$JAVA8_HOME/bin/java -jar PuntoVenta.jar"