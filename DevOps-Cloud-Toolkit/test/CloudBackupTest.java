import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

public final class CloudBackupTest {
    private CloudBackupTest() {}

    public static void main(String[] args) throws Exception {
        testPrefixValidation();
        testObjectNaming();
        testExclusions();
        testTarGzipArchive();
        System.out.println("All Java cloud backup tests passed.");
    }

    private static void testPrefixValidation() {
        check(CloudBackup.sanitizePrefix("/nightly//team/").equals("nightly/team"),
                "safe prefixes are normalized");
        expectFailure(() -> CloudBackup.sanitizePrefix("../outside"), "path traversal is rejected");
        expectFailure(() -> CloudBackup.sanitizePrefix("nightly?admin"), "invalid characters are rejected");
    }

    private static void testObjectNaming() {
        String object = CloudBackup.buildObjectName(
                "aws", Path.of("C:/backups/my-project"), "nightly",
                "2026-12-11T00-00-00.000Z");
        check(object.equals("nightly/aws_my-project_2026-12-11T00-00-00.000Z.tar.gz"),
                "backup object names include their provider, source, timestamp, and prefix");
    }

    private static void testExclusions() {
        check(CloudBackup.shouldExcludeBackupPath(".env"), ".env is excluded");
        check(CloudBackup.shouldExcludeBackupPath("config/.env.production"), "environment files are excluded");
        check(CloudBackup.shouldExcludeBackupPath("certs/team.pem"), "private keys are excluded");
        check(CloudBackup.shouldExcludeBackupPath("packages/node_modules/tool.js"),
                "dependency directories are excluded");
        check(CloudBackup.shouldExcludeBackupPath("credentials/client.json"),
                "credential directories are excluded");
        check(!CloudBackup.shouldExcludeBackupPath("src/CloudScopeServer.java"),
                "ordinary application sources are retained");
    }

    private static void testTarGzipArchive() throws Exception {
        Path source = Files.createTempDirectory("cloud-backup-test-source-");
        Path outputDirectory = Files.createTempDirectory("cloud-backup-test-output-");
        Path archive = outputDirectory.resolve("test.tar.gz");
        try {
            Files.createDirectories(source.resolve("src"));
            Files.createDirectories(source.resolve("node_modules/example"));
            Files.writeString(source.resolve("src/readme.txt"), "preserve this file");
            Files.writeString(source.resolve(".env"), "never archive secrets");
            Files.writeString(source.resolve("node_modules/example/package.json"), "{}");

            int count = CloudBackup.createArchive(source, archive);
            check(count == 1, "only eligible files are counted");

            byte[] tar;
            try (GZIPInputStream input = new GZIPInputStream(Files.newInputStream(archive));
                    ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                input.transferTo(output);
                tar = output.toByteArray();
            }
            check(tar.length >= 1536 && tar.length % 512 == 0,
                    "the result is a padded, valid tar archive");
            String entry = new String(tar, 0, 100, StandardCharsets.UTF_8).replace("\0", "");
            check(entry.equals("src/readme.txt"), "the archive contains the relative source path");
            String content = new String(tar, StandardCharsets.UTF_8);
            check(!content.contains("never archive secrets"), "environment secrets stay excluded");
            check(!content.contains("package.json"), "dependency files stay excluded");
        } finally {
            Files.deleteIfExists(archive);
            Files.deleteIfExists(outputDirectory);
            try (var paths = Files.walk(source)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException error) {
                        throw new java.io.UncheckedIOException(error);
                    }
                });
            }
        }
    }

    private static void expectFailure(Runnable action, String description) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError(description);
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
