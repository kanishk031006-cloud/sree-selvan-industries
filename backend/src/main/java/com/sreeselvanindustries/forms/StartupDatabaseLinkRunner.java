package com.sreeselvanindustries.forms;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Logs MongoDB form store endpoints on startup and optionally opens MongoDB Compass
 * and the browser form viewer for interactive local runs.
 */
@Component
public class StartupDatabaseLinkRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupDatabaseLinkRunner.class);

    private final FormSubmissionMongoService formMongoService;
    private final Environment environment;
    private final boolean openMongoDbApp;
    private final boolean openBrowserViewer;
    private final String compassExecutable;

    public StartupDatabaseLinkRunner(FormSubmissionMongoService formMongoService, Environment environment) {
        this(formMongoService, environment, false, false, "");
    }

    @Autowired
    public StartupDatabaseLinkRunner(
            FormSubmissionMongoService formMongoService,
            Environment environment,
            @Value("${app.startup.open-mongodb-app:true}") boolean openMongoDbApp,
            @Value("${app.startup.open-browser-viewer:true}") boolean openBrowserViewer,
            @Value("${app.startup.compass-executable:}") String compassExecutable
    ) {
        this.formMongoService = formMongoService;
        this.environment = environment;
        this.openMongoDbApp = openMongoDbApp;
        this.openBrowserViewer = openBrowserViewer;
        this.compassExecutable = compassExecutable != null ? compassExecutable.trim() : "";
    }

    @EventListener(ApplicationReadyEvent.class)
    public void printDatabaseLinks() {
        String port = environment.getProperty("local.server.port", environment.getProperty("server.port", "8080"));
        boolean connected = formMongoService.isConnected();
        String mongoUri = sanitizeUri(formMongoService.getMongoUri(), "mongodb://localhost:27017/steal");
        String viewerUrl = "http://localhost:" + port + "/steal/form";
        String banner = """

                ========================================================================
                  Sree Selvan Industries — MongoDB Form Store
                  MongoDB URI      : %s
                  Database / Coll  : %s.%s (%s)
                  View Form Data   : %s
                  JSON API         : http://localhost:%s/api/v1/forms
                  Swagger UI       : http://localhost:%s/swagger-ui.html
                ========================================================================
                """.formatted(
                mongoUri,
                formMongoService.getDatabaseName(),
                formMongoService.getCollectionName(),
                connected ? "CONNECTED" : "OFFLINE",
                viewerUrl,
                port,
                port
        );
        log.info(banner);

        if (openMongoDbApp || openBrowserViewer) {
            Thread.ofPlatform().daemon(true).name("startup-app-launcher").start(() -> {
                if (openMongoDbApp) {
                    openMongoDbCompass(mongoUri);
                }
                if (openBrowserViewer) {
                    openBrowserUrl(viewerUrl);
                }
            });
        }
    }

    private void openMongoDbCompass(String mongoUri) {
        String osName = System.getProperty("os.name", "");
        Optional<Path> compassPath = findCompassExecutable(osName);
        if (compassPath.isPresent()) {
            log.info("[Startup] Opening MongoDB Compass ({}) for {}", compassPath.get(), mongoUri);
            spawnDetachedProcess(List.of(compassPath.get().toString(), mongoUri));
            return;
        }
        log.info("[Startup] MongoDB Compass executable not found in standard paths; opening URI via OS handler: {}", mongoUri);
        spawnDetachedProcess(buildOsOpenCommand(osName, mongoUri));
    }

    private void openBrowserUrl(String viewerUrl) {
        log.info("[Startup] Opening Live Form Data Viewer: {}", viewerUrl);
        spawnDetachedProcess(buildOsOpenCommand(System.getProperty("os.name", ""), viewerUrl));
    }

    Optional<Path> findCompassExecutable(String osName) {
        if (!compassExecutable.isEmpty()) {
            Path custom = Path.of(compassExecutable);
            if (Files.isRegularFile(custom)) {
                return Optional.of(custom);
            }
        }
        String lowerOs = osName.toLowerCase(Locale.ROOT);
        if (lowerOs.contains("win")) {
            return findWindowsCompassExecutable(
                    System.getenv("LOCALAPPDATA"),
                    System.getenv("ProgramFiles")
            );
        }
        if (lowerOs.contains("mac")) {
            Path macCompass = Path.of("/Applications/MongoDB Compass.app/Contents/MacOS/MongoDB Compass");
            return Files.isRegularFile(macCompass) ? Optional.of(macCompass) : Optional.empty();
        }
        return Optional.empty();
    }

    static Optional<Path> findWindowsCompassExecutable(String localAppData, String programFiles) {
        if (localAppData != null && !localAppData.isBlank()) {
            Path installDir = Path.of(localAppData, "MongoDBCompass");
            Path launcher = installDir.resolve("MongoDBCompass.exe");
            if (Files.isRegularFile(launcher)) {
                return Optional.of(launcher);
            }
            if (Files.isDirectory(installDir)) {
                try (Stream<Path> entries = Files.list(installDir)) {
                    Optional<Path> appExe = entries
                            .filter(Files::isDirectory)
                            .filter(p -> p.getFileName().toString().startsWith("app-"))
                            .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
                            .map(p -> p.resolve("MongoDBCompass.exe"))
                            .filter(Files::isRegularFile)
                            .findFirst();
                    if (appExe.isPresent()) {
                        return appExe;
                    }
                } catch (Exception ignored) {
                    // Fall through to alternative standard install locations.
                }
            }
            Path userPrograms = Path.of(localAppData, "Programs", "MongoDBCompass", "MongoDBCompass.exe");
            if (Files.isRegularFile(userPrograms)) {
                return Optional.of(userPrograms);
            }
        }
        if (programFiles != null && !programFiles.isBlank()) {
            Path globalInstall = Path.of(programFiles, "MongoDB Compass", "MongoDBCompass.exe");
            if (Files.isRegularFile(globalInstall)) {
                return Optional.of(globalInstall);
            }
        }
        Path secondaryDrive = Path.of("E:\\Program Files\\MongoDB\\Compass\\MongoDBCompass.exe");
        return Files.isRegularFile(secondaryDrive) ? Optional.of(secondaryDrive) : Optional.empty();
    }

    static List<String> buildOsOpenCommand(String osName, String target) {
        String lowerOs = osName.toLowerCase(Locale.ROOT);
        if (lowerOs.contains("win")) {
            return List.of("rundll32", "url.dll,FileProtocolHandler", target);
        }
        if (lowerOs.contains("mac")) {
            return List.of("open", target);
        }
        return List.of("xdg-open", target);
    }

    private void spawnDetachedProcess(List<String> command) {
        try {
            new ProcessBuilder(command)
                    .redirectInput(ProcessBuilder.Redirect.PIPE)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
        } catch (Exception ex) {
            log.warn("Could not auto-launch command {}: {}", command, ex.getMessage());
        }
    }

    private static String sanitizeUri(String rawUri, String fallback) {
        if (rawUri == null || rawUri.isBlank() || rawUri.startsWith("-")) {
            return fallback;
        }
        return rawUri.trim().replaceAll("[\\r\\n\\u0000]", "");
    }
}
