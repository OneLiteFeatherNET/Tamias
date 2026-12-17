rootProject.name = "tamias"

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven {
            name = "OneLiteFeatherRepository"
            url = uri("https://repo.onelitefeather.dev/onelitefeather")
            if (System.getenv("CI") != null) {
                credentials {
                    username = System.getenv("ONELITEFEATHER_MAVEN_USERNAME")
                    password = System.getenv("ONELITEFEATHER_MAVEN_PASSWORD")
                }
            } else {
                credentials(PasswordCredentials::class)
                authentication {
                    create<BasicAuthentication>("basic")
                }
            }
        }
    }
    versionCatalogs {
        create("libs") {
            version("shadow", "9.6.1")
            version("aonyx", "0.8.10")
            version("cyclonedx", "3.6.1")
            version("slf4j", "2.0.20")
            version("pica", "0.2.0")
            version("cloudnet", "4.0.0-RC17")
            version("luckperms", "6.0.2")
            version("luckperms-minestom-loader", "6.0.2")
            version("minestom-extensions", "2.2.0")
            library("luckperms.api", "net.luckperms", "api").versionRef("luckperms")
            library("luckperms.minestom.loader", "net.luckperms", "minestom-loader").versionRef("luckperms-minestom-loader")
            version("guava", "33.7.2-jre")
            version("sentry", "8.66.0")

            version("hibernate", "7.4.18.Final")
            version("hikari", "7.1.0")
            version("flyway", "13.15.0")
            version("postgresql", "42.7.15")
            version("h2", "2.5.252")
            version("jetbrains-annotations", "26.1.0")

            library("hibernate.core", "org.hibernate.orm", "hibernate-core").versionRef("hibernate")
            library("hikari", "com.zaxxer", "HikariCP").versionRef("hikari")
            library("flyway.core", "org.flywaydb", "flyway-core").versionRef("flyway")
            library("flyway.postgresql", "org.flywaydb", "flyway-database-postgresql").versionRef("flyway")
            library("postgresql", "org.postgresql", "postgresql").versionRef("postgresql")
            library("h2", "com.h2database", "h2").versionRef("h2")
            library("jetbrains.annotations", "org.jetbrains", "annotations").versionRef("jetbrains-annotations")

            library("game.bom", "net.onelitefeather", "aonyx-bom").versionRef("aonyx")
            library("guava", "com.google.guava", "guava").versionRef("guava")
            library("sentry", "io.sentry", "sentry").versionRef("sentry")
            library("slf4j.api", "org.slf4j", "slf4j-api").versionRef("slf4j")
            library("slf4j.simple", "org.slf4j", "slf4j-simple").versionRef("slf4j")

            library("minestom","net.minestom", "minestom").withoutVersion()
            library("adventure", "net.kyori", "adventure-text-minimessage").withoutVersion()
            library("cyano", "net.onelitefeather", "cyano").withoutVersion()
            library("guira", "net.onelitefeather", "guira").withoutVersion()
            library("pica", "net.onelitefeather", "pica").versionRef("pica")
            library("junit.api", "org.junit.jupiter", "junit-jupiter-api").withoutVersion()
            library("junit.engine", "org.junit.jupiter", "junit-jupiter-engine").withoutVersion()
            library("junit.platform.launcher", "org.junit.platform", "junit-platform-launcher").withoutVersion()
            library("junit.params", "org.junit.jupiter", "junit-jupiter-params").withoutVersion()
            library("aves", "net.theevilreaper", "aves").withoutVersion()
            library("xerus", "net.theevilreaper", "xerus").withoutVersion()

            library("falco.bom", "net.onelitefeather", "falco-bom").version("3.0.3")
            library("falco.anvil", "net.onelitefeather", "falco-anvil").withoutVersion()

            // OneLiteFeather fork of the archived hollow-cube/minestom-ce-extensions. Same
            // packages (net.hollowcube.minestom.extensions, net.minestom.server.extensions), but
            // extension dependencies resolve through Maven Resolver instead of the Kotlin-based
            // DependencyGetter, so no Kotlin stdlib is needed on the class path anymore.
            library("minestom-extensions-bom", "net.onelitefeather", "minestom-extensions-bom").versionRef("minestom-extensions")
            library("minestom-extensions", "net.onelitefeather", "minestom-extensions").withoutVersion()
            // Generates extension.json from @ExtensionInfo at compile time; source retention, so
            // the annotation itself never reaches the extension jar.
            library("minestom-extensions-processor", "net.onelitefeather", "minestom-extensions-processor").withoutVersion()


            // CloudNet is never bundled: the wrapper provides the driver at runtime and the bridge
            // arrives as a Minestom extension. Only the :bridge extension module compiles against it.
            library("cloudnet-bom", "eu.cloudnetservice.cloudnet", "bom").versionRef("cloudnet")
            library("cloudnet-bridge", "eu.cloudnetservice.cloudnet", "bridge-api").withoutVersion()
            library("cloudnet-bridge-impl", "eu.cloudnetservice.cloudnet", "bridge-impl").withoutVersion()
            library("cloudnet-driver-api", "eu.cloudnetservice.cloudnet", "driver-api").withoutVersion()
            library("cloudnet-driver-impl", "eu.cloudnetservice.cloudnet", "driver-impl").withoutVersion()
            library("cloudnet-platform-inject", "eu.cloudnetservice.cloudnet", "platform-inject-api").withoutVersion()
            library("cloudnet-jvm-wrapper", "eu.cloudnetservice.cloudnet", "wrapper-jvm-api").withoutVersion()


            plugin("shadow", "com.gradleup.shadow").versionRef("shadow")
            plugin("cyclonedx", "org.cyclonedx.bom").versionRef("cyclonedx")
        }
    }
}
include("common")
include("game")
include("setup")
include("bridge")

include("stats")