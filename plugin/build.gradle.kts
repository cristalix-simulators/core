java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

sourceSets {
    create("jmh") {
        java.srcDir("src/jmh/java")
        // The benchmark drives the StatHolder implementations from the test source set and
        // touches Stat/FlatStat/BigNumber, which live in commons, so it needs the test
        // classpath (main output + every project dependency) plus the test output itself.
        // Plainly "main.output + test.output" is not enough: commons is a dependency, not a
        // plugin source set.
        compileClasspath += sourceSets.test.get().compileClasspath + sourceSets.test.get().output
        runtimeClasspath += sourceSets.test.get().runtimeClasspath + sourceSets.main.get().output
    }
}

configurations {
    create("jmh")
    // ru.cristalix.core:bukkit-api is compileOnlyApi — the server jar supplies it at runtime — which
    // puts it on the test COMPILE classpath but not on the test RUNTIME one. A test that names
    // BalanceData or IInvoiceService therefore compiles and then cannot be loaded at all: JUnit
    // discovery aborts for the whole suite with
    // NoClassDefFoundError: ru/cristalix/core/coupons/ICouponsService.
    //
    // It cannot simply become a testImplementation either, for the reason the comment above records:
    // it is a fat jar bundling a pre-2.12 com.fasterxml.jackson.annotation whose JsonFormat$Shape has
    // no POJO, so anywhere ahead of jackson-annotations 2.21 that package resolves to it and breaks
    // every jackson test with NoSuchFieldError. Resolving it into a configuration of its own and
    // APPENDING that to the test task's classpath puts it last in the search order, which is what
    // makes the annotation package resolve ahead of it.
    //
    // That ordering is the whole of what it buys, and the rest is worth stating plainly: the same jar
    // also carries 812 databind and 228 core entries, so those still resolve out of the fat jar
    // wherever nothing ahead of it claims them, and the four META-INF/services entries it ships are
    // unioned across every classpath entry regardless of order. A test that reaches for
    // com.fasterxml.jackson.databind gets Core API's bundled copy — nothing does today, which is what
    // makes that survivable rather than merely lucky.
    //
    // isTransitive = false keeps the rest of its graph off too, and several ru.cristalix.core
    // transitive artifacts are absent from the local cache, so it is also what keeps :plugin:test
    // resolvable offline at all.
    //
    // This artifact cannot stand in for the server api, so the QuestTestFixture/DonateTestFixture/
    // PlayerLeaderboardTestFixture exclusions above stay necessary: bukkit-api 1.17.0 has 0 org/bukkit entries,
    // and getPlayer() still resolves against a return type nothing on the test classpath supplies.
    create("cristalixCoreTest") {
        isCanBeConsumed = false
        isCanBeResolved = true
    }
}

dependencies {
    api(project(":commons"))
    api(project(":tower-payload"))
    api(project(":pet:pet-commons"))
//    api(project(":aura:aura-plugin"))
    api(project(":aura:aura-commons"))
    api(rootProject.libs.config.core)
    api(rootProject.libs.config.bukkit)
    api(rootProject.libs.config.wada)
    api(rootProject.libs.config.wada.addons)
    api(rootProject.libs.config.schema.generator)
    api(rootProject.libs.world)
    api(rootProject.libs.message.plugin)
    api(rootProject.libs.fakeentity.plugin)
    api("com.github.ben-manes.caffeine:caffeine:3.2.1")
    api(rootProject.libs.jgit)

    compileOnlyApi(rootProject.libs.diamondpaper)
    compileOnlyApi(rootProject.libs.bukkit.api)
    api(rootProject.libs.wada)
    api(rootProject.libs.wada.addons)

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("it.unimi.dsi:fastutil:8.5.18")
    // zstd-jni reaches the compile classpath only through diamondpaper's compileOnlyApi, which does not
    // extend to the test RUNTIME one, and it is the sole carrier of com.github.luben.zstd. That matters
    // for more than a direct use: UploadMapCommand names ZstdOutputStream in a value-passing position,
    // so the verifier has to link the class to load it at all, and without this the archive writer test
    // cannot run. The 62 MB server jar is NOT the way to get it — this is the same version diamondpaper
    // 1.5.4 bundles, on its own, with no transitive graph. Pinning matters: a different zstd-jni would
    // test a different stream implementation than the one that runs in production.
    testRuntimeOnly("com.github.luben:zstd-jni:1.4.5-6")
    // Log4j2 is provided by the server at runtime, and compileOnlyApi does not reach the test runtime
    // classpath. Only the logging config test needs it, and only two artifacts: isTransitive keeps
    // the rest of the log4j graph (and the 62 MB server jar) off the test classpath.
    testImplementation(rootProject.libs.log4j.api) { isTransitive = false }
    testImplementation(rootProject.libs.log4j.core) { isTransitive = false }
    // bukkit-api is a fat jar that bundles a pre-2.12 com.fasterxml.jackson.annotation (no
    // JsonFormat$Shape.POJO). Anywhere ahead of jackson-annotations on the test runtime classpath that
    // package resolves to it and every jackson test breaks with NoSuchFieldError. Do not add it as a
    // testImplementation — and do not go looking for a non-shaded replacement, because there is not
    // one to find: bukkit-api 1.17.0 contains no org/bukkit entries at all (1153 com/fasterxml ones
    // instead), so it cannot supply the server api in any variant. The only artifact that has
    // org/bukkit is gg.cristalix:diamondpaper, which is the 62 MB server jar, and the excludes below
    // are what keeps the Bukkit-typed members unreachable. Its ru.cristalix.core entries are needed
    // at test RUNTIME regardless, and reach the classpath last via the cristalixCoreTest
    // configuration above, which is what puts that annotation package behind the real one.

    "cristalixCoreTest"(rootProject.libs.bukkit.api) { isTransitive = false }

    "jmhImplementation"(sourceSets.test.get().output)
    "jmhImplementation"("org.openjdk.jmh:jmh-core:1.37")
    "jmhAnnotationProcessor"("org.openjdk.jmh:jmh-generator-annprocess:1.37")
}

