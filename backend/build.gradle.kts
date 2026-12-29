plugins {
kotlin("jvm") version "2.2.20"
kotlin("plugin.serialization") version "2.2.20"
id("io.ktor.plugin") version "3.6.2"
}

group = "com.remnantbox"
version = "1.0.0"

application {

mainClass.set("com.remnantbox.backend.ApplicationKt")
}

repositories {
mavenCentral()
}

dependencies {
//ktor server
implementation("io.ktor:ktor-server-core-jvm:3.6.2")
implementation("io.ktor:ktor-server-body-limit-jvm:3.6.2")

implementation("io.ktor:ktor-server-netty-jvm:3.6.2")

//Json serialization

implementation("io.ktor:ktor-server-content-negotiation-jvm:3.6.2")

implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:3.6.2")

//logging and error handling

implementation("io.ktor:ktor-server-call-logging-jvm:3.6.2")

implementation("io.ktor:ktor-server-status-pages-jvm:3.6.2")

implementation("ch.qos.logback:logback-classic:1.5.18")

//postgres

implementation("org.postgresql:postgresql:42.7.7")

//database connection poolling

implementation("com.zaxxer:HikariCP:6.3.0")

//testing

testImplementation("io.ktor:ktor-server-test-host-jvm:3.6.2")

testImplementation(kotlin("test"))

//password security
implementation("de.mkammerer:argon2-jvm:2.11")

//JWT authentication
implementation("io.ktor:ktor-server-auth-jwt-jvm:3.6.2")
implementation("io.ktor:ktor-server-auth-jvm:3.6.2")

//email service -mailtrap smtp
implementation("org.eclipse.angus:angus-mail:2.0.3")
}
kotlin { 
jvmToolchain(17)
}

tasks.test {
useJUnitPlatform()
}
