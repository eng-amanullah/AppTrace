import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

val publishGroupId: String =
    (findProperty("GROUP") as? String)
        ?: System.getenv("GROUP")
        ?: "com.github.eng-amanullah.apptrace-android"

val publishVersionName: String =
    (findProperty("VERSION") as? String)
        ?: System.getenv("VERSION")
        ?: "1.0.10"

subprojects {
    val publishArtifactId = path.removePrefix(":").replace(":", "-")

    pluginManager.withPlugin("com.android.library") {
        pluginManager.apply("maven-publish")
        group = publishGroupId
        version = publishVersionName

        extensions.configure<LibraryExtension> {
            publishing {
                singleVariant("release") {
                    withSourcesJar()
                }
            }
        }

        afterEvaluate {
            extensions.configure<PublishingExtension> {
                publications {
                    create<MavenPublication>("release") {
                        from(components["release"])
                        groupId = publishGroupId
                        artifactId = publishArtifactId
                        version = publishVersionName
                    }
                }
            }
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        pluginManager.apply("maven-publish")
        group = publishGroupId
        version = publishVersionName

        extensions.configure<JavaPluginExtension> {
            withSourcesJar()
        }

        afterEvaluate {
            extensions.configure<PublishingExtension> {
                publications {
                    create<MavenPublication>("release") {
                        from(components["java"])
                        groupId = publishGroupId
                        artifactId = publishArtifactId
                        version = publishVersionName
                    }
                }
            }
        }
    }
}
