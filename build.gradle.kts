plugins {
    id("java")
    id("application")
    id("com.diffplug.spotless") version "7.0.2"
}

group = "org.example"
version = "1.0-SNAPSHOT"

application {
    mainClass.set("org.Main")
}

tasks.named<JavaExec>("run") {
    jvmArgs = listOf("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.yaml:snakeyaml:2.3")
    implementation("org.apache.pdfbox:pdfbox:3.0.3")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

spotless {
    java {
        googleJavaFormat("1.36.1")
        removeUnusedImports()
    }
}