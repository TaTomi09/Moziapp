// A mozi öt filmje
let filmek = [
    "A vadon szíve",
    "A pokol élővilága",
    "Az örökség",
    "Az éhezők viadala: Az aratás hajnala",
    "Johnny Depp mint Ebenezer"

];

// Jegyár
let jegyar = 2500;

let filmLeirasok = {
    "A vadon szíve": "Egy izgalmas kaland a vadon mélyén, ahol a természet titkai és a túlélés kihívásai várnak a szereplőkre.",

    "A pokol élővilága": "Fedezd fel a természet legsötétebb és legkülönlegesebb oldalát ebben az izgalmas filmben.",

    "Az örökség": "Egy családi titkokkal, rejtélyekkel és váratlan fordulatokkal teli történet.",

    "Az éhezők viadala:Az aratás hajnala": "Panem világában egy újabb sorsfordító esemény veszi kezdetét. Az aratás hajnala bemutatja a viadal küzdelmeit és váratlan fordulatait.",

    "Johnny Depp mint Ebenezer": "Egy különleges történet Ebenezer világáról, Johnny Depp főszereplésével."
};


// Film részletei

function filmReszletek(gomb) {

    let filmKartya = gomb.closest(".film");
    let filmNev = filmKartya.querySelector("h3").textContent.trim().replace(/\s+/g, " ");

    let leiras = filmLeirasok[filmNev];

    let adatlap = document.getElementById("filmAdatlap");

    adatlap.innerHTML = "";

    let cim = document.createElement("h2");
    cim.textContent = filmNev;

    let szoveg = document.createElement("p");
    szoveg.textContent = leiras;

    let ar = document.createElement("p");
    ar.textContent = "Jegyár: " + jegyar + " Ft";

    adatlap.appendChild(cim);
    adatlap.appendChild(szoveg);
    adatlap.appendChild(ar);

    adatlap.style.display = "block";

    adatlap.scrollIntoView({
        behavior: "smooth"
    });
}


// Jegyfoglalás

async function jegyfoglalas(gomb) {

    let filmKartya = gomb.closest(".film");
    let filmNev = filmKartya.querySelector("h3").textContent.trim();

    let ablak = document.getElementById("ulesValaszto");
    let ulesek = document.getElementById("ulesek");

    let kivalasztottHelyek = [];

    document.getElementById("kivalasztottFilm").textContent = filmNev;

    ablak.style.display = "block";
    ulesek.innerHTML = "";

    try {

        // Korábban lefoglalt helyek lekérése
        let valasz = await fetch(
            "http://192.168.0.236:8080/api/ulesrend?film=" +
            encodeURIComponent(filmNev)
        );

        let adat = await valasz.json();

        if (!valasz.ok) {
            alert(adat.uzenet);
            return;
        }

        let foglaltHelyek = adat.foglalt;

        // 10 sor és 10 szék létrehozása
        for (let sor = 1; sor <= 10; sor++) {

            for (let szek = 1; szek <= 10; szek++) {

                let azonosito = sor + "-" + szek;

                let gomb = document.createElement("button");

                gomb.type = "button";
                gomb.textContent = szek;
                gomb.className = "szek";

                if (foglaltHelyek.includes(azonosito)) {

                    gomb.classList.add("foglalt");
                    gomb.disabled = true;

                } else {

                    gomb.onclick = function() {

                        if (kivalasztottHelyek.includes(azonosito)) {

                            kivalasztottHelyek =
                                kivalasztottHelyek.filter(
                                    hely => hely !== azonosito
                                );

                            gomb.classList.remove("kivalasztva");

                        } else {

                            kivalasztottHelyek.push(azonosito);

                            gomb.classList.add("kivalasztva");
                        }

                        helyekFrissitese();
                    };
                }

                ulesek.appendChild(gomb);
            }
        }

        // Kiválasztott helyek és ár megjelenítése
        function helyekFrissitese() {

            document.getElementById("kivalasztottHelyek").textContent =
                "Kiválasztott helyek: " + kivalasztottHelyek.length;

            document.getElementById("fizetendo").textContent =
                "Fizetendő: " +
                (kivalasztottHelyek.length * jegyar) + " Ft";
        }

        helyekFrissitese();

        // Foglalás véglegesítése
        document.getElementById("foglalasVeglegesitese").onclick =
            async function() {

                if (kivalasztottHelyek.length === 0) {

                    alert("Válassz legalább egy ülőhelyet!");
                    return;
                }

                try {

                    let jegyekSzama = kivalasztottHelyek.length;

                    let foglalasValasz = await fetch(
                        "http://192.168.0.236:8080/api/foglalas",
                        {
                            method: "POST",

                            headers: {
                                "Content-Type":
                                    "application/x-www-form-urlencoded"
                            },

                            body:
                                "film=" + encodeURIComponent(filmNev) +
                                "&jegyek=" + jegyekSzama +
                                "&helyek=" +
                                encodeURIComponent(
                                    kivalasztottHelyek.join(",")
                                )
                        }
                    );

                    let eredmeny = await foglalasValasz.json();

                    if (!foglalasValasz.ok) {
                        alert(eredmeny.uzenet);
                        return;
                    }

                    alert(
                        eredmeny.uzenet +
                        "\nFilm: " + filmNev +
                        "\nJegyek száma: " + jegyekSzama +
                        "\nFizetendő: " +
                        (jegyekSzama * jegyar) + " Ft"
                    );

                    // Ülésrend újratöltése
                    await jegyfoglalas(gomb);

                } catch (hiba) {

                    alert("Nem sikerült elmenteni a foglalást!");
                }
            };

        // Ülésválasztó bezárása
        document.getElementById("ulesValasztoBezarasa").onclick =
            function() {

                ablak.style.display = "none";
            };

    } catch (hiba) {

        alert("Nem sikerült betölteni az ülésrendet!");
    }
}


