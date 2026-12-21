"""İz APK derleyici: aapt2 -> javac -> d8 -> zipalign -> apksigner (Gradle yok).

Kullanım:  python build.py            -> build/Iz.apk
           python build.py --test     -> yalnız çekirdek testleri
"""
import os, secrets, shutil, subprocess, sys, zipfile
from pathlib import Path

KOK = Path(__file__).resolve().parent
B = KOK / "build"
JDK = Path(os.environ.get("IZ_JDK", r"D:\Araclar\jdk\jdk-21.0.13.1+2"))
SDK = Path(os.environ.get("ANDROID_HOME", Path(os.environ["LOCALAPPDATA"]) / "Android" / "Sdk"))
BT = SDK / "build-tools" / "36.0.0"
ANDROID_JAR = SDK / "platforms" / "android-36" / "android.jar"
SURUM_KODU, SURUM_ADI = "6", "0.6.0"
ANAHTAR, PAROLA = KOK / "iz.keystore", KOK / "iz.keystore.pass"

ENV = dict(os.environ, JAVA_HOME=str(JDK), PATH=str(JDK / "bin") + os.pathsep + os.environ["PATH"])


def kos(*komut):
    komut = [str(k) for k in komut]
    r = subprocess.run(komut, env=ENV, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if r.returncode != 0:
        print(" ".join(komut[:3]), "...", file=sys.stderr)
        print(r.stdout + r.stderr, file=sys.stderr)
        sys.exit(r.returncode)
    return r.stdout


def javalar(*kokler):
    return [str(p) for k in kokler for p in Path(k).rglob("*.java")]


def test():
    hedef = B / "test"
    shutil.rmtree(hedef, ignore_errors=True)
    kos(JDK / "bin" / "javac.exe", "-encoding", "UTF-8", "-d", hedef,
        *javalar(KOK / "src" / "com" / "blazeshaper" / "iz" / "cekirdek", KOK / "test"))
    print(kos(JDK / "bin" / "java.exe", "-cp", hedef, "com.blazeshaper.iz.cekirdek.CekirdekTest").strip())


def anahtar():
    if ANAHTAR.exists():
        return PAROLA.read_text().strip()
    p = secrets.token_urlsafe(18)
    PAROLA.write_text(p)
    kos(JDK / "bin" / "keytool.exe", "-genkeypair", "-keystore", ANAHTAR, "-storepass", p, "-keypass", p,
        "-alias", "iz", "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000", "-dname", "CN=Iz")
    print("Yeni imza anahtarı: iz.keystore (YEDEKLE — kaybolursa güncelleme veri silmeden kurulamaz)")
    return p


def derle():
    test()
    for d in ("gen", "classes", "dex"):
        shutil.rmtree(B / d, ignore_errors=True)
        (B / d).mkdir(parents=True)
    kos(BT / "aapt2.exe", "compile", "--dir", KOK / "res", "-o", B / "res.zip")
    kos(BT / "aapt2.exe", "link", "-I", ANDROID_JAR, "--manifest", KOK / "AndroidManifest.xml",
        "--min-sdk-version", "26", "--target-sdk-version", "36",
        "--version-code", SURUM_KODU, "--version-name", SURUM_ADI,
        "--java", B / "gen", "-o", B / "taban.apk", B / "res.zip")
    kos(JDK / "bin" / "javac.exe", "-encoding", "UTF-8", "--release", "17", "-Xlint:-options",
        "-classpath", ANDROID_JAR, "-d", B / "classes", *javalar(KOK / "src", B / "gen"))
    siniflar = [str(p) for p in (B / "classes").rglob("*.class")]
    kos(BT / "d8.bat", "--release", "--min-api", "26", "--lib", ANDROID_JAR, "--output", B / "dex", *siniflar)
    ham = B / "ham.apk"
    shutil.copy(B / "taban.apk", ham)
    with zipfile.ZipFile(ham, "a", zipfile.ZIP_DEFLATED) as z:
        z.write(B / "dex" / "classes.dex", "classes.dex")
    hizali = B / "hizali.apk"
    kos(BT / "zipalign.exe", "-f", "-p", "4", ham, hizali)
    p = anahtar()
    cikti = B / "Iz.apk"
    kos(BT / "apksigner.bat", "sign", "--ks", ANAHTAR, "--ks-pass", f"pass:{p}", "--out", cikti, hizali)
    kos(BT / "apksigner.bat", "verify", cikti)
    print(f"Tamam: {cikti} ({cikti.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    test() if "--test" in sys.argv else derle()
