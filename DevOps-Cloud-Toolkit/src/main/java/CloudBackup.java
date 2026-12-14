import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

public final class CloudBackup {
    private static final DateTimeFormatter FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss.SSS'Z'", Locale.ROOT)
                    .withZone(ZoneOffset.UTC);
    private static final Set<String> EXCLUDED_DIRECTORIES = Set.of(
            ".aws", ".git", ".gradle", ".idea", ".kotlin", ".kube", ".ssh",
            "build", "credentials", "dist", "node_modules", "secrets");
    private static final Set<String> EXCLUDED_EXTENSIONS = Set.of(
            ".jks", ".key", ".keystore", ".p12", ".pem", ".pfx");

    private CloudBackup() {}

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Exception error) {
            System.err.println("Backup failed: " + error.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args) throws IOException, InterruptedException {
        boolean dryRun = Boolean.parseBoolean(System.getenv().getOrDefault("BACKUP_DRY_RUN", "false"));
        for (String arg : args) {
            if ("--dry-run".equals(arg)) {
                dryRun = true;
            } else if ("--help".equals(arg)) {
                System.out.println("Usage: java --add-modules jdk.httpserver src/main/java/CloudBackup.java [--dry-run]");
                System.out.println("Set BACKUP_PROVIDER, BACKUP_SOURCE_DIR, BACKUP_PREFIX, and the provider bucket.");
                return;
            } else {
                throw new IllegalArgumentException("Unrecognized backup option: " + arg);
            }
        }

        String provider = System.getenv().getOrDefault("BACKUP_PROVIDER", "aws");
        if (!"aws".equals(provider) && !"gcp".equals(provider)) {
            throw new IllegalArgumentException("BACKUP_PROVIDER must be aws or gcp");
        }
        Path source = Path.of(System.getenv().getOrDefault("BACKUP_SOURCE_DIR", "."))
                .toAbsolutePath().normalize();
        if (!Files.isDirectory(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("BACKUP_SOURCE_DIR must point to a directory");
        }
        String prefix = sanitizePrefix(System.getenv().getOrDefault("BACKUP_PREFIX", ""));
        String objectName = buildObjectName(provider, source, prefix, FILE_TIMESTAMP.format(Instant.now()));
        String bucket = provider.equals("aws")
                ? System.getenv().getOrDefault("AWS_S3_BUCKET", "")
                : System.getenv().getOrDefault("GCS_BUCKET", "");
        if (!dryRun && bucket.isBlank()) {
            throw new IllegalArgumentException(provider.equals("aws")
                    ? "AWS_S3_BUCKET is required for AWS backups"
                    : "GCS_BUCKET is required for GCP backups");
        }
        if (!bucket.isBlank() && !validBucketName(bucket)) {
            throw new IllegalArgumentException("The selected cloud bucket name is invalid");
        }

        Path temporaryDirectory = Files.createTempDirectory("cloud-backup-");
        Path archive = temporaryDirectory.resolve("backup.tar.gz");
        try {
            int fileCount = createArchive(source, archive);
            long bytes = Files.size(archive);
            if (dryRun) {
                System.out.printf("{\"status\":\"dry-run\",\"provider\":\"%s\",\"object\":\"%s\",\"files\":%d,\"bytes\":%d}%n",
                        jsonEscape(provider), jsonEscape(objectName), fileCount, bytes);
                return;
            }
            upload(provider, bucket, objectName, archive);
            System.out.printf("{\"status\":\"uploaded\",\"provider\":\"%s\",\"object\":\"%s\",\"files\":%d,\"bytes\":%d}%n",
                    jsonEscape(provider), jsonEscape(objectName), fileCount, bytes);
        } finally {
            Files.deleteIfExists(archive);
            Files.deleteIfExists(temporaryDirectory);
        }
    }

    static String sanitizePrefix(String prefix) {
        if (prefix == null) {
            throw new IllegalArgumentException("BACKUP_PREFIX must not be null");
        }
        List<String> segments = new ArrayList<>();
        for (String segment : prefix.split("/", -1)) {
            if (segment.isEmpty()) {
                continue;
            }
            if (segment.equals(".") || segment.equals("..")
                    || !segment.matches("[a-zA-Z0-9._-]+")) {
                throw new IllegalArgumentException(
                        "BACKUP_PREFIX may contain only simple path segments");
            }
            segments.add(segment);
        }
        return String.join("/", segments);
    }

    static String buildObjectName(String provider, Path source, String prefix, String timestamp) {
        String folder = source.getFileName() == null ? "backup" : source.getFileName().toString();
        folder = folder.replaceAll("[^a-zA-Z0-9._-]", "-");
        if (folder.isBlank()) {
            folder = "backup";
        }
        String filename = provider + "_" + folder + "_" + timestamp + ".tar.gz";
        return prefix.isEmpty() ? filename : prefix + "/" + filename;
    }

    static boolean shouldExcludeBackupPath(String relativePath) {
        String[] segments = relativePath.replace('\\', '/').split("/");
        for (String segment : segments) {
            if (EXCLUDED_DIRECTORIES.contains(segment.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        String filename = segments[segments.length - 1].toLowerCase(Locale.ROOT);
        int dot = filename.lastIndexOf('.');
        String extension = dot < 0 ? "" : filename.substring(dot);
        return filename.equals(".env")
                || filename.startsWith(".env.")
                || filename.equals("google-services.json")
                || filename.equals("local.properties")
                || filename.contains("credentials")
                || filename.contains("secret")
                || filename.contains("service-account")
                || filename.contains("service_account")
                || EXCLUDED_EXTENSIONS.contains(extension)
                || filename.endsWith(".tar.gz");
    }

    static int createArchive(Path source, Path archive) throws IOException {
        List<Path> files = new ArrayList<>();
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attrs) {
                if (!directory.equals(source)
                        && shouldExcludeBackupPath(source.relativize(directory).toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String relativePath = source.relativize(file).toString();
                if (attrs.isRegularFile() && !shouldExcludeBackupPath(relativePath)) {
                    files.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        files.sort((left, right) -> source.relativize(left).toString()
                .compareTo(source.relativize(right).toString()));
        if (files.isEmpty()) {
            throw new IOException("No eligible files were found in the backup source directory");
        }
        try (GZIPOutputStream output = new GZIPOutputStream(
                new BufferedOutputStream(Files.newOutputStream(archive)))) {
            for (Path file : files) {
                writeTarFile(output, source.relativize(file).toString().replace('\\', '/'), file);
            }
            output.write(new byte[1024]);
        }
        return files.size();
    }

    private static void writeTarFile(GZIPOutputStream archive, String name, Path file)
            throws IOException {
        byte[] header = new byte[512];
        byte[] pathBytes = name.getBytes(StandardCharsets.UTF_8);
        int nameStart = 0;
        int nameLength = pathBytes.length;
        int split = -1;
        if (nameLength > 100) {
            for (int i = pathBytes.length - 1; i >= 0; i--) {
                if (pathBytes[i] == '/') {
                    int prefixLength = i;
                    int filenameLength = pathBytes.length - i - 1;
                    if (prefixLength <= 155 && filenameLength <= 100) {
                        split = i;
                        break;
                    }
                }
            }
            if (split < 0) {
                throw new IOException("Backup path exceeds the supported archive filename length");
            }
            nameStart = split + 1;
            nameLength = pathBytes.length - nameStart;
            putBytes(header, 345, pathBytes, 0, split);
        }
        putBytes(header, 0, pathBytes, nameStart, nameLength);

        long size = Files.size(file);
        octal(header, 100, 8, 0644);
        octal(header, 108, 8, 0);
        octal(header, 116, 8, 0);
        octal(header, 124, 12, size);
        octal(header, 136, 12, Files.getLastModifiedTime(file, LinkOption.NOFOLLOW_LINKS)
                .toMillis() / 1000);
        for (int i = 148; i < 156; i++) {
            header[i] = (byte) ' ';
        }
        header[156] = '0';
        putAscii(header, 257, "ustar");
        header[262] = 0;
        putAscii(header, 263, "00");
        long checksum = 0;
        for (byte value : header) {
            checksum += Byte.toUnsignedInt(value);
        }
        String checksumValue = String.format(Locale.ROOT, "%06o", checksum);
        putAscii(header, 148, checksumValue);
        header[154] = 0;
        header[155] = ' ';

        archive.write(header);
        try (InputStream input = new BufferedInputStream(Files.newInputStream(file))) {
            input.transferTo(archive);
        }
        int padding = (int) ((512 - (size % 512)) % 512);
        if (padding > 0) {
            archive.write(new byte[padding]);
        }
    }

    private static void putBytes(byte[] target, int offset, byte[] source, int start, int length) {
        System.arraycopy(source, start, target, offset, length);
    }

    private static void putAscii(byte[] target, int offset, String value) {
        putBytes(target, offset, value.getBytes(StandardCharsets.US_ASCII), 0, value.length());
    }

    private static void octal(byte[] target, int offset, int length, long value) {
        byte[] digits = String.format(Locale.ROOT, "%0" + (length - 1) + "o", value)
                .getBytes(StandardCharsets.US_ASCII);
        if (digits.length > length - 1) {
            throw new IllegalArgumentException("Backup archive entry is too large");
        }
        putBytes(target, offset, digits, 0, digits.length);
        target[offset + length - 1] = 0;
    }

    private static boolean validBucketName(String bucket) {
        return bucket.length() >= 3 && bucket.length() <= 222
                && bucket.matches("[a-zA-Z0-9][a-zA-Z0-9._-]*")
                && !bucket.contains("..");
    }

    private static void upload(String provider, String bucket, String objectName, Path archive)
            throws IOException, InterruptedException {
        List<String> command = provider.equals("aws")
                ? List.of("aws", "s3", "cp", archive.toString(),
                        "s3://" + bucket + "/" + objectName,
                        "--content-type", "application/gzip", "--sse", "AES256")
                : List.of("gcloud", "storage", "cp", "--content-type=application/gzip",
                        archive.toString(), "gs://" + bucket + "/" + objectName);
        Process process;
        try {
            process = new ProcessBuilder(command).inheritIO().start();
        } catch (IOException error) {
            String cli = provider.equals("aws") ? "AWS CLI" : "Google Cloud CLI";
            throw new IOException(cli + " is not installed or is unavailable on PATH", error);
        }
        if (process.waitFor() != 0) {
            throw new IOException("Cloud CLI upload failed; check the selected bucket and credentials");
        }
    }

    private static String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
