plugins {
    java
}

group = "cherry.filespace"
version = "0.0.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

// 本体（main）は JDK 以外のライブラリに依存しない（NFR4）。
// JUnit はテストでのみ使う。
dependencies {
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

// オーバーヘッドの計測（NFR2）。テストではない。結果は docs/design-notes.md に記録する。
tasks.register<JavaExec>("benchmark") {
    description = "基盤経由と素の Files の処理時間を比べる"
    group = "verification"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = "cherry.filespace.OverheadBenchmark"
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(25)
    }
    args(layout.buildDirectory.dir("benchmark").get().asFile.absolutePath)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}
