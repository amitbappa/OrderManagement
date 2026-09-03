pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "OrderApplication"
include(":app-food")
include(":app-market")
include(":app-customer")
include(":core-model")
include(":core-domain")
include(":core-auth")
include(":core-network")
include(":core-ui")
include(":feature-cart")
include(":feature-address")
include(":feature-orders")
include(":feature-profile")
include(":feature-auth")
include(":feature-catalog")
include(":feature-product")
include(":feature-wishlist")
include(":feature-review")
include(":feature-checkout")
include(":feature-payment")
include(":feature-home")
include(":feature-notifications")
include(":app-navigation")
