/*
 * Copyright 2026 agwlvssainokuni
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import net.ltgt.gradle.errorprone.errorprone
import org.springframework.boot.gradle.plugin.SpringBootPlugin
import java.util.concurrent.Callable

plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    id("net.ltgt.errorprone") version "5.2.0"
    id("com.diffplug.spotless") version "8.12.0"
    jacoco
}

group = "cherry.filespace.example"
version = "0.0.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

// 依存の版は Spring Boot の BOM（Gradle の platform）でそろえる。
// io.spring.dependency-management プラグインは使わず、Gradle の標準の仕組みだけで取り込む。
// 基盤は座標 cherry.filespace:java-file-space-manager で書き、settings.gradle.kts の includeBuild で置き換える。
// 基盤の ArchUnit のルールは testFixtures から取り込む（archunit-junit5 も一緒に入る）。
dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("cherry.filespace:java-file-space-manager")

    errorprone("com.google.errorprone:error_prone_core:2.53.0")
    errorprone("com.uber.nullaway:nullaway:0.14.4")

    testImplementation(platform(SpringBootPlugin.BOM_COORDINATES))
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation(testFixtures("cherry.filespace:java-file-space-manager"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// NullAway の設定（Error Prone の引数の列）。本体と同じ値を使う。
val nullAwayArgs = listOf(
    "-Xep:NullAway:ERROR",
    "-XepOpt:NullAway:OnlyNullMarked=true",
    "-XepOpt:NullAway:JSpecifyMode=true",
)

tasks.test {
    useJUnitPlatform()

    // カバレッジの計測の仕掛けは、事例のクラス（cherry.filespace.example）だけに入れる。
    extensions.configure<JacocoTaskExtension> {
        includes = listOf("cherry.filespace.example.*")
    }
    // テストのあと（失敗したときも含む）に、カバレッジの報告を作る。
    finalizedBy(tasks.jacocoTestReport)
}

// カバレッジの計測。Gradle の既定の版は Java 25 のクラスファイルに対応しない恐れがあるので、版を固定する。
jacoco {
    toolVersion = "0.8.16"
}

// カバレッジの報告。対象は事例の本体（main）のクラスだけ（既定）、形式は HTML と XML。
// 下限の検査（jacocoTestCoverageVerification）は設定しない。
tasks.jacocoTestReport {
    reports {
        html.required = true
        xml.required = true
        csv.required = false
    }
}

// Error Prone の標準チェックは、すべてのソースセットで有効にする。
// -Xlint:all -Werror により、Error Prone の警告もビルドの失敗になる。
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

// ライセンスヘッダ（LICENSE の付録の定型文）。本体の build.gradle.kts と同じ文面を使う。
// $YEAR は Spotless が年に置き換える（Kotlin の文字列のテンプレートにならないよう \$ と書く）。
// Spotless は空行を足さず「ヘッダ + 区切りの行から後ろ」を組み立てるので、
// ヘッダと本文の間の空行 1 行は、この定数の末尾（" */" の行のあと）に含める。
val licenseHeader = listOf(
    "/*",
    " * Copyright \$YEAR agwlvssainokuni",
    " *",
    " * Licensed under the Apache License, Version 2.0 (the \"License\");",
    " * you may not use this file except in compliance with the License.",
    " * You may obtain a copy of the License at",
    " *",
    " *     http://www.apache.org/licenses/LICENSE-2.0",
    " *",
    " * Unless required by applicable law or agreed to in writing, software",
    " * distributed under the License is distributed on an \"AS IS\" BASIS,",
    " * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.",
    " * See the License for the specific language governing permissions and",
    " * limitations under the License.",
    " */",
    "",
).joinToString("\n", postfix = "\n")

// Java の区切り：ヘッダの後ろに残す最初の行（本体と同じ）。
// package-info.java の Javadoc（/**）と @NullMarked を残すため、package と import に加えて /** と @ も区切りに含める。
val javaHeaderDelimiter = """(package |import |/\*\*|@)"""

// ライセンスヘッダの付与（spotlessApply）と確認（spotlessCheck。check に含まれる）。
// 本体と同じく licenseHeader だけを置き、コードの整形の手順は加えない。
spotless {
    // Gradle のすべての Java のソースセット（Spotless の既定の対象）
    java {
        licenseHeader(licenseHeader, javaHeaderDelimiter)
    }
    // Gradle のすべての Java のソースセットの package-info.java。
    // Spotless の java は package-info.java を licenseHeader の対象から外すため、ここで別の format として対象にする。
    format("javaPackageInfo") {
        target(files(Callable { sourceSets.map { it.allJava.matching { include("**/package-info.java") } } }))
        licenseHeader(licenseHeader, javaHeaderDelimiter)
    }
    // この事例のディレクトリの *.gradle.kts（Spotless の既定の対象）。区切りは、空白で始まらず /* でもない最初の行。
    kotlinGradle {
        licenseHeader(licenseHeader, """(?!/\*)\S""")
    }
}

// NullAway は本体（main）だけで有効にする。
tasks.named<JavaCompile>("compileJava") {
    options.errorprone.errorproneArgs.addAll(nullAwayArgs)
}

// test では、NullAway だけを無効にする（Error Prone のほかのチェックは残す）。本体のビルドと同じ扱い。
tasks.named<JavaCompile>("compileTestJava") {
    options.errorprone.errorproneArgs.add("-Xep:NullAway:OFF")
}
