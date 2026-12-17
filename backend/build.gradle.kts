plugins {
	java
	alias(libs.plugins.spring.boot)
	alias(libs.plugins.spring.dependency.management)
	alias(libs.plugins.jib)
	alias(libs.plugins.openapi.generator)
}

group = "dev.playground"
version = providers.gradleProperty("releaseVersion").getOrElse("0.0.1-SNAPSHOT")

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation(platform(libs.spring.modulith.bom))
	testImplementation(platform(libs.spring.modulith.bom))

	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.modulith:spring-modulith-observability-api")
	implementation("org.springframework.modulith:spring-modulith-starter-core")
	runtimeOnly("org.flywaydb:flyway-database-postgresql")
	runtimeOnly("org.postgresql:postgresql")
	runtimeOnly("org.springframework.modulith:spring-modulith-actuator")
	runtimeOnly("org.springframework.modulith:spring-modulith-observability-core")

	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.springframework.modulith:spring-modulith-starter-test")
	testImplementation("org.testcontainers:testcontainers-junit-jupiter")
	testImplementation("org.testcontainers:testcontainers-postgresql")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val openApiOutput = layout.buildDirectory.dir("generated/openapi")

openApiGenerate {
	generatorName = "spring"
	inputSpec = layout.projectDirectory.file("src/main/resources/openapi/openapi.yaml")
	outputDir = openApiOutput
	apiPackage = "dev.playground.orders.order.web.api"
	modelPackage = "dev.playground.orders.order.web.api.model"
	modelNameSuffix = "Dto"
	globalProperties = mapOf("apis" to "", "models" to "", "supportingFiles" to "false", "apiDocs" to "false", "modelDocs" to "false")
	configOptions = mapOf(
		"interfaceOnly" to "true",
		"hideGenerationTimestamp" to "true",
		"useTags" to "true",
		"skipDefaultInterface" to "true",
		"useSpringBoot4" to "true",
		"useJackson3" to "true",
		"useRecords" to "true",
		"openApiNullable" to "false",
		"useBeanValidation" to "true",
		"annotationLibrary" to "none",
		"documentationProvider" to "none",
		"generateJsonIncludeAnnotations" to "false",
		"generateJsonSetterNullsAnnotations" to "false",
		"sourceFolder" to "src/main/java",
	)
}

sourceSets.main {
	java.srcDir(openApiOutput.map { it.dir("src/main/java") })
}

tasks.compileJava {
	dependsOn(tasks.openApiGenerate)
}

tasks.withType<Test> {
	useJUnitPlatform()
}

val hostArch = if (System.getProperty("os.arch") == "aarch64") "arm64" else "amd64"
val imageArchs = providers.gradleProperty("imageArchs").map { it.split(",") }.getOrElse(listOf(hostArch))

jib {
	from {
		image = "eclipse-temurin:25-jre"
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
		ports = listOf("8080")
	}
}
