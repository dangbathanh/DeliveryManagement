import com.github.spotbugs.snom.Confidence
import com.github.spotbugs.snom.Effort
import com.github.spotbugs.snom.SpotBugsTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.CommandLineArgumentProvider

plugins {
	java
	checkstyle
	id("com.github.spotbugs") version "6.5.15"
	id("org.springframework.boot") version "4.1.0"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.project"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

val mockitoAgent = configurations.create("mockitoAgent")

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-liquibase")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.boot:spring-boot-starter-websocket")
	implementation("org.springframework.boot:spring-boot-starter-webflux")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0")
	implementation("org.springframework.boot:spring-boot-starter-data-redis")
	implementation("io.minio:minio:9.0.2")
	implementation("com.fasterxml.uuid:java-uuid-generator:5.1.0")
	implementation("org.springframework.boot:spring-boot-starter-mail")
	implementation("org.springframework.boot:spring-boot-starter-kafka")
	implementation("org.mapstruct:mapstruct:1.5.5.Final")
	annotationProcessor("org.mapstruct:mapstruct-processor:1.5.5.Final")
	implementation("io.jsonwebtoken:jjwt-api:0.12.7")
	implementation("com.google.firebase:firebase-admin:9.10.0")
	runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.7")
	runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.7")
	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok-mapstruct-binding:0.2.0")
	testCompileOnly("org.projectlombok:lombok")
	testAnnotationProcessor("org.projectlombok:lombok")
	developmentOnly("org.springframework.boot:spring-boot-docker-compose")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-liquibase-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-starter-websocket-test")
	runtimeOnly("org.mariadb.jdbc:mariadb-java-client")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")

	testImplementation(
		"org.springframework.boot:spring-boot-testcontainers"
	)
	testImplementation(
		"org.testcontainers:testcontainers-junit-jupiter"
	)
	testImplementation(
		"org.testcontainers:testcontainers-mariadb"
	)
	testImplementation(
		"org.testcontainers:testcontainers-kafka"
	)

	testImplementation("org.mockito:mockito-core")

	mockitoAgent("org.mockito:mockito-core") {
		isTransitive = false
	}

}

abstract class MockitoAgentProvider : CommandLineArgumentProvider {

	@get:InputFiles
	@get:PathSensitive(PathSensitivity.RELATIVE)
	abstract val agentJar: ConfigurableFileCollection

	override fun asArguments(): Iterable<String> =
		listOf("-javaagent:${agentJar.asPath}")
}

tasks.withType<Test>().configureEach {
	useJUnitPlatform()

	jvmArgumentProviders.add(
		objects.newInstance<MockitoAgentProvider>().apply {
			agentJar.from(mockitoAgent)
		}
	)
}
checkstyle {
	toolVersion = "14.5.0"
	configFile = file("config/checkstyle/checkstyle.xml")
	maxWarnings = 0
	isIgnoreFailures = false
}

spotbugs {
	effort.set(Effort.DEFAULT)
	reportLevel.set(Confidence.HIGH)
	excludeFilter.set(file("config/spotbugs/exclude.xml"))
}

tasks.named("spotbugsTest") {
	enabled = false
}

tasks.withType<SpotBugsTask>().configureEach {
	reports.create("html") {
		required.set(true)
	}
}

tasks.bootJar {
	archiveFileName.set("app.jar")
}

tasks.jar {
	enabled = false
}
