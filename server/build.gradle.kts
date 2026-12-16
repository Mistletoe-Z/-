plugins {
    java
    application
}

repositories {
    mavenCentral()
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    // JSON 解析/生成
    implementation("com.google.code.gson:gson:2.10.1")
    // SQLite 的 JDBC 驱动：云排行榜的数据存在服务端的 SQLite 文件里（ranks.db）
    implementation("org.xerial:sqlite-jdbc:3.46.1.0")
}

application {
    mainClass.set("com.hitsz.aircraftwar.server.ServerMain")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

// 让控制台日志里的中文不乱码
tasks.withType<JavaExec> {
    jvmArgs("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
}