tasks {
    test {
        useJUnitPlatform()
        // Gradle offers every class in the test output to JUnit, nested ones included, and JUnit
        // reflects over a candidate's entire method list before deciding it holds no tests. For
        // QuestTestFixture$TestPlayer that resolves SimulatorPlayer#getPlayer, whose org.bukkit return
        // type only the server supplies, so discovery aborts for the whole suite with a
        // NoClassDefFoundError. Scaffolding is not a test class, so it is excluded rather than
        // dragging the 62 MB server jar onto the test classpath. Nothing the quest suites exercise
        // calls getPlayer(), so execution itself needs no Bukkit. A top-level SimulatorPlayer
        // subclass would need the same exclusion.
        exclude("**/QuestTestFixture*")
        // DonateTestFixture is scaffolding for the same reason and with the same consequence: its
        // TestPlayer overrides getPlayer(), so reflecting over it resolves the org.bukkit return type
        // only the server supplies. DonateService#getBalance reads getId() and getFakeBalance() and
        // nothing else on the player, so excluding the fixture costs execution nothing.
        exclude("**/DonateTestFixture*")
        // PlayerLeaderboardTestFixture is scaffolding for the same reason and with the same
        // consequence: it hand-implements IPlayerDataService, which declares
        // requestData(org.bukkit.entity.Player), so reflecting over its method list resolves an
        // org.bukkit type only the server supplies. A Proxy cannot stand in for it — building a
        // proxy class resolves every parameter type up front and throws NoClassDefFoundError on the
        // spot — so the stubs are plain classes and this exclusion is the only way to keep them off
        // JUnit's candidate list. Nothing the leaderboard suites exercise reaches a Bukkit-typed
        // method: the provider reads cached player documents by UUID.
        exclude("**/PlayerLeaderboardTestFixture*")
        // PlayerSettingsDocumentTestFixture is scaffolding for the same reason: its TestPlayer
        // overrides getPlayer() with an org.bukkit return type. Excluded from discovery.
        exclude("**/PlayerSettingsDocumentTestFixture*")
        // Appended, not inherited: cristalixCoreTest carries the ru.cristalix.core API the donate
        // suites compile against (BalanceData, IInvoiceService, ICouponsService), which compileOnlyApi
        // leaves off the test runtime classpath. Appending puts the fat jar behind every real
        // dependency, so its bundled jackson.annotation resolves after the real one — and only that;
        // its databind and core entries still win wherever nothing ahead of it claims them first.
        //
        // Hence a configuration appended to the task rather than a plain testRuntimeOnly, which is
        // not belt-and-braces: a classpath is a ConfigurableFileCollection and de-duplicates with
        // FIRST INSERTION WINS, so any other route by which bukkit-api reached the test classpath
        // would relocate it to that route's position — ahead of jackson-annotations, silently
        // restoring the NoSuchFieldError while the build stays green. Do not add it as
        // testRuntimeOnly, and check a new test dependency for it before assuming the append holds.
        classpath += configurations["cristalixCoreTest"]
    }

    jar {
        dependsOn(configurations.runtimeClasspath)
    }

    register<JavaExec>("jmh") {
        classpath = sourceSets["jmh"].runtimeClasspath
        mainClass.set("org.openjdk.jmh.Main")
    }
}
