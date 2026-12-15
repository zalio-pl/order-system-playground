plugins {
	java
	alias(libs.plugins.spring.boot)
	alias(libs.plugins.spring.dependency.management)
	alias(libs.plugins.jib)
}

group = "dev.playground"
version = providers.gradleProperty("releaseVersion").getOrElse("0.0.1-SNAPSHOT")

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(27)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation(platform(libs.spring.modulith.bom))
	testImplementation(platform(libs.spring.modulith.bom))

	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-jdbc")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.modulith:spring-modulith-observability-api")
	implementation("org.springframework.modulith:spring-modulith-starter-core")
	runtimeOnly("org.postgresql:postgresql")
	runtimeOnly("org.springframework.modulith:spring-modulith-actuator")
	runtimeOnly("org.springframework.modulith:spring-modulith-observability-core")

	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-jdbc-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.springframework.modulith:spring-modulith-starter-test")
	testImplementation("org.testcontainers:testcontainers-junit-jupiter")
	testImplementation("org.testcontainers:testcontainers-postgresql")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

val hostArch = if (System.getProperty("os.arch") == "aarch64") "arm64" else "amd64"
val imageArchs = providers.gradleProperty("imageArchs").map { it.split(",") }.getOrElse(listOf(hostArch))

jib {
	from {
		image = "eclipse-temurin:27-jre"
		platforms {
			imageArchs.forEach { arch ->
				platform {
					architecture = arch
					os = "linux"
				}
			}
		}
	}
	to {
		image = providers.gradleProperty("image").getOrElse("order-system-backend")
		tags = setOf(version.toString())
	}
	container {
		// Jib's bundled ASM can't read Java 27 class files, so main-class inference fails.
		mainClass = "dev.playground.orders.OrderSystemApplication"
		ports = listOf("8080")
	}
}
