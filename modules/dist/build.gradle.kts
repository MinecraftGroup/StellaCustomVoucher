plugins {
    id("hq.shared")
    id("hq.shadow")
    id("kr.hqservice.resource-generator.bukkit")
}

bukkitResourceGenerator {
    main = "kr.hqservice.stella.StellaCustomVoucher"
    name = "${extra["projectName"]}"
    apiVersion = "1.13"
    depend = listOf("HQFramework")
    libraries = excludedRuntimeDependencies()

    // commands.create 금지: plugin.yml 정적 선언이 빈 PluginCommand를 먼저 등록해
    // HQFramework @Command 동적 등록을 가로챈다(입력 시 완전 무응답). HQ 명령은 동적 등록만 사용.
}

dependencies {
    compileOnly(libs.paper.api)
    compileOnly(framework.core)
    runtimeOnly(project(":modules:core"))
    runtimeOnly(project(":modules:api"))
}
