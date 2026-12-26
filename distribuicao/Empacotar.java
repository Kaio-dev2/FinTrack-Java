import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.zip.*;

class Empacotar {
  static void add(ZipOutputStream out, String path, byte[] data) throws Exception {
    out.putNextEntry(new ZipEntry("FinTrack/" + path));
    out.write(data);
    out.closeEntry();
  }

  public static void main(String[] args) throws Exception {
    if (args.length != 2)
      throw new IllegalArgumentException("Informe os caminhos do JRE.zip e do ZIP de saída.");
    Path runtime = Path.of(args[0]);
    String hash =
        HexFormat.of()
            .formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(runtime)));
    if (!hash.equals("e15ee1e54a5a3b38027a09cedfa87bc3348d7dd3ce50866dd3d9671d7fffc6c1"))
      throw new IllegalArgumentException(
          "Confira a versão e a integridade do Temurin Windows x64.");
    Path jar = Path.of("fintrack/target/fintrack-1.0.0.jar");
    try (ZipFile app = new ZipFile(jar.toFile())) {
      if (app.stream()
          .noneMatch(
              entry ->
                  entry.getName().contains("javafx-graphics")
                      && entry.getName().endsWith("-win.jar")))
        throw new IllegalStateException("Compile com clean package -Djavafx.platform=win");
    }
    try (var jre = new ZipFile(runtime.toFile());
        var out = new ZipOutputStream(Files.newOutputStream(Path.of(args[1])))) {
      add(out, "FinTrack.jar", Files.readAllBytes(jar));
      for (String file : List.of("FinTrack.cmd", "FinTrack-Desktop.cmd", "LEIA-ME.txt")) {
        String text =
            Files.readString(Path.of("distribuicao", file))
                .replace("\r\n", "\n")
                .replace("\n", "\r\n");
        add(out, file, text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      }
      for (var entry : jre.stream().filter(e -> !e.isDirectory()).toList()) {
        try (var stream = jre.getInputStream(entry)) {
          add(out, "runtime/" + entry.getName().split("/", 2)[1], stream.readAllBytes());
        }
      }
    }
  }
}
