
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.FileWriter;
import java.io.File;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

void main() throws IOException {
    moziszerver();
}

void moziszerver() throws IOException {

    String portSzoveg = System.getenv("PORT");

    int port = (portSzoveg == null || portSzoveg.isBlank())
            ? 8080
            : Integer.parseInt(portSzoveg);

    HttpServer szerver = HttpServer.create(
            new InetSocketAddress("0.0.0.0", port), 0
    );

    // KAPCSOLAT ELLENŐRZÉSE
    szerver.createContext("/api/kapcsolat", keres -> {

        kuldValasz(keres, 200,
                "{\"uzenet\":\"Sikeresen kapcsolódtál a Java-szerverhez!\"}");
    });

    // ÜLÉSREND LEKÉRÉSE
    szerver.createContext("/api/ulesrend", keres -> {

        Map<String, String> adatok = adatokFeldolgozasa(
                keres.getRequestURI().getRawQuery()
        );

        String film = adatok.getOrDefault("film", "");

        String[] filmek = {
                "A vadon szíve",
                "A pokol élővilága",
                "Az örökség",
                "Az éhezők viadala: Az aratás hajnala",
                "Johnny Depp mint Ebenezer"
        };

        boolean ervenyesFilm = false;

        for (String nev : filmek) {
            if (film.equals(nev)) {
                ervenyesFilm = true;
            }
        }

        if (!ervenyesFilm) {
            kuldValasz(keres, 400,
                    "{\"uzenet\":\"Hibás filmnév!\"}");
            return;
        }

        ArrayList<String> foglalt = new ArrayList<>();

        File fajl = new File("foglalasok.txt");

        if (fajl.exists()) {

            try (Scanner olvaso = new Scanner(fajl, StandardCharsets.UTF_8)) {

                while (olvaso.hasNextLine()) {

                    String sor = olvaso.nextLine();

                    if (sor.startsWith("HELY:")) {

                        String[] reszek = sor.substring(5).split(",", 3);

                        if (reszek.length == 3 && reszek[0].equals(film)) {

                            foglalt.add(reszek[1] + "-" + reszek[2]);
                        }
                    }
                }
            }
        }

        StringBuilder json = new StringBuilder();
        json.append("{\"foglalt\":[");

        for (int i = 0; i < foglalt.size(); i++) {

            if (i > 0) {
                json.append(",");
            }

            json.append("\"").append(foglalt.get(i)).append("\"");
        }

        json.append("]}");

        kuldValasz(keres, 200, json.toString());
    });

    // JEGYFOGLALÁS
    szerver.createContext("/api/foglalas", keres -> {

        String adatokSzoveg = new String(
                keres.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
        );

        Map<String, String> adatok =
                adatokFeldolgozasa(adatokSzoveg);

        String film = adatok.getOrDefault("film", "").trim();

        String helyekSzoveg = adatok.getOrDefault("helyek", "");

        int jegyek = 0;

        try {
            jegyek = Integer.parseInt(
                    adatok.getOrDefault("jegyek", "0")
            );
        } catch (NumberFormatException e) {
            jegyek = 0;
        }

        String[] filmek = {
                "A vadon szíve",
                "A pokol élővilága",
                "Az örökség",
                "Az éhezők viadala: Az aratás hajnala",
                "Johnny Depp mint Ebenezer"
        };

        boolean ervenyesFilm = false;

        for (String nev : filmek) {
            if (film.equals(nev)) {
                ervenyesFilm = true;
            }
        }

        if (!ervenyesFilm) {
            kuldValasz(keres, 400,
                    "{\"uzenet\":\"Hibás filmválasztás!\"}");
            return;
        }

        String[] helyek = {};

        // ÚJ ÜLŐHELYES FOGLALÁS
        if (!helyekSzoveg.isEmpty()) {

            helyek = helyekSzoveg.split(",");

            if (helyek.length < 1 || helyek.length > 100) {
                kuldValasz(keres, 400,
                        "{\"uzenet\":\"Hibás helyválasztás!\"}");
                return;
            }

            ArrayList<String> ellenorzottHelyek = new ArrayList<>();

            for (String hely : helyek) {

                String[] reszek = hely.split("-", 2);

                if (reszek.length != 2) {
                    kuldValasz(keres, 400,
                            "{\"uzenet\":\"Hibás ülőhely!\"}");
                    return;
                }

                try {

                    int sor = Integer.parseInt(reszek[0]);
                    int szek = Integer.parseInt(reszek[1]);

                    if (sor < 1 || sor > 10 || szek < 1 || szek > 10) {
                        kuldValasz(keres, 400,
                                "{\"uzenet\":\"Érvénytelen ülőhely!\"}");
                        return;
                    }

                    String helyAzonosito = sor + "-" + szek;

                    if (ellenorzottHelyek.contains(helyAzonosito)) {
                        kuldValasz(keres, 400,
                                "{\"uzenet\":\"Ugyanazt a helyet kétszer választottad!\"}");
                        return;
                    }

                    ellenorzottHelyek.add(helyAzonosito);

                } catch (NumberFormatException e) {

                    kuldValasz(keres, 400,
                            "{\"uzenet\":\"Hibás ülőhely!\"}");
                    return;
                }
            }

            // Ellenőrizzük, hogy nincs-e már lefoglalva
            File fajl = new File("foglalasok.txt");

            if (fajl.exists()) {

                try (Scanner olvaso = new Scanner(fajl, StandardCharsets.UTF_8)) {

                    while (olvaso.hasNextLine()) {

                        String sor = olvaso.nextLine();

                        if (sor.startsWith("HELY:")) {

                            String[] reszek = sor.substring(5).split(",", 3);

                            if (reszek.length == 3 && reszek[0].equals(film)) {

                                String foglaltHely = reszek[1] + "-" + reszek[2];

                                if (ellenorzottHelyek.contains(foglaltHely)) {

                                    kuldValasz(keres, 400,
                                            "{\"uzenet\":\"Ezt az ülőhelyet már lefoglalták! Válassz másikat!\"}");
                                    return;
                                }
                            }
                        }
                    }
                }
            }

            jegyek = helyek.length;

        } else if (jegyek < 1) {

            kuldValasz(keres, 400,
                    "{\"uzenet\":\"Hibás jegyszám!\"}");
            return;
        }

        // FOGLALÁSI AZONOSÍTÓ
        int foglalasAzonosito = 1;

        File fajl = new File("foglalasok.txt");

        if (fajl.exists()) {

            try (Scanner olvaso = new Scanner(fajl, StandardCharsets.UTF_8)) {

                while (olvaso.hasNextLine()) {

                    String sor = olvaso.nextLine();

                    if (sor.startsWith("Foglalási azonosító:")) {

                        try {

                            int azonosito = Integer.parseInt(
                                    sor.substring("Foglalási azonosító:".length()).trim()
                            );

                            if (azonosito >= foglalasAzonosito) {
                                foglalasAzonosito = azonosito + 1;
                            }

                        } catch (NumberFormatException e) {
                            // Hibás sor kihagyása
                        }
                    }
                }
            }
        }

        int vegosszeg = jegyek * 2500;

        // ADATOK MENTÉSE

        try (FileWriter iro = new FileWriter("foglalasok.txt", true)) {

            iro.write("Foglalási azonosító: " + foglalasAzonosito + "\n");
            iro.write("Film: " + film + "\n");
            iro.write("Jegyek száma: " + jegyek + "\n");

            if (helyek.length > 0) {

                iro.write("Foglalt helyek: ");

                for (String hely : helyek) {

                    String[] reszek = hely.split("-");

                    iro.write(reszek[0] + ". sor, "
                            + reszek[1] + ". szék; ");
                }

                iro.write("\n");

                for (String hely : helyek) {

                    String[] reszek = hely.split("-");

                    iro.write("HELY:" + film + ","
                            + reszek[0] + "," + reszek[1] + "\n");
                }

            } else {

                iro.write("Foglalt helyek: Weboldali foglalás\n");
            }

            iro.write("Fizetendő: " + vegosszeg + " Ft\n");
            iro.write("--------------------------\n");
        }

        String valasz = "{\"uzenet\":\"A foglalás sikeresen elmentve! Azonosító: "
                + foglalasAzonosito + "\"}";

        kuldValasz(keres, 200, valasz);
    });

    // KORÁBBI FOGLALÁSOK LEKÉRÉSE
    szerver.createContext("/api/jegyeim", keres -> {

        StringBuilder tartalom = new StringBuilder();

        File fajl = new File("foglalasok.txt");

        if (fajl.exists()) {

            try (Scanner olvaso = new Scanner(fajl, StandardCharsets.UTF_8)) {

                while (olvaso.hasNextLine()) {

                    String sor = olvaso.nextLine();

                    if (sor.startsWith("HELY:")) {
                        continue;
                    }

                    tartalom.append(sor).append("\n");
                }
            }
        }

        String valasz = "{\"foglalasok\":\""
                + jsonEscape(tartalom.toString()) + "\"}";

        kuldValasz(keres, 200, valasz);
    });

    szerver.start();

    System.out.println("A mozi szerver elindult!");
    System.out.println("Port: " + port);
}

// ADATOK FELDOLGOZÁSA
Map<String, String> adatokFeldolgozasa(String szoveg) {

    Map<String, String> adatok = new HashMap<>();

    if (szoveg == null) {
        return adatok;
    }

    String[] mezok = szoveg.split("&");

    for (String mezo : mezok) {

        String[] reszek = mezo.split("=", 2);

        if (reszek.length == 2) {

            String kulcs = URLDecoder.decode(
                    reszek[0], StandardCharsets.UTF_8
            );

            String ertek = URLDecoder.decode(
                    reszek[1], StandardCharsets.UTF_8
            );

            adatok.put(kulcs, ertek);
        }
    }

    return adatok;
}

// VÁLASZ KÜLDÉSE
void kuldValasz(HttpExchange keres, int kod, String valasz)
        throws IOException {

    byte[] adat = valasz.getBytes(StandardCharsets.UTF_8);

    keres.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
    );

    keres.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
    );

    keres.sendResponseHeaders(kod, adat.length);

    keres.getResponseBody().write(adat);

    keres.close();
}

// JSON SZÖVEG ELŐKÉSZÍTÉSE
String jsonEscape(String szoveg) {

    return szoveg
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r");
}
