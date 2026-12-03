plugins {
	java
	id("org.springframework.boot") version "4.1.1"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.example"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-aspectj")
	implementation("org.springframework.boot:spring-boot-starter-liquibase")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-client")
	runtimeOnly("org.postgresql:postgresql")

	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")

	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-client-test")
	testImplementation("org.wiremock:wiremock-standalone:3.9.2")
	testImplementation(platform("org.testcontainers:testcontainers-bom:1.20.4"))
	testImplementation("org.testcontainers:junit-jupiter")
	testImplementation("org.testcontainers:postgresql")

	testCompileOnly("org.projectlombok:lombok")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
	testAnnotationProcessor("org.projectlombok:lombok")
}

extra["minimumCoveragePerFile"] = 0.8
extra["filesExcludedFromCoverage"] = listOf(
	"**/*Application.*",
	"**/domain/**",
	"**/dto/**",
	"**/config/**",
	"**/exception/**"
)

apply(from = "gradle/test.gradle")
apply(from = "gradle/jacoco.gradle")

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.register<JavaExec>("devToken") {
	group = "application"
	description = "Prints a JWT for the local identity provider stub (WireMock)"
	classpath = sourceSets["test"].runtimeClasspath
	mainClass.set("com.example.lab1.security.DevTokens")
	args(
		project.findProperty("roles")?.toString() ?: "COSMO_CAT",
		project.findProperty("email")?.toString() ?: "luna@moon.space"
	)
}
