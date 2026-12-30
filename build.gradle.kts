import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
  id("uk.gov.justice.hmpps.gradle-spring-boot") version "11.1.6"
  kotlin("plugin.spring") version "2.5.0"
  kotlin("plugin.jpa") version "2.5.0"
  kotlin("plugin.allopen") version "2.5.0"
  id("io.sentry.jvm.gradle") version "6.29.0"
}

extra["spring-framework.version"] = "7.1.1"
extra["tomcat.version"] = "11.0.30"

dependencies {
  val shedLockVersion = "7.12.0"
  implementation("uk.gov.justice.service.hmpps:hmpps-kotlin-spring-boot-starter:3.1.0")
  implementation("uk.gov.justice.service.hmpps:hmpps-sqs-spring-boot-starter:7.7.0")
  implementation("org.springframework.boot:spring-boot-starter-webclient")
  implementation("org.springframework.boot:spring-boot-starter-webflux")
  implementation("org.springframework.boot:spring-boot-starter-data-jpa") {
    // Annotation-only mappings do not need the JAXB runtime affected by CVE-2026-92877.
    exclude(group = "org.glassfish.jaxb", module = "jaxb-runtime")
  }
  implementation("org.springframework.boot:spring-boot-starter-flyway")
  implementation("org.springframework.boot:spring-boot-starter-web")
  implementation("org.springframework.boot:spring-boot-starter-security")
  implementation("org.springframework.boot:spring-boot-starter-oauth2-client")
  implementation("org.springframework.boot:spring-boot-starter-cache")
  implementation("com.github.ben-manes.caffeine:caffeine")
  implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.3.0")
  implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-csv")
  implementation("com.fasterxml.jackson.core:jackson-databind")
  implementation("net.javacrumbs.shedlock:shedlock-spring:$shedLockVersion")
  implementation("net.javacrumbs.shedlock:shedlock-provider-jdbc-template:$shedLockVersion")

  // Feature flags, served by https://github.com/ministryofjustice/hmpps-feature-flags
  implementation("io.flipt:flipt-client-java:1.4.0") {
    exclude(group = "com.fasterxml.jackson.dataformat", module = "jackson-dataformat-xml")
  }

  // Seeding
  implementation("net.datafaker:datafaker:3.0.0")

  // Coroutines
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")

  // security
  implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
  implementation("org.springframework.security:spring-security-crypto")
  implementation("com.nimbusds:oauth2-oidc-sdk")
  implementation("io.github.resilience4j:resilience4j-spring-boot2:2.3.0")

  testImplementation("uk.gov.justice.service.hmpps:hmpps-kotlin-spring-boot-starter-test:3.1.0")
  testImplementation("org.springframework.boot:spring-boot-starter-webclient-test")
  testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
  testImplementation("org.wiremock:wiremock-standalone:3.13.3")
  testImplementation("org.testcontainers:testcontainers:2.0.5")
  testImplementation("org.testcontainers:testcontainers-postgresql:2.0.5")
  testImplementation("org.testcontainers:testcontainers-localstack:2.0.5")
  testImplementation("org.testcontainers:testcontainers-junit-jupiter:2.0.5")
  testImplementation("com.ninja-squad:springmockk:5.0.1")
  testImplementation("io.kotest:kotest-assertions-core:6.3.0")
  testImplementation("io.mockk:mockk:1.14.12")
  testImplementation("org.awaitility:awaitility-kotlin:4.4.1")
  testImplementation("uk.gov.justice.service.hmpps:hmpps-subject-access-request-test-support:2.12.2")

  runtimeOnly("org.flywaydb:flyway-database-postgresql")
  runtimeOnly("org.postgresql:postgresql:42.7.15")
}

kotlin {
  jvmToolchain(25)
}

// CVE-2026-135460 / CVE-2026-135461: the AWS SDK's apache5-client transitively pulls in
// org.apache.httpcomponents.client5:httpclient5:5.6.5, which falls within the vulnerable
// range [5.6-alpha1, 5.6.6). Force the patched version across all configurations.
configurations.all {
  resolutionStrategy.eachDependency {
    if (requested.group == "org.apache.httpcomponents.client5" && requested.name == "httpclient5") {
      useVersion("5.6.6")
      because("CVE-2026-135460 / CVE-2026-135461: patch improper certificate validation in SpkiPinningClientTlsStrategy")
    }
  }
}

// This test is required for schema spy implementation and should NOT be run alongside our normal testsuite as it runs against a local application rather than the testcontainers instances.
tasks.test {
  exclude("**/InitialiseDatabase.class")
  // Netty loads native libraries; on JDK 24+ this needs explicit native-access to avoid warnings.
  jvmArgs("--enable-native-access=ALL-UNNAMED")
}

val test = testing.suites.named<JvmTestSuite>("test")

tasks.register<Test>("initialiseDatabase") {
  testClassesDirs = files(test.map { it.sources.output.classesDirs })
  classpath = files(test.map { it.sources.runtimeClasspath })
  include("**/InitialiseDatabase.class")
  onlyIf { gradle.startParameter.taskNames.contains("initialiseDatabase") }
}

tasks {
  withType<KotlinCompile> {
    compilerOptions.jvmTarget = JvmTarget.JVM_25
  }
}
allOpen {
  annotation("jakarta.persistence.Entity")
  annotation("jakarta.persistence.MappedSuperclass")
  annotation("jakarta.persistence.Embeddable")
}
