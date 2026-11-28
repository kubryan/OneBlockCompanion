plugins {
    java
}

group = "com.oneblockcompanion"
version = "1.0.0-SNAPSHOT"

repositories {
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.1.2.build.+")
    compileOnly("org.xerial:sqlite-jdbc:3.45.1.0") // 新增此行
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}