# PHP mintazárthelyi – ELTELE Cinema

## Tudnivalók

A mintazárthelyi három, egymástól független feladatból áll, összesen **40 pontért (8 + 12 + 20)**.

Az **ELTELE Cinema** megkért téged, hogy segíts nekik egy új felület kialakításában, ami terhet vesz le az adminisztratív munkatársaikról, és a nézők életét is könnyíti.

## 1. Jegyvásárló űrlap (task-1, 8 pont)

Készíts **szerveroldali validációt** a jegyvásárló űrlaphoz.

Űrlapmezők:

- `name`: legalább 3 karakteres string.
- `email`: e-mail cím formátumú (`FILTER_VALIDATE_EMAIL`).
- `tickets`: pozitív egész szám, nem több mint 10.
- `payment`: csak `cash` vagy `card` lehet.

Oldd meg az alábbi feladatokat:

- a. (2 pont) Minden mező kitöltése kötelező.
- b. (1 pont) A név legalább 3 karakter hosszú.
- c. (1 pont) Az e-mail formailag helyes.
- d. (1 pont) A jegyszám pozitív egész szám, nem több mint 10.
- e. (1 pont) A fizetési mód csak `cash` vagy `card` lehet.
- f. (2 pont) Az űrlap legyen állapottartó, és a `#success` csak hibátlan beküldésnél jelenjen meg.

## 2. Filmek és vetítések (task-2, 12 pont)

Szükségünk van egy oldalra, amit kivetíthetünk a mozi előtti tévékre, hogy a gerillamozizók, akik nem online veszik meg előre a jegyeket, hanem csak elmennek moziba, és megnézik, ami éppen megy, lássák az aktuális vetítések listáját.

Az adatokat a `data.php` fájlban találod: filmek vannak felsorolva, és minden filmnek több vetítési időpontja van.

Oldd meg az alábbi feladatokat:

- a. (1 pont) A `$current_datetime` változóban megtalálható a „mai dátum” és az „aktuális idő” (nem a tényleges idő, hanem beégetett érték). Írd ki az értékét a fejlécben található `#now` elembe, a mintaként szereplő időpont helyére (a végeredmény így néz ki: `Vetítések / Screenings 06.04. Csütörtök 14:00`).
- b. (2 pont) A `#movie-list` elembe listázz ki annyi `.movie` elemet, ahány film az adatokban található. Mindegyik `h2` elembe írd be az adott film címét.
- c. (2 pont) Minden filmhez jelenítsd meg a filmhez tartozó posztert. A poszterek a megfelelő elérési úttal szerepelnek a `poster` kulcs alatt.
- d. (2 pont) Minden `.movie` elemben listázd a filmhez tartozó vetítések időpontjait a `.screening-list` listába.
- e. (3 pont) A `.screening-list` listákba ne listázd azokat a vetítéseket, amelyek a „jelenleginél” (`$current_datetime`) korábbi órában történtek.
  - Ha az aktuális óra `14`, akkor a `14:10`-es vetítés még kerüljön ki, de a `13:50`-es ne.
  - Használd a `get_datetime_hour` függvényt az óra kinyeréséhez a `$current_datetime` változóból.
  - A feladat akkor is megfelelően működjön, ha a `$current_datetime` változó értékét átírjuk.
- f. (2 pont) Ha egy film minden vetítését kiszűrte az e. feladat, a `.screening-list` listába egyetlen elem kerüljön, amelynek tartalma `A mai napon nem esedékes több vetítés.` / `No more screenings of this movie today.`

## 3. Film admin (task-3, 20 pont)

Készíts egyszerű, perzisztens admin oldalt filmekhez. A felvitt módosításoknak meg kell maradniuk akkor is, ha újratöltjük az oldalt, más böngészőben nyitjuk meg, újraindítjuk a szervert stb., tehát tartósan tárold az adatokat a mellékelt `cinema.db` SQLite adatbázisban.

- Filmek (`movies` tábla): id, cím, hossz (perc), a reklámok azonosítói JSON tömb stringjeként
- Reklámok (`commercials` tábla): id, cím

Az adatbázis eléréséhez az előadáson megismert `Db` osztályt ajánljuk (`db.class.php`); a kapcsolatot az `index.php` és a `movie.php` elején már létrehoztuk. Ha szeretnél, nyers PDO-val is dolgozhatsz.

Az oldal tetején található `Adatbázis újraépítése` gombot készen kapod: visszaállítja az adatbázis kiinduló tartalmát.

Oldd meg az alábbi feladatokat:

- a. (2 pont) Az `index.php` oldalon listázd ki a filmeket a megadott sablon szerint.
- b. (2 pont) Listázd a reklámokat az új film felvitelére szolgáló űrlap checkboxmezőiként a sablon szerint.
  - Figyelj, hogy a megjelenő reklámcím mellett a `value` is kerüljön kitöltésre a reklám `id`-jával.
- c. (2 pont) Lehessen új filmet felvenni (cím, hossz) az adatbázisba.
- d. (3 pont) Az új film felvitelekor a reklámok azonosítói is kerüljenek mentésre a film `commercials` oszlopába.
  - Nem kell kapcsolótáblát létrehoznod, nyugodtan tárold el vesszővel elválasztott stringként vagy JSON-né formázott stringként a megfelelő oszlopban.
- e. (2 pont) Egy film címére kattintva jussunk a részletező oldalra (`movie.php`), ahol megjelenik a film címe és hossza.
- f. (2 pont) Ezen a részletező oldalon is listázd a reklámokat az oldalon található űrlap checkboxmezőiként a sablon szerint.
- g. (3 pont) Ezen a részletező oldalon a filmhez jelenleg hozzárendelt reklámok legyenek eleve kiválasztva (`checked`) az oldalon található űrlapban.
- h. (4 pont) A mentés gomb megnyomására mentsd el a módosított reklámlistát a filmhez, felülírva az eddigit.
