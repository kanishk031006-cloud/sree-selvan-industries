package com.sreeselvanindustries.forms;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.mock.env.MockEnvironment;

class StartupDatabaseLinkRunnerTest {

    @TempDir
    Path tempDir;

    @Test
    void findsWindowsCompassLauncherOrLatestVersionedExecutable() throws Exception {
        Path localAppData = tempDir.resolve("LocalAppData");
        Path compassRoot = localAppData.resolve("MongoDBCompass");
        Path olderApp = compassRoot.resolve("app-1.49.15");
        Path newerApp = compassRoot.resolve("app-1.53.4");
        Files.createDirectories(olderApp);
        Files.createDirectories(newerApp);
        Path olderExe = Files.writeString(olderApp.resolve("MongoDBCompass.exe"), "old");
        Path newerExe = Files.writeString(newerApp.resolve("MongoDBCompass.exe"), "new");

        Optional<Path> pickedVersion = StartupDatabaseLinkRunner.findWindowsCompassExecutable(
                localAppData.toString(), null
        );
        assertThat(pickedVersion).contains(newerExe);
        assertThat(pickedVersion).isNotEqualTo(Optional.of(olderExe));

        Path stubLauncher = Files.writeString(compassRoot.resolve("MongoDBCompass.exe"), "launcher");
        Optional<Path> pickedStub = StartupDatabaseLinkRunner.findWindowsCompassExecutable(
                localAppData.toString(), null
        );
        assertThat(pickedStub).contains(stubLauncher);
    }

    @Test
    void buildsSafeOsOpenCommandsWithoutShellInjection() {
        List<String> winCmd = StartupDatabaseLinkRunner.buildOsOpenCommand(
                "Windows 11", "http://localhost:8080/steal/form"
        );
        assertThat(winCmd).containsExactly("rundll32", "url.dll,FileProtocolHandler", "http://localhost:8080/steal/form");

        List<String> macCmd = StartupDatabaseLinkRunner.buildOsOpenCommand(
                "Mac OS X", "http://localhost:8080/steal/form"
        );
        assertThat(macCmd).containsExactly("open", "http://localhost:8080/steal/form");

        List<String> linuxCmd = StartupDatabaseLinkRunner.buildOsOpenCommand(
                "Linux", "http://localhost:8080/steal/form"
        );
        assertThat(linuxCmd).containsExactly("xdg-open", "http://localhost:8080/steal/form");
    }

    @Test
    void printsBannerCleanlyWhenAutoOpenDisabled() {
        FormSubmissionMongoService mongoService = new FormSubmissionMongoService(
                new StaticListableBeanFactory().getBeanProvider(MongoTemplate.class),
                "mongodb://localhost:27017/steal"
        );

        MockEnvironment env = new MockEnvironment().withProperty("server.port", "8080");
        StartupDatabaseLinkRunner runner = new StartupDatabaseLinkRunner(mongoService, env, false, false, "");

        runner.printDatabaseLinks();
        assertThat(mongoService.getDatabaseName()).isEqualTo("steal");
        assertThat(mongoService.getCollectionName()).isEqualTo("form");
    }
}