// Kapcsolat tesztelése a Java-szerverrel
fetch("http://192.168.0.236:8080/api/kapcsolat")
    .then(valasz => valasz.json())
    .then(adat => {
        alert(adat.uzenet);
    })
    .catch(hiba => {
        alert("Nem sikerült kapcsolódni a Java-szerverhez!");
    });


// Korábbi foglalások megjelenítése

async function jegyeimMegjelenitese() {

    try {
        let valasz = await fetch("http://192.168.0.236:8080/api/kapcsolat");
        let adat = await valasz.json();

        let foglalasok = adat.foglalasok;
        let lista = document.getElementById("foglalasLista");

        lista.innerHTML = "";

        if (foglalasok.trim() === "") {
            lista.innerHTML = "<p>Még nincs egyetlen foglalásod sem!</p>";
            return;
        }

        let blokkok = foglalasok.split("--------------------------");

        for (let blokk of blokkok) {

            if (blokk.trim() === "") {
                continue;
            }

            let sorok = blokk.trim().split("\n");

            let azonosito = "";
            let film = "";
            let jegyek = "";
            let fizetendo = "";

            for (let sor of sorok) {

                if (sor.startsWith("Foglalási azonosító:")) {
                    azonosito = sor;
                }

                if (sor.startsWith("Film:")) {
                    film = sor;
                }

                if (sor.startsWith("Jegyek száma:")) {
                    jegyek = sor;
                }

                if (sor.startsWith("Fizetendő:")) {
                    fizetendo = sor;
                }
            }

            let kartya = document.createElement("div");
            kartya.className = "foglalas-kartya";

            let cim = document.createElement("h3");
            cim.textContent = film.replace("Film: ", "");

            let adatSzoveg = document.createElement("p");
            adatSzoveg.textContent = azonosito;

            let jegySzoveg = document.createElement("p");
            jegySzoveg.textContent = jegyek;

            let arSzoveg = document.createElement("p");
            arSzoveg.textContent = fizetendo;

            kartya.appendChild(cim);
            kartya.appendChild(adatSzoveg);
            kartya.appendChild(jegySzoveg);
            kartya.appendChild(arSzoveg);

            lista.appendChild(kartya);
        }

    } catch (hiba) {
        document.getElementById("foglalasLista").textContent =
            "Nem sikerült lekérni a foglalásokat!";
    }
}


if ("serviceWorker" in navigator) {
    window.addEventListener("load", function() {
        navigator.serviceWorker.register("./service-worker.js")
            .then(function() {
                console.log("Moziapp alkalmazás sikeresen elindult!");
            })
            .catch(function(hiba) {
                console.log("Hiba történt:", hiba);
            });
    });
}



