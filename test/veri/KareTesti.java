import com.blazeshaper.iz.cekirdek.Ean13;

import java.nio.file.Files;
import java.nio.file.Path;

/** build/kareler/k*.y (1280x720 luma) karelerini Ean13.goruntuCoz ile çözer. */
public class KareTesti {
    public static void main(String[] a) throws Exception {
        Path dizin = Path.of(a.length > 0 ? a[0] : "build/kareler");
        int tamam = 0, toplam = 0;
        for (int n = 0; Files.exists(dizin.resolve("k" + n + ".y")); n++) {
            byte[] y = Files.readAllBytes(dizin.resolve("k" + n + ".y"));
            String beklenen = Files.readString(dizin.resolve("k" + n + ".txt")).trim();
            long t = System.nanoTime();
            String sonuc = Ean13.goruntuCoz(y, 1280, 720, 1280);
            long ms = (System.nanoTime() - t) / 1_000_000;
            boolean ok = beklenen.equals(sonuc);
            toplam++;
            if (ok) tamam++;
            System.out.printf("k%d %-14s -> %-14s %s %d ms%n", n, beklenen, sonuc, ok ? "OK" : "HATA", ms);
        }
        System.out.println(tamam + "/" + toplam + " kare çözüldü");
    }
}
