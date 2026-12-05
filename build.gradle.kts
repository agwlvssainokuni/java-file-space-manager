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
import java.util.concurrent.Callable

plugins {
    `java-library`
    `java-test-fixtures`
    id("net.ltgt.errorprone") version "5.2.0"
    id("com.diffplug.spotless") version "8.12.0"
    jacoco
}

group = "cherry.filespace"
version = "0.0.1"

// 配布物には、本体と testFixtures の jar に加えて、ソースと Javadoc の jar も含める（IDE で参照するため）。
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
    withSourcesJar()
    withJavadocJar()
}

// assemble は testFixtures の jar を作らないので、配布物として作るように加える。
tasks.assemble {
    dependsOn(tasks.named("testFixturesJar"))
}

repositories {
    mavenCentral()
}

// 本体（main）は JDK 以外のライブラリに依存しない。ただし、null 注釈の JSpecify だけを例外とする。
// JSpecify は注釈だけのライブラリで、利用者にも注釈を見せるため api で依存する。
// ArchUnit は testFixtures（利用側に配るルール）でのみ使い、本体の実行時の依存には入れない。
// Error Prone と NullAway はコンパイル時にだけ使う。
// JUnit はテストでのみ使う。
dependencies {
    api("org.jspecify:jspecify:1.0.0")

    errorprone("com.google.errorprone:error_prone_core:2.53.0")
    errorprone("com.uber.nullaway:nullaway:0.14.4")

    testFixturesApi("com.tngtech.archunit:archunit-junit5:1.5.1")

    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// NullAway の設定（Error Prone の引数の列）。ここだけで定義し、本体のコンパイルと、
// NullAway の効き目を確かめるテスト（NullAwayProbeTest）の両方に同じ値を渡す。
val nullAwayArgs = listOf(
    "-Xep:NullAway:ERROR",
    "-XepOpt:NullAway:OnlyNullMarked=true",
    "-XepOpt:NullAway:JSpecifyMode=true",
)

// NullAway の効き目の確認（NullAwayProbeTest）で、Error Prone と NullAway を動かすためのクラスパス。
// バージョンを二重に書かないよう、errorprone の構成を引き継ぐ。
val nullawayProbe: Configuration = configurations.create("nullawayProbe") {
    isCanBeConsumed = false
    isCanBeResolved = true
    extendsFrom(configurations["errorprone"])
}

// テストの JVM の中で Error Prone を動かすため、JDK のコンパイラの内部パッケージを開く。
val javacInternalAccess = listOf(
    "--add-exports=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED",
    "--add-exports=jdk.compiler/com.sun.tools.javac.file=ALL-UNNAMED",
    "--add-exports=jdk.compiler/com.sun.tools.javac.main=ALL-UNNAMED",
    "--add-exports=jdk.compiler/com.sun.tools.javac.model=ALL-UNNAMED",
    "--add-exports=jdk.compiler/com.sun.tools.javac.parser=ALL-UNNAMED",
    "--add-exports=jdk.compiler/com.sun.tools.javac.processing=ALL-UNNAMED",
    "--add-exports=jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED",
    "--add-exports=jdk.compiler/com.sun.tools.javac.util=ALL-UNNAMED",
    "--add-opens=jdk.compiler/com.sun.tools.javac.code=ALL-UNNAMED",
    "--add-opens=jdk.compiler/com.sun.tools.javac.comp=ALL-UNNAMED",
)

tasks.test {
    useJUnitPlatform()

    // NullAway の効き目の確認に渡す値。NullAway の設定は、本体のコンパイルと同じ nullAwayArgs を使う。
    val errorpronePath = nullawayProbe
    val probeClasspath = configurations["compileClasspath"] // 本体のコンパイルのクラスパス（JSpecify だけ）
    inputs.files(errorpronePath).withPropertyName("nullawayProbeErrorpronePath").withNormalizer(ClasspathNormalizer::class)
    inputs.files(probeClasspath).withPropertyName("nullawayProbeClasspath").withNormalizer(ClasspathNormalizer::class)
    systemProperty("filespace.nullaway.args", nullAwayArgs.joinToString(" "))
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf(
            "-Dfilespace.errorprone.path=${errorpronePath.asPath}",
            "-Dfilespace.probe.classpath=${probeClasspath.asPath}",
        )
    })
    jvmArgs(javacInternalAccess)

    // カバレッジの計測の仕掛けは、基盤のクラス（cherry.filespace とサブパッケージ）だけに入れる。
    // NullAwayProbeTest の中で動く javac・Error Prone・NullAway には入れない。
    extensions.configure<JacocoTaskExtension> {
        includes = listOf("cherry.filespace.*")
    }
    // テストのあと（失敗したときも含む）に、カバレッジの報告を作る。
    finalizedBy(tasks.jacocoTestReport)
}

