plugins {
    kotlin("jvm") version "1.9.23"
}

group = "com.lyngdorf"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5:1.9.23")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.10.2")
}

kotlin {
    jvmToolchain(8)
}

tasks.test {
    useJUnitPlatform()
}

tasks.register<JavaExec>("runFakeReceiver") {
    group = "application"
    description = "Run a fake Lyngdorf receiver for local integration testing."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("lyngdorf.tools.FakeReceiverServerKt")
    val rawArgs = project.findProperty("fakeReceiverArgs")?.toString()?.trim().orEmpty()
    if (rawArgs.isNotEmpty()) {
        args = rawArgs.split(" ").filter { it.isNotBlank() }
    }
}