// カバレッジの計測。Gradle の既定の版は Java 25 のクラスファイルに対応しない恐れがあるので、版を固定する。
jacoco {
    toolVersion = "0.8.16"
}

// カバレッジの報告。対象は本体（main）のクラスだけ（既定）、形式は HTML と XML。
// 下限の検査（jacocoTestCoverageVerification）は設定しない。
tasks.jacocoTestReport {
    reports {
        html.required = true
        xml.required = true
        csv.required = false
    }
}

// オーバーヘッドの計測。テストではない。結果は docs/design-notes.md に記録する。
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

// Error Prone の標準チェックは、すべてのソースセットで有効にする。
// -Xlint:all -Werror により、Error Prone の警告もビルドの失敗になる。
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

// Javadoc は日本語で書いているので、ソースと出力の文字コードを UTF-8 にそろえる。
tasks.withType<Javadoc>().configureEach {
    (options as StandardJavadocDocletOptions).apply {
        encoding = "UTF-8"
        docEncoding = "UTF-8"
        charSet = "UTF-8"
    }
}

// ライセンスヘッダ（LICENSE の付録の定型文）。ここだけで定義し、すべての対象で同じものを使う。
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

// Java の区切り：ヘッダの後ろに残す最初の行。Spotless は先頭に行頭の記号（^）を足すだけなので、
// 選択肢は 1 つのかっこでまとめる。package-info.java の Javadoc（/**）と @NullMarked を残すため、
// package と import に加えて /** と @ も区切りに含める。
val javaHeaderDelimiter = """(package |import |/\*\*|@)"""

// ライセンスヘッダの付与（spotlessApply）と確認（spotlessCheck。check に含まれる）。
// licenseHeader だけを置き、コードの整形の手順は加えない。
// 年を最新の年に書き換える設定（updateYearWithLatest）は使わない（作った年のまま残す）。
spotless {
    // Gradle のすべての Java のソースセット（Spotless の既定の対象）
    java {
        licenseHeader(licenseHeader, javaHeaderDelimiter)
    }
    // Gradle のすべての Java のソースセットの package-info.java。
    // Spotless の java は package-info.java と module-info.java を licenseHeader の対象から外すため、
    // ここで別の format として対象にする。ソースセットは実行時に集めるので、今後加わるものも対象になる。
    format("javaPackageInfo") {
        target(files(Callable { sourceSets.map { it.allJava.matching { include("**/package-info.java") } } }))
        licenseHeader(licenseHeader, javaHeaderDelimiter)
    }
    // NullAway の効き目の確認用のソース（リソースなので、Java のソースセットに入らない）
    format("javaProbe") {
        target("src/test/resources/nullaway-probe/**/*.java")
        licenseHeader(licenseHeader, javaHeaderDelimiter)
    }
    // ルートの *.gradle.kts（Spotless の既定の対象）。区切りは、空白で始まらず /* でもない最初の行。
    kotlinGradle {
        licenseHeader(licenseHeader, """(?!/\*)\S""")
    }
}

// NullAway は本体（main）だけで有効にする。
tasks.named<JavaCompile>("compileJava") {
    options.errorprone.errorproneArgs.addAll(nullAwayArgs)
}

// testFixtures と test では、NullAway だけを無効にする（Error Prone のほかのチェックは残す）。
listOf("compileTestFixturesJava", "compileTestJava").forEach { name ->
    tasks.named<JavaCompile>(name) {
        options.errorprone.errorproneArgs.add("-Xep:NullAway:OFF")
    }
}
